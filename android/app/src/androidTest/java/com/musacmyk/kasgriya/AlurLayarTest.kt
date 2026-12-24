package com.musacmyk.kasgriya

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.lifecycle.Lifecycle
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.musacmyk.kasgriya.uang.IsiTransaksi
import com.musacmyk.kasgriya.uang.Jenis
import java.io.FileInputStream
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Alur suami di layar sungguhan, dengan istri di "HP" kedua. Semua data fiktif. */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class AlurLayarTest {
    @get:Rule val r = createAndroidComposeRule<MainActivity>()
    private val alat = InstrumentationRegistry.getInstrumentation()
    private val acak = UUID.randomUUID().toString().take(8)
    private var nomor = 1

    private fun potret(nama: String) {
        r.waitForIdle(); Thread.sleep(600)
        alat.uiAutomation.executeShellCommand("screencap -p /data/local/tmp/layar/%02d-%s.png".format(nomor++, nama)).use { FileInputStream(it.fileDescriptor).readBytes() }
    }
    private fun tunggu(teks: String) = try { r.waitUntilAtLeastOneExists(hasText(teks, substring = true), 30_000) } catch (e: Throwable) { potret("GAGAL"); throw e }
    private fun ketuk(teks: String) { tunggu(teks); r.onAllNodesWithText(teks).onFirst().let { n -> runCatching { n.performScrollTo() }; n.performClick() } }
    private fun isi(label: String, teks: String) = r.onNode(hasText(label) and hasSetTextAction()).performTextInput(teks).also { r.waitForIdle(); Thread.sleep(500) } // papan ketik selesai bergerak

    @Test fun suami_mencatat_istri_melihat() {
        tunggu("Belum punya akun"); potret("masuk")
        ketuk("Belum punya akun"); isi("Nama", "Budi"); isi("Email", "budi-$acak@contoh.test"); isi("Kata sandi", "rahasia-123"); ketuk("Daftar")
        tunggu("Salin kode akun"); potret("belum-terdaftar")
        beriIzin((alat.targetContext.applicationContext as Aplikasi).layanan.auth.uid!!)
        tunggu("Nama keluarga"); isi("Nama keluarga", "Keluarga Budi"); ketuk("Buat keluarga")
        tunggu("Berapa uang yang ada sekarang?"); potret("beranda-kosong")

        ketuk("Isi saldo awal"); isi("Tunai", "500000"); isi("Bank", "3000000"); ketuk("Simpan")
        tunggu("Rp3.500.000")
        ketuk("Catat"); isi("Jumlah", "85000"); ketuk("Belanja dapur")
        // Pindah aplikasi sebentar, misalnya mengecek m-banking: isian harus tetap ada.
        r.activityRule.scenario.moveToState(Lifecycle.State.CREATED); Thread.sleep(1_500); r.activityRule.scenario.moveToState(Lifecycle.State.RESUMED); Thread.sleep(1_500)
        tunggu("Simpan"); r.onNode(hasText("Jumlah") and hasSetTextAction()).assertTextContains("85.000")
        potret("catat"); ketuk("Simpan")
        tunggu("Rp3.415.000")

        val ibu = Hp(alat.targetContext, "Ani", acak)
        r.onNodeWithContentDescription("Keluarga").performClick(); ketuk("Buat kode undangan"); tunggu("Bagikan")
        val kode = r.onNode(hasText(Regex("[A-Z2-9]{4}-[A-Z2-9]{4}"))).fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsProperties.Text].first().text
        runBlocking { ibu.masuk(); ibu.keluarga.gabung(kode).getOrThrow() }
        tunggu("Ani ingin bergabung"); potret("permohonan"); ketuk("Setujui sebagai istri")
        runBlocking {
            ibu.buka()
            assertEquals(3, ibu.tunggu { it.size == 3 }.size)
            ibu.kas.buat(IsiTransaksi(Jenis.KELUAR, 25_000, "tunai", null, "Transportasi", "ojek ke pasar", LocalDate.now()))
        }
        r.onNodeWithContentDescription("Kembali").performClick()
        tunggu("Rp3.390.000"); tunggu("ojek ke pasar"); potret("beranda")

        ketuk("Transportasi"); tunggu("Dicatat oleh Ani"); ketuk("Ubah")
        r.onNode(hasText("Jumlah") and hasSetTextAction()).performTextReplacement("30000"); ketuk("Simpan")
        tunggu("Jumlah: Rp25.000 → Rp30.000"); potret("jejak")
        ketuk("Hapus"); tunggu("Catatan ini ada di Sampah"); ketuk("Pulihkan"); tunggu("Dipulihkan oleh Budi")
        r.onNodeWithContentDescription("Kembali").performClick(); tunggu("Rp3.385.000")
        runBlocking { assertEquals(30_000L, ibu.tunggu { l -> l.any { it.isi.nominal == 30_000L && !it.isi.dihapus } }.first { it.isi.catatan == "ojek ke pasar" }.isi.nominal) }

        ketuk("Bank"); isi("Uang sebenarnya", "2990000"); tunggu("Kurang Rp10.000"); potret("betulkan"); ketuk("Betulkan saldo")
        tunggu("Rp3.375.000"); ketuk("Semua"); tunggu("Pencatat"); potret("riwayat")
        r.onNodeWithContentDescription("Kembali").performClick(); r.onNodeWithContentDescription("Pengaturan").performClick(); tunggu("Keluar akun"); potret("pengaturan")
        ketuk("Keluar akun"); tunggu("tetap ada di server"); ketuk("Keluar"); tunggu("Belum punya akun")
        ibu.kas.tutup()
    }

    @Test fun u0() = suami_mencatat_istri_melihat()
    @Test fun u1() = suami_mencatat_istri_melihat()
    @Test fun u2() = suami_mencatat_istri_melihat()
    @Test fun u3() = suami_mencatat_istri_melihat()
    @Test fun u4() = suami_mencatat_istri_melihat()

    @org.junit.After fun bersih() = runBlocking { (alat.targetContext.applicationContext as Aplikasi).akun.keluar() }

    private fun hasText(pola: Regex) = androidx.compose.ui.test.SemanticsMatcher("cocok $pola") { n ->
        n.config.getOrElse(androidx.compose.ui.semantics.SemanticsProperties.Text) { emptyList() }.any { pola.matches(it.text) }
    }
}
