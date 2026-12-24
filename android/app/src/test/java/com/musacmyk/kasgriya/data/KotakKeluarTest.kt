package com.musacmyk.kasgriya.data

import com.musacmyk.kasgriya.uang.IsiTransaksi
import com.musacmyk.kasgriya.uang.Jenis
import java.io.File
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class KotakKeluarTest {
    @get:Rule val folder = TemporaryFolder()
    private val berkas get() = File(folder.root, "kotak.json")
    private val isi = IsiTransaksi(Jenis.KELUAR, 25_000, "tunai", null, "Belanja dapur", "sayur \"segar\"", LocalDate.of(2026, 12, 25))
    private fun kiriman(rid: String) = Kiriman(rid, "t-$rid", "k1", "BUAT", isi)

    @Test fun bertahan_setelah_ditutup() {
        KotakKeluar(berkas).tambah(kiriman("r1"))
        assertEquals(listOf(kiriman("r1")), KotakKeluar(berkas).isi.value)
    }

    @Test fun terkirim_dihapus_dari_kotak() {
        val kotak = KotakKeluar(berkas)
        kotak.tambah(kiriman("r1")); kotak.tambah(kiriman("r2")); kotak.hapus("r1")
        assertEquals(listOf("r2"), KotakKeluar(berkas).isi.value.map { it.riwayatId })
    }

    @Test fun yang_ditolak_tetap_tersimpan_beserta_isinya() {
        KotakKeluar(berkas).run { tambah(kiriman("r1")); tandaiDitolak("r1") }
        assertEquals(listOf(kiriman("r1").copy(ditolak = true)), KotakKeluar(berkas).isi.value)
    }

    @Test fun berkas_rusak_disimpan_bukan_dihapus() {
        berkas.writeText("{rusak")
        assertTrue(KotakKeluar(berkas).isi.value.isEmpty())
        assertEquals("{rusak", File(folder.root, "kotak.json.rusak").readText())
    }

    @Test fun mengulang_tidak_menggandakan() {
        assertEquals("BUAT", aksiUlang(kiriman("r").copy(aksi = "UBAH"), sudahAda = false))
        assertEquals("UBAH", aksiUlang(kiriman("r"), sudahAda = true))
        assertEquals("HAPUS", aksiUlang(kiriman("r").copy(aksi = "HAPUS", isi = isi.copy(dihapus = true)), sudahAda = true))
        assertEquals(null, aksiUlang(kiriman("r").copy(aksi = "HAPUS", isi = isi.copy(dihapus = true)), sudahAda = false))
    }
}
