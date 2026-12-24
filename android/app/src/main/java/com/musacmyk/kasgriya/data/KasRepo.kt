package com.musacmyk.kasgriya.data

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.ListenSource
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.SnapshotListenOptions
import com.google.firebase.firestore.Source
import com.musacmyk.kasgriya.uang.IsiTransaksi
import com.musacmyk.kasgriya.uang.Transaksi
import java.time.Duration
import java.time.Instant
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

data class Dompet(val id: String, val nama: String, val jenis: String, val urutan: Int)
data class Riwayat(val id: String, val aksi: String, val sebelum: IsiTransaksi?, val sesudah: IsiTransaksi, val oleh: String, val waktu: Instant?)

/** Mengulang kiriman yang ditolak tanpa menggandakan transaksi: yang belum ada dibuat dengan ID yang sama, yang sudah ada diubah. */
fun aksiUlang(k: Kiriman, sudahAda: Boolean): String? = when {
    sudahAda -> if (k.aksi == "BUAT") "UBAH" else k.aksi
    k.isi.dihapus -> null
    else -> "BUAT"
}

interface Kas {
    fun buat(isi: IsiTransaksi): String
    fun ubah(lama: Transaksi, baru: IsiTransaksi)
}

private fun DocumentSnapshot.waktu(kolom: String): Instant? = getTimestamp(kolom, ESTIMATE)?.let { Instant.ofEpochSecond(it.seconds, it.nanoseconds.toLong()) }
@Suppress("UNCHECKED_CAST")
private fun DocumentSnapshot.isi(kolom: String): IsiTransaksi? = isiDariPeta(get(kolom) as? Map<String, Any?>)

/**
 * Layar membaca salinan lengkap di HP. Dari server hanya diunduh yang berubah sejak penanda terakhir;
 * ini aman karena transaksi tidak pernah dihapus permanen.
 */
class KasRepo(private val l: Layanan, private val kid: String, private val uid: String, mundur: Duration = Duration.ofMinutes(10)) : Kas {
    private val keluarga = l.db.collection("keluarga").document(kid)
    private val koleksi = keluarga.collection("transaksi")
    private val lingkup = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val kunciPenanda = "penanda-$kid-$uid"
    private val alirPenanda = MutableStateFlow(l.simpanan.getString(kunciPenanda, null)?.let(Instant::parse))
    /** Waktu server dari perubahan terbaru yang sudah ada di HP. */
    val penanda: StateFlow<Instant?> = alirPenanda.asStateFlow()
    val kotak: StateFlow<List<Kiriman>> = l.kotak.isi
    private val kunciLengkap = "lengkap-$kid-$uid"
    private val alirLengkap = MutableStateFlow(l.simpanan.getBoolean(kunciLengkap, false))
    /** false = HP baru yang belum selesai mengunduh; saldonya belum boleh ditampilkan. */
    val lengkap: StateFlow<Boolean> = alirLengkap.asStateFlow()
    private val alirTakTerbaca = MutableStateFlow(0)
    /** Transaksi yang bentuknya tidak dikenali versi ini. Tidak ikut dihitung, jadi harus diberitahukan. */
    val takTerbaca: StateFlow<Int> = alirTakTerbaca.asStateFlow()
    @Volatile var diterimaServer = 0
        private set

    init {
        val sisa = l.kotak.isi.value.filter { it.keluargaId == kid && !it.ditolak }
        val batas = batasUnduh(penanda.value, mundur)
        lingkup.launch {
            (if (batas == null) koleksi else koleksi.whereGreaterThan("diubah", Timestamp(batas.epochSecond, batas.nano))).pantau().collect { s ->
                if (s.metadata.isFromCache) return@collect
                if (!alirLengkap.value) { l.simpanan.edit().putBoolean(kunciLengkap, true).apply(); alirLengkap.value = true }
                diterimaServer = maxOf(diterimaServer, s.documents.size)
                val baru = penandaBaru(penanda.value, false, s.documents.filterNot { it.metadata.hasPendingWrites() }.mapNotNull { it.waktu("diubah") })
                if (baru != penanda.value) { l.simpanan.edit().putString(kunciPenanda, baru.toString()).apply(); alirPenanda.value = baru }
            }
        }
        if (sisa.isNotEmpty()) lingkup.launch { periksaSisa(sisa) }
    }

