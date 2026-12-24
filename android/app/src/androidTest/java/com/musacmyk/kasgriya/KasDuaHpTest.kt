package com.musacmyk.kasgriya

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.musacmyk.kasgriya.data.AkunRepo
import com.musacmyk.kasgriya.data.KasRepo
import com.musacmyk.kasgriya.data.KeluargaRepo
import com.musacmyk.kasgriya.data.Layanan
import com.musacmyk.kasgriya.data.Peran
import com.musacmyk.kasgriya.data.Status
import com.musacmyk.kasgriya.uang.IsiTransaksi
import com.musacmyk.kasgriya.uang.Jenis
import com.musacmyk.kasgriya.uang.Transaksi
import com.musacmyk.kasgriya.uang.saldoPerDompet
import java.net.HttpURLConnection
import java.net.URL
import java.time.Duration
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Dua "HP" di satu emulator, terhubung ke emulator Firebase dengan aturan server yang asli. */
@RunWith(AndroidJUnit4::class)
class KasDuaHpTest {
    private val ctx = InstrumentationRegistry.getInstrumentation().targetContext
    private val acak = UUID.randomUUID().toString().take(8)
    private lateinit var ayah: Hp
    private lateinit var ibu: Hp

    private fun belanja(nominal: Long, catatan: String = "") = IsiTransaksi(Jenis.KELUAR, nominal, "tunai", null, "Belanja dapur", catatan, LocalDate.of(2026, 12, 25))

    @Before fun siapkan() = runBlocking {
        ayah = Hp(ctx, "ayah", acak); ibu = Hp(ctx, "ibu", acak)
        ayah.masuk(); ibu.masuk()
        beriIzin(ayah.layanan.auth.uid!!)
        ayah.keluarga.buat("Keluarga Contoh").getOrThrow(); ayah.buka()
        ibu.keluarga.gabung(ayah.keluarga.buatKode().getOrThrow()).getOrThrow()
        withTimeout(20_000) { ibu.keluarga.status.first { it == Status.Menunggu } }
        val p = withTimeout(20_000) { ayah.keluarga.permohonan().first { it.isNotEmpty() } }.single()
        assertEquals("ibu", p.nama)
        ayah.keluarga.setujui(p).getOrThrow(); ibu.buka()
        assertEquals(Peran.ISTRI, ibu.aktif().peran)
    }

    @After fun tutup() { listOf(ayah, ibu).forEach { it.kas.tutup() } }

    @Test fun catatan_muncul_di_hp_lain() = runBlocking {
        ayah.kas.buat(belanja(25_000, "sayur"))
        val t = ibu.tunggu { it.size == 1 && it[0].terkirim }.single()
        assertEquals("sayur", t.isi.catatan)
        withTimeout(20_000) { ayah.layanan.kotak.isi.first { it.isEmpty() } }; Unit
    }

    @Test fun dua_hp_offline_lalu_sama() = runBlocking {
        ayah.offline(); ibu.offline()
        repeat(3) { ayah.kas.buat(belanja(1_000)); ibu.kas.buat(belanja(10_000)) }
        assertEquals(3, ayah.tunggu { it.size == 3 }.count { !it.terkirim })
        ayah.online(); ibu.online()
        val a = ayah.tunggu { l -> l.size == 6 && l.all { it.terkirim } }; val b = ibu.tunggu { l -> l.size == 6 && l.all { it.terkirim } }
        assertEquals(mapOf("tunai" to -33_000L), saldoPerDompet(a)); assertEquals(saldoPerDompet(a), saldoPerDompet(b))
    }

    @Test fun dua_hp_ubah_transaksi_sama() = runBlocking {
        val id = ayah.kas.buat(belanja(20_000))
        val awal = ayah.tunggu { it.size == 1 && it[0].terkirim }.single(); val awalIbu = ibu.tunggu { it.size == 1 }.single()
        ayah.offline(); ibu.offline()
        ayah.kas.ubah(awal, awal.isi.copy(nominal = 30_000)); ibu.kas.ubah(awalIbu, awalIbu.isi.copy(nominal = 40_000))
        ayah.online(); ayah.tunggu { it[0].terkirim && it[0].isi.nominal == 30_000L }; ibu.online()
        ayah.tunggu { it[0].isi.nominal == 40_000L }; ibu.tunggu { it[0].terkirim && it[0].isi.nominal == 40_000L }
        val r = withTimeout(20_000) { ayah.kas.riwayat(id).first { it.size == 3 } }
        assertEquals(setOf(20_000L, 30_000L, 40_000L), r.map { it.sesudah.nominal }.toSet())
        assertTrue(ayah.layanan.kotak.isi.value.isEmpty())
    }

