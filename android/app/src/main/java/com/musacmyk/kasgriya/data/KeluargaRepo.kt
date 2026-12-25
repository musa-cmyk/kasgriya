package com.musacmyk.kasgriya.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import java.security.SecureRandom
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.filterNot
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.tasks.await

enum class Peran(val sebutan: String) { KEPALA("Kepala keluarga"), ISTRI("Istri"), ANAK("Anak") }

data class Anggota(val uid: String, val nama: String, val peran: Peran)
data class Permohonan(val uid: String, val nama: String, val email: String, val kode: String)

sealed interface Status {
    data object Memuat : Status
    data object BelumMasuk : Status
    data class BelumGabung(val uid: String, val punyaIzin: Boolean) : Status
    data object Menunggu : Status
    data class Aktif(val kid: String, val uid: String, val peran: Peran) : Status
    data class Dikeluarkan(val kid: String) : Status
}

data class Bacaan<T>(val nilai: T, val dariServer: Boolean)

/** null = belum terbaca sama sekali. */
data class Masukan(
    val uid: String?,
    val penunjuk: Bacaan<out String?>? = null,
    val anggota: Bacaan<out Peran?>? = null,
    val permohonan: Bacaan<Boolean>? = null,
    val izin: Bacaan<Boolean>? = null,
    val pernahAktif: String? = null,
)

/** Data yang kosong di salinan HP belum tentu kosong di server, jadi hanya jawaban server yang menurunkan status. */
fun tentukanStatus(m: Masukan): Status {
    val uid = m.uid ?: return Status.BelumMasuk
    val penunjuk = m.penunjuk ?: return Status.Memuat
    fun belumGabung() = if (m.izin == null) Status.Memuat else Status.BelumGabung(uid, m.izin.nilai)
    val kid = penunjuk.nilai ?: return if (penunjuk.dariServer) belumGabung() else Status.Memuat
    val anggota = m.anggota ?: return Status.Memuat
    anggota.nilai?.let { return Status.Aktif(kid, uid, it) }
    if (!anggota.dariServer) return Status.Memuat
    if (m.pernahAktif == kid) return Status.Dikeluarkan(kid)
    val permohonan = m.permohonan ?: return Status.Memuat
    return if (permohonan.nilai) Status.Menunggu else if (permohonan.dariServer) belumGabung() else Status.Memuat
}

private const val HURUF_KODE = "ABCDEFGHJKMNPQRSTUVWXYZ23456789"

fun buatKodeAcak(acak: SecureRandom): String = String(CharArray(8) { HURUF_KODE[acak.nextInt(HURUF_KODE.length)] })
fun rapikanKode(teks: String): String = teks.uppercase().filter { it in 'A'..'Z' || it in '0'..'9' }

@OptIn(ExperimentalCoroutinesApi::class)
class KeluargaRepo(private val l: Layanan) {
    private val muatUlang = MutableStateFlow(0)
    /** Selama data dihapus dari HP, layar "tidak lagi terhubung" ditahan supaya layar gabung tidak muncul lalu hilang lagi. */
    @Volatile private var melepas = false
    private fun keluarga(kid: String) = l.db.collection("keluarga").document(kid)
    private fun pengguna(uid: String) = l.db.collection("pengguna").document(uid)
    private val uid get() = l.auth.currentUser?.uid ?: throw GalatPengguna("Kamu belum masuk.")
    private val nama get() = l.auth.currentUser?.displayName?.takeIf { it.isNotBlank() } ?: "Tanpa nama"
    private suspend fun kid() = pengguna(uid).get().await().getString("keluargaId") ?: throw GalatPengguna("Kamu belum punya keluarga.")

    private val akun: Flow<String?> = callbackFlow {
        val p = FirebaseAuth.AuthStateListener { trySend(it.currentUser?.uid) }
        l.auth.addAuthStateListener(p); awaitClose { l.auth.removeAuthStateListener(p) }
    }

    val status: Flow<Status> = combine(akun, muatUlang) { a, _ -> a }.flatMapLatest { u ->
        if (u == null) flowOf(Masukan(null)) else flow {
            l.siapkan(u)
            val izin = l.db.collection("izin").document(u).pantau().map { ada(it) }.awalKosong()
            // Kid yang sudah diketahui tidak dibaca ulang saat sinyal naik-turun; kalau dibaca ulang, layar terbangun lagi dan isian hilang.
            emitAll(pengguna(u).pantau().map { d -> d.getString("keluargaId").let { Bacaan(it, it != null || !d.metadata.isFromCache) } }.distinctUntilChanged().flatMapLatest { p ->
                val kid = p.nilai
                if (kid == null) izin.map { Masukan(u, p, izin = it) } else combine(
                    keluarga(kid).collection("anggota").document(u).pantau().map { d ->
                        // Tanpa waktu dari server, keanggotaan ini baru ada di HP; membaca kas sekarang akan ditolak.
                        if (d.exists() && d.getTimestamp("bergabung") == null) Bacaan(null, false) else Bacaan(peran(d), !d.metadata.isFromCache)
                    }.awalKosong(),
                    keluarga(kid).collection("permohonan").document(u).pantau().map { ada(it) }.awalKosong(), izin,
                ) { a, m, i -> Masukan(u, p, a, m, i, l.simpanan.getString(PERNAH_AKTIF, null)) }
            })
        }
    }.map { tentukanStatus(it) }.filterNot { melepas && it is Status.BelumGabung }.distinctUntilChanged()
        .onEach { if (it is Status.Aktif) l.simpanan.edit().putString(PERNAH_AKTIF, it.kid).apply() }

