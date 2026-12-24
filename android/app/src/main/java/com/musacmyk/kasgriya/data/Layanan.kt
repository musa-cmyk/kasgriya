package com.musacmyk.kasgriya.data

import android.content.Context
import android.content.SharedPreferences
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.PersistentCacheSettings
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.QuerySnapshot
import com.google.firebase.firestore.SnapshotListenOptions
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.Transaction
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout

/** Sambungan ke Firebase beserta penyimpanan kecil di HP. */
class Layanan(ctx: Context, private val app: FirebaseApp = FirebaseApp.getInstance()) {
    private val nama = app.name.filter { it.isLetterOrDigit() }
    // Proyek "demo-" tidak pernah ada di server Google; dipakai hanya untuk uji dengan emulator.
    private val emulator = app.options.projectId?.startsWith("demo-") == true
    private val gembok = Mutex()
    val auth: FirebaseAuth = FirebaseAuth.getInstance(app).also { if (emulator) it.useEmulator("10.0.2.2", 9099) }
    val simpanan: SharedPreferences = ctx.getSharedPreferences("kasgriya-$nama", Context.MODE_PRIVATE)
    val kotak = KotakKeluar(File(ctx.filesDir, "kotak-$nama.json"))
    var db: FirebaseFirestore = buka()
        private set

    private fun buka() = FirebaseFirestore.getInstance(app).also {
        if (emulator) it.useEmulator("10.0.2.2", 8080)
        it.firestoreSettings = FirebaseFirestoreSettings.Builder(it.firestoreSettings)
            .setLocalCacheSettings(PersistentCacheSettings.newBuilder().setSizeBytes(FirebaseFirestoreSettings.CACHE_SIZE_UNLIMITED).build()).build()
    }

    private val lingkup = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    /** Menyelesaikan pekerjaan walaupun layar yang memintanya sudah tertutup. */
    suspend fun <T> tuntas(kerja: suspend () -> T): T = lingkup.async { kerja() }.await()

    /** Ditulis langsung ke server tanpa salinan lebih dulu di HP: gagal saat offline, tidak mengantre diam-diam. */
    suspend fun langsung(isi: Transaction.() -> Unit) { db.runTransaction { it.isi(); null }.await() }

    /**
     * Dipanggil sebelum membaca data milik [uid]. Menunggu pembersihan yang sedang berjalan, menyelesaikan yang terputus,
     * dan menghapus sisa akun lain (misalnya sesi dicabut server sehingga keluar tanpa lewat tombol).
     */
    suspend fun siapkan(uid: String) = gembok.withLock {
        val pemilik = simpanan.getString(PEMILIK, null)
        while (simpanan.getBoolean(PERLU_BERSIH, false) || (pemilik != null && pemilik != uid && simpanan.contains(PEMILIK))) {
            try { hapusSemua() } catch (e: FirebaseException) { delay(2_000) }
        }
        simpanan.edit().putString(PEMILIK, uid).apply()
    }

    fun tandaiBersih() { simpanan.edit().putBoolean(PERLU_BERSIH, true).commit() }

    /** Menghapus semua data keluarga dari HP ini. Data di server tidak berubah. */
    suspend fun bersihkan() { tandaiBersih(); gembok.withLock { if (simpanan.getBoolean(PERLU_BERSIH, false)) hapusSemua() } }

    private suspend fun hapusSemua() {
        tandaiBersih()
        db.terminate().await()
        db.clearPersistence().await()
        kotak.kosongkan()
        simpanan.edit().clear().commit()
        db = buka()
    }

    private companion object { const val PERLU_BERSIH = "perluBersih"; const val PEMILIK = "pemilik" }
}

class GalatPengguna(pesan: String) : Exception(pesan)

private const val BUTUH_INTERNET = "Tidak ada internet. Coba lagi saat tersambung."

/** Untuk tindakan yang memang butuh server. Pesan galatnya sudah siap dibaca pengguna. */
suspend fun <T> butuhServer(ditolak: String = "Kamu tidak punya izin untuk ini.", kerja: suspend () -> T): Result<T> = try {
    Result.success(withTimeout(20_000) { kerja() })
} catch (e: GalatPengguna) {
    Result.failure(e)
} catch (e: TimeoutCancellationException) {
    Result.failure(GalatPengguna(BUTUH_INTERNET))
} catch (e: CancellationException) {
    throw e
} catch (e: IllegalStateException) {
    Result.failure(GalatPengguna("Sambungan sedang ditutup. Coba lagi."))
} catch (e: FirebaseFirestoreException) {
    Result.failure(GalatPengguna(when (e.code) {
        FirebaseFirestoreException.Code.PERMISSION_DENIED -> ditolak
        FirebaseFirestoreException.Code.UNAVAILABLE -> BUTUH_INTERNET
        FirebaseFirestoreException.Code.RESOURCE_EXHAUSTED -> "Kuota gratis hari ini habis. Coba lagi besok siang."
        else -> "Terjadi kesalahan (${e.code}). Coba lagi."
    }))
}

suspend fun DocumentReference.dariServer(): DocumentSnapshot = get(Source.SERVER).await()

/** Pembacaan yang diputus server (kuota, gangguan) dicoba lagi, supaya layar tidak diam-diam berhenti diperbarui. */
private fun <T> Flow<T>.sambungLagi(): Flow<T> = retryWhen { e, n -> (e is FirebaseFirestoreException).also { if (it) delay(minOf(2_000L * (n + 1), 30_000L)) } }
    .catch { if (it !is IllegalStateException) throw it } // sambungan sudah ditutup karena keluar akun

fun DocumentReference.pantau(): Flow<DocumentSnapshot> = callbackFlow {
    val p = addSnapshotListener(MetadataChanges.INCLUDE) { s, galat -> if (galat != null) close(galat) else if (s != null) trySend(s) }
    awaitClose { p.remove() }
}.sambungLagi()

fun Query.pantau(pilihan: SnapshotListenOptions = SnapshotListenOptions.Builder().setMetadataChanges(MetadataChanges.INCLUDE).build()): Flow<QuerySnapshot> = callbackFlow {
    val p = addSnapshotListener(pilihan) { s, galat -> if (galat != null) close(galat) else if (s != null) trySend(s) }
    awaitClose { p.remove() }
}.sambungLagi()
