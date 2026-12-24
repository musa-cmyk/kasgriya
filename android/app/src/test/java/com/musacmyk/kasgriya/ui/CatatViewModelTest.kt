package com.musacmyk.kasgriya.ui

import com.musacmyk.kasgriya.data.Kas
import com.musacmyk.kasgriya.uang.IsiTransaksi
import com.musacmyk.kasgriya.uang.Jenis
import com.musacmyk.kasgriya.uang.Transaksi
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CatatViewModelTest {
    private val hari = LocalDate.of(2026, 12, 25)
    private val dibuat = mutableListOf<IsiTransaksi>()
    private val diubah = mutableListOf<Pair<String, IsiTransaksi>>()
    private var terakhir = "bank"
    private val kas = object : Kas {
        override fun buat(isi: IsiTransaksi): String { dibuat += isi; return "t" }
        override fun ubah(lama: Transaksi, baru: IsiTransaksi) { diubah += lama.id to baru }
    }
    private val ingatan = object : DompetTerakhir { override var id: String? get() = terakhir; set(v) { terakhir = v!! } }
    private fun vm(lama: Transaksi? = null) = CatatViewModel(kas, { hari }, ingatan, listOf("tunai", "bank"), lama)

    @Test fun simpan_paling_singkat() {
        val v = vm(); v.ketik("25000"); v.pilihKategori("Belanja dapur")
        assertTrue(v.simpan())
        assertEquals(listOf(IsiTransaksi(Jenis.KELUAR, 25_000, "bank", null, "Belanja dapur", "", hari)), dibuat)
    }

    @Test fun ketuk_simpan_dua_kali_satu_catatan() {
        val v = vm(); v.ketik("25000"); v.pilihKategori("Belanja dapur")
        v.simpan(); v.simpan()
        assertEquals(1, dibuat.size)
    }

    @Test fun tanpa_kategori_ada_pesan() {
        val v = vm(); v.ketik("25000")
        assertFalse(v.simpan())
        assertEquals("Pilih kategorinya dulu.", v.state.value.pesan)
        v.pilihKategori("Rumah")
        assertNull(v.state.value.pesan)
        assertTrue(v.simpan())
        assertEquals(1, dibuat.size)
    }

    @Test fun hanya_angka_yang_diterima() {
        val v = vm(); v.ketik("Rp 1.250.000,-")
        assertEquals("1250000", v.state.value.angka)
        v.ketik("0025"); assertEquals("25", v.state.value.angka)
        v.ketik("1234567890123456"); assertEquals("123456789012", v.state.value.angka)
    }

    @Test fun ganti_jenis_mengosongkan_kategori_yang_tidak_cocok() {
        val v = vm(); v.ketik("1"); v.pilihKategori("Belanja dapur"); v.pilihJenis(Jenis.MASUK)
        assertNull(v.state.value.kategori)
        v.pilihJenis(Jenis.PINDAH)
        assertEquals("tunai", v.state.value.tujuan)
        assertTrue(v.simpan())
        assertEquals(IsiTransaksi(Jenis.PINDAH, 1, "bank", "tunai", null, "", hari), dibuat.single())
    }

    @Test fun mengubah_mempertahankan_id() {
        val lama = Transaksi("t9", IsiTransaksi(Jenis.KELUAR, 5, "tunai", null, "Rumah", "lama", hari.minusDays(3)), "ibu", "ibu", null, null, true, "r")
        val v = vm(lama); v.ketik("7")
        assertTrue(v.simpan())
        assertEquals(listOf("t9" to lama.isi.copy(nominal = 7)), diubah)
        assertTrue(dibuat.isEmpty())
        assertEquals("bank", terakhir)
    }
}