    @Test fun ditolak_server_tidak_hilang() = runBlocking {
        ibu.offline(); ibu.kas.buat(belanja(77_000, "beras"))
        ayah.keluarga.keluarkan(ibu.layanan.auth.uid!!).getOrThrow()
        ibu.online()
        val gagal = withTimeout(30_000) { ibu.layanan.kotak.isi.first { l -> l.any { it.ditolak } } }.single()
        assertEquals(belanja(77_000, "beras"), gagal.isi)
        withTimeout(20_000) { ibu.keluarga.status.first { it is Status.Dikeluarkan } }; Unit
    }

    @Test fun unduh_hanya_yang_berubah() = runBlocking {
        repeat(120) { ayah.kas.buat(belanja(1_000L + it)) }
        ayah.tunggu { l -> l.size == 120 && l.all { it.terkirim } }; ibu.tunggu { it.size == 120 }
        withTimeout(20_000) { ibu.kas.penanda.first { it != null } }
        ibu.kas.tutup(); ibu.offline()
        val satu = ayah.tunggu { it.size == 120 }.first { it.isi.nominal == 1_005L }
        ayah.kas.ubah(satu, satu.isi.copy(nominal = 999)); ayah.tunggu { l -> l.any { it.isi.nominal == 999L && it.terkirim } }
        ibu.buka(Duration.ZERO); assertEquals(120, ibu.tunggu { it.size == 120 }.size)
        ibu.online()
        assertEquals(120, ibu.tunggu { l -> l.any { it.isi.nominal == 999L } }.size)
        assertTrue("diterima ${ibu.kas.diterimaServer}", ibu.kas.diterimaServer in 1..3)
    }

    @Test fun status_tidak_berkedip_saat_sinyal_naik_turun() = runBlocking {
        val terlihat = java.util.Collections.synchronizedList(mutableListOf<Status>())
        val pantau = launch(Dispatchers.Default) { ayah.keluarga.status.collect { terlihat += it } }
        repeat(3) { ayah.offline(); delay(700); ayah.online(); delay(1_500) }
        pantau.cancel()
        val sejakAktif = terlihat.dropWhile { it !is Status.Aktif }
        assertEquals(terlihat.toString(), 1, sejakAktif.size)
    }

    @Test fun langsung_mencatat_setelah_membuat_keluarga() = runBlocking {
        repeat(6) { n ->
            val hp = Hp(ctx, "baru$n", acak); hp.masuk(); beriIzin(hp.layanan.auth.uid!!)
            val membuat = launch(Dispatchers.Default) { hp.keluarga.buat("Keluarga $n").getOrThrow() }
            hp.buka(); hp.kas.buat(belanja(1_000))
            assertEquals("percobaan $n", 1, hp.tunggu { l -> l.size == 1 && l.all { it.terkirim } }.size)
            membuat.join(); hp.kas.tutup()
        }
    }

    @Test fun hp_baru_tidak_menampilkan_saldo_sebelum_selesai_mengunduh() = runBlocking {
        ayah.kas.buat(belanja(5_000)); ibu.tunggu { it.size == 1 }
        val baru = Hp(ctx, "hpbaru", acak)
        baru.layanan.auth.signInWithEmailAndPassword("ibu-$acak@contoh.test", "rahasia-123").await()
        val s = baru.aktif(); baru.offline(); baru.kas = KasRepo(baru.layanan, s.kid, s.uid)
        assertEquals(0, baru.tunggu { true }.size); assertEquals(false, baru.kas.lengkap.value)
        baru.online(); withTimeout(20_000) { baru.kas.lengkap.first { it } }
        assertEquals(1, baru.tunggu { it.isNotEmpty() }.size); baru.kas.tutup()
    }

    @Test fun ganti_akun_membersihkan_data() = runBlocking {
        ayah.kas.buat(belanja(5_000)); ibu.tunggu { it.size == 1 }
        ibu.kas.tutup(); ibu.akun.keluar()
        withTimeout(10_000) { ibu.keluarga.status.first { it == Status.BelumMasuk } }
        val sisa = ibu.layanan.db.collectionGroup("transaksi").get(com.google.firebase.firestore.Source.CACHE).await()
        assertEquals(0, sisa.size())
        assertTrue(ibu.layanan.simpanan.all.isEmpty())
    }
}
