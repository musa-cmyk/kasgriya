package com.musacmyk.kasgriya.uang

import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class HitungTest {
    private val hari = LocalDate.of(2026, 12, 25)
    private var nomor = 0
    private fun t(jenis: Jenis, nominal: Long, dompet: String = "tunai", tujuan: String? = null, tanggal: LocalDate = hari, dihapus: Boolean = false) =
        Transaksi("t${nomor++}", IsiTransaksi(jenis, nominal, dompet, tujuan, "Lainnya".takeIf { jenis == Jenis.MASUK || jenis == Jenis.KELUAR }, "", tanggal, dihapus), "ayah", "ayah", null, null, true, "r")

    @Test fun saldo_dari_semua_jenis() {
        val semua = listOf(t(Jenis.SALDO_AWAL, 1_000_000), t(Jenis.MASUK, 500_000), t(Jenis.KELUAR, 200_000), t(Jenis.SESUAI_TAMBAH, 7_000), t(Jenis.SESUAI_KURANG, 2_000))
        assertEquals(mapOf("tunai" to 1_305_000L), saldoPerDompet(semua))
    }

    @Test fun pindah_tidak_mengubah_total() {
        val saldo = saldoPerDompet(listOf(t(Jenis.SALDO_AWAL, 300_000), t(Jenis.PINDAH, 100_000, "tunai", "bank")))
        assertEquals(mapOf("tunai" to 200_000L, "bank" to 100_000L), saldo)
    }

    @Test fun sampah_tidak_dihitung() {
        val semua = listOf(t(Jenis.MASUK, 50_000), t(Jenis.KELUAR, 20_000, dihapus = true))
        assertEquals(50_000L, saldoPerDompet(semua)["tunai"])
        assertEquals(Ringkasan(50_000, 0), ringkasanBulan(semua, YearMonth.of(2026, 12)))
    }

    @Test fun ringkasan_hanya_masuk_dan_keluar() {
        val semua = listOf(t(Jenis.MASUK, 10), t(Jenis.KELUAR, 4), t(Jenis.PINDAH, 100, tujuan = "bank"), t(Jenis.SALDO_AWAL, 100), t(Jenis.SESUAI_TAMBAH, 100), t(Jenis.SESUAI_KURANG, 100))
        assertEquals(Ringkasan(10, 4), ringkasanBulan(semua, YearMonth.of(2026, 12)))
    }

    @Test fun ringkasan_batas_bulan() {
        val semua = listOf(t(Jenis.KELUAR, 1, tanggal = LocalDate.of(2026, 11, 30)), t(Jenis.KELUAR, 2, tanggal = LocalDate.of(2026, 12, 1)))
        assertEquals(1L, ringkasanBulan(semua, YearMonth.of(2026, 11)).keluar)
        assertEquals(2L, ringkasanBulan(semua, YearMonth.of(2026, 12)).keluar)
    }

    @Test fun saldo_boleh_minus() = assertEquals(-5_000L, saldoPerDompet(listOf(t(Jenis.KELUAR, 5_000)))["tunai"])

    @Test fun penyesuaian_tiga_arah() {
        assertEquals(IsiTransaksi(Jenis.SESUAI_TAMBAH, 20_000, "tunai", tanggal = hari), penyesuaian(100_000, 120_000, "tunai", hari))
        assertEquals(IsiTransaksi(Jenis.SESUAI_KURANG, 30_000, "tunai", tanggal = hari), penyesuaian(100_000, 70_000, "tunai", hari))
        assertNull(penyesuaian(100_000, 100_000, "tunai", hari))
    }

    @Test fun periksa_menolak_yang_salah() {
        val sah = IsiTransaksi(Jenis.KELUAR, 25_000, "tunai", kategori = "Belanja dapur", tanggal = hari)
        assertNull(periksa(sah))
        assertNull(periksa(sah.copy(nominal = 999_999_999_999)))
        assertNotNull(periksa(sah.copy(nominal = 0)))
        assertNotNull(periksa(sah.copy(nominal = -1)))
        assertNotNull(periksa(sah.copy(nominal = 1_000_000_000_000)))
        assertEquals("Pilih kategorinya dulu.", periksa(sah.copy(kategori = null)))
        assertNotNull(periksa(sah.copy(catatan = "x".repeat(201))))
        val pindah = IsiTransaksi(Jenis.PINDAH, 1, "tunai", "bank", tanggal = hari)
        assertNull(periksa(pindah))
        assertNotNull(periksa(pindah.copy(dompetTujuanId = "tunai")))
        assertNotNull(periksa(pindah.copy(dompetTujuanId = null)))
    }
}