    private fun <T> Flow<T>.awalKosong(): Flow<T?> = map<T, T?> { it }.onStart { emit(null) }
    private fun ada(s: DocumentSnapshot) = Bacaan(s.exists(), !s.metadata.isFromCache)
    private fun peran(s: DocumentSnapshot) = s.getString("peran")?.let { p -> Peran.entries.find { it.name == p } }

    suspend fun buat(namaKeluarga: String): Result<Unit> {
        if (namaKeluarga.isBlank()) return Result.failure(GalatPengguna("Isi nama keluarganya dulu."))
        return butuhServer("Akunmu belum didaftarkan untuk membuat keluarga.") {
            if (!l.db.collection("izin").document(uid).dariServer().exists()) throw GalatPengguna("Akunmu belum didaftarkan untuk membuat keluarga.")
            val k = l.db.collection("keluarga").document()
            l.langsung {
                set(k, mapOf("nama" to namaKeluarga.trim().take(60), "kepalaUid" to uid, "dibuat" to FieldValue.serverTimestamp()))
                set(k.collection("anggota").document(uid), mapOf("nama" to nama, "peran" to Peran.KEPALA.name, "bergabung" to FieldValue.serverTimestamp()))
                set(k.collection("dompet").document("tunai"), mapOf("nama" to "Tunai", "jenis" to "TUNAI", "urutan" to 0))
                set(k.collection("dompet").document("bank"), mapOf("nama" to "Bank", "jenis" to "BANK", "urutan" to 1))
                set(pengguna(uid), mapOf("nama" to nama, "keluargaId" to k.id))
            }
        }
    }

    suspend fun buatKode(): Result<String> = butuhServer("Hanya kepala keluarga yang bisa mengundang.") {
        val kode = buatKodeAcak(SecureRandom())
        val k = kid()
        l.langsung { set(l.db.collection("undangan").document(kode), mapOf("keluargaId" to k, "dibuatOleh" to uid, "dibuat" to FieldValue.serverTimestamp())) }
        kode
    }

    suspend fun gabung(teks: String): Result<Unit> = butuhServer("Kode ini sudah kedaluwarsa. Minta kode baru.") {
        val kode = rapikanKode(teks)
        if (kode.length != 8) throw GalatPengguna("Kodenya terdiri dari 8 huruf dan angka.")
        val kid = l.db.collection("undangan").document(kode).dariServer().getString("keluargaId") ?: throw GalatPengguna("Kode tidak ditemukan atau sudah dipakai.")
        l.langsung {
            set(keluarga(kid).collection("permohonan").document(uid), mapOf("nama" to nama, "email" to l.auth.currentUser?.email, "kode" to kode, "diminta" to FieldValue.serverTimestamp()))
            set(pengguna(uid), mapOf("nama" to nama, "keluargaId" to kid))
        }
    }

    suspend fun batalkanPermohonan(): Result<Unit> = butuhServer {
        val k = kid()
        l.langsung { delete(keluarga(k).collection("permohonan").document(uid)); set(pengguna(uid), mapOf("nama" to nama, "keluargaId" to null)) }
    }

    private fun koleksi(nama: String) = pengguna(uid).pantau().map { it.getString("keluargaId") }.distinctUntilChanged()
        .flatMapLatest { k -> if (k == null) flowOf(emptyList()) else keluarga(k).collection(nama).pantau().map { it.documents } }

    fun permohonan(): Flow<List<Permohonan>> = koleksi("permohonan").map { d ->
        d.map { Permohonan(it.id, it.getString("nama").orEmpty(), it.getString("email").orEmpty(), it.getString("kode").orEmpty()) }
    }.distinctUntilChanged()

    fun anggota(): Flow<List<Anggota>> = koleksi("anggota").map { d ->
        d.mapNotNull { s -> peran(s)?.let { Anggota(s.id, s.getString("nama").orEmpty(), it) } }.sortedBy { it.peran }
    }.distinctUntilChanged()

    suspend fun setujui(p: Permohonan): Result<Unit> = butuhServer("Permohonan ini sudah tidak berlaku.") {
        val k = keluarga(kid())
        l.langsung {
            set(k.collection("anggota").document(p.uid), mapOf("nama" to p.nama.take(60), "peran" to Peran.ISTRI.name, "bergabung" to FieldValue.serverTimestamp()))
            delete(k.collection("permohonan").document(p.uid))
            delete(l.db.collection("undangan").document(p.kode))
        }
    }

    suspend fun tolak(p: Permohonan): Result<Unit> = butuhServer { val k = keluarga(kid()); l.langsung { delete(k.collection("permohonan").document(p.uid)) } }

    suspend fun keluarkan(uid: String): Result<Unit> = butuhServer { val k = keluarga(kid()); l.langsung { delete(k.collection("anggota").document(uid)) } }

    /** Setelah dikeluarkan: hapus data keluarga dari HP, akun tetap masuk. */
    suspend fun lepaskan(): Result<Unit> = l.tuntas {
        melepas = true
        try { butuhServer { l.langsung { set(pengguna(uid), mapOf("nama" to nama, "keluargaId" to null)) } }.onSuccess { l.bersihkan() } }
        finally { melepas = false; muatUlang.value++ }
    }

    private companion object { const val PERNAH_AKTIF = "pernahAktif" }
}