    /** Catatan dari sesi sebelumnya: pastikan ke server apakah sudah sampai atau ditolak. */
    private suspend fun periksaSisa(sisa: List<Kiriman>) {
        runCatching { l.db.waitForPendingWrites().await() }.onFailure { return }
        sisa.forEach { k ->
            try {
                if (keluarga.collection("riwayat").document(k.riwayatId).dariServer().exists()) l.kotak.hapus(k.riwayatId) else l.kotak.tandaiDitolak(k.riwayatId)
            } catch (e: FirebaseFirestoreException) {
                if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) l.kotak.tandaiDitolak(k.riwayatId)
            }
        }
    }

    fun dompet(): Flow<List<Dompet>> = keluarga.collection("dompet").pantau().map { s ->
        s.documents.map { Dompet(it.id, it.getString("nama").orEmpty(), it.getString("jenis").orEmpty(), it.getLong("urutan")?.toInt() ?: 0) }.sortedBy { it.urutan }
    }.distinctUntilChanged()

    suspend fun gantiNamaDompet(id: String, nama: String): Result<Unit> {
        if (nama.isBlank()) return Result.failure(GalatPengguna("Isi nama dompetnya dulu."))
        return butuhServer { l.langsung { update(keluarga.collection("dompet").document(id), "nama", nama.trim().take(30)) } }
    }

    fun transaksi(): Flow<List<Transaksi>> = koleksi.pantau(
        SnapshotListenOptions.Builder().setSource(ListenSource.CACHE).setMetadataChanges(MetadataChanges.INCLUDE).build(),
    ).map { s ->
        s.documents.mapNotNull { d ->
            d.isi("isi")?.let { Transaksi(d.id, it, d.getString("dibuatOleh").orEmpty(), d.getString("diubahOleh").orEmpty(), d.waktu("dibuat"), d.waktu("diubah"), !d.metadata.hasPendingWrites(), d.getString("riwayatId").orEmpty()) }
        }.also { alirTakTerbaca.value = s.documents.size - it.size }.sortedWith(compareByDescending<Transaksi> { it.isi.tanggal }.thenByDescending { it.dibuat })
    }.distinctUntilChanged()

    fun riwayat(transaksiId: String): Flow<List<Riwayat>> = keluarga.collection("riwayat").whereEqualTo("transaksiId", transaksiId).pantau().map { s ->
        s.documents.mapNotNull { d -> d.isi("sesudah")?.let { Riwayat(d.id, d.getString("aksi").orEmpty(), d.isi("sebelum"), it, d.getString("oleh").orEmpty(), d.waktu("waktu")) } }.sortedByDescending { it.waktu }
    }.distinctUntilChanged()

    override fun buat(isi: IsiTransaksi): String = UUID.randomUUID().toString().also { tulis(it, "BUAT", null, isi) }
    override fun ubah(lama: Transaksi, baru: IsiTransaksi) { if (baru != lama.isi) tulis(lama.id, "UBAH", lama.isi, baru.copy(dihapus = false)) }
    fun keSampah(t: Transaksi) = tulis(t.id, "HAPUS", t.isi, t.isi.copy(dihapus = true))
    fun pulihkan(t: Transaksi) = tulis(t.id, "PULIHKAN", t.isi, t.isi.copy(dihapus = false))

    /** Dari daftar "Tidak terkirim": ulangi perubahannya, atau catat baru jika transaksinya memang tidak pernah sampai. */
    fun cobaLagi(k: Kiriman, semua: List<Transaksi>) {
        val ada = semua.find { it.id == k.transaksiId }
        aksiUlang(k, ada != null)?.let { tulis(k.transaksiId, it, ada?.isi, k.isi) }
        l.kotak.hapus(k.riwayatId)
    }

    fun buang(k: Kiriman) = l.kotak.hapus(k.riwayatId)

    /** Tidak menunggu server: selama offline, commit() baru selesai setelah tersambung lagi. */
    private fun tulis(id: String, aksi: String, sebelum: IsiTransaksi?, sesudah: IsiTransaksi) {
        val rid = UUID.randomUUID().toString()
        l.kotak.tambah(Kiriman(rid, id, kid, aksi, sesudah))
        val kini = FieldValue.serverTimestamp()
        val isi = petaDariIsi(sesudah)
        val bersama = mapOf("isi" to isi, "diubahOleh" to uid, "diubah" to kini, "riwayatId" to rid)
        val batch = l.db.batch()
        if (aksi == "BUAT") batch.set(koleksi.document(id), bersama + mapOf("dibuatOleh" to uid, "dibuat" to kini)) else batch.update(koleksi.document(id), bersama)
        batch.set(keluarga.collection("riwayat").document(rid), mapOf("transaksiId" to id, "aksi" to aksi, "sebelum" to sebelum?.let(::petaDariIsi), "sesudah" to isi, "oleh" to uid, "waktu" to kini))
        batch.commit().addOnSuccessListener { l.kotak.hapus(rid) }.addOnFailureListener { l.kotak.tandaiDitolak(rid) }
    }

    fun tutup() = lingkup.cancel()
}
