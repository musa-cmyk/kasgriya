package com.musacmyk.kasgriya

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.musacmyk.kasgriya.data.AkunRepo
import com.musacmyk.kasgriya.data.KasRepo
import com.musacmyk.kasgriya.data.KeluargaRepo
import com.musacmyk.kasgriya.data.Layanan
import com.musacmyk.kasgriya.data.Status
import com.musacmyk.kasgriya.uang.Transaksi
import java.net.HttpURLConnection
import java.net.URL
import java.time.Duration
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals

/** Satu "HP" uji dengan penyimpanan sendiri, terhubung ke emulator Firebase. */
class Hp(ctx: Context, val nama: String, private val acak: String) {
    val app: FirebaseApp = FirebaseApp.initializeApp(ctx, FirebaseOptions.Builder().setProjectId("demo-kas").setApplicationId("1:1:android:$nama$acak").setApiKey("tiruan").build(), "$nama$acak")
    val layanan = Layanan(ctx, app)
    val akun = AkunRepo(layanan)
    val keluarga = KeluargaRepo(layanan)
    lateinit var kas: KasRepo
    suspend fun masuk() = akun.daftar(nama, "$nama-$acak@contoh.test", "rahasia-123").getOrThrow()
    suspend fun aktif() = withTimeout(20_000) { keluarga.status.first { it is Status.Aktif } as Status.Aktif }
    suspend fun buka(mundur: Duration = Duration.ofMinutes(10)) { val s = aktif(); kas = KasRepo(layanan, s.kid, s.uid, mundur) }
    suspend fun tunggu(syarat: (List<Transaksi>) -> Boolean) = withTimeout(30_000) { kas.transaksi().first(syarat) }
    suspend fun offline() = layanan.db.disableNetwork().await()
    suspend fun online() = layanan.db.enableNetwork().await()
}

fun beriIzin(uid: String) = tanam("izin", uid, """{"fields":{"nama":{"stringValue":"uji"}}}""")

/** Menulis langsung ke emulator sebagai pemilik proyek, seperti lewat Firebase Console. */
fun tanam(koleksi: String, id: String, isi: String) {
    val k = URL("http://10.0.2.2:8080/v1/projects/demo-kas/databases/(default)/documents/$koleksi?documentId=$id").openConnection() as HttpURLConnection
    k.requestMethod = "POST"; k.setRequestProperty("Authorization", "Bearer owner"); k.setRequestProperty("Content-Type", "application/json"); k.doOutput = true
    k.outputStream.use { it.write(isi.toByteArray()) }
    assertEquals(200, k.responseCode)
}
