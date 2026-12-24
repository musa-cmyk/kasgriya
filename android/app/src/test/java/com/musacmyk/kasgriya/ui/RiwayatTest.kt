package com.musacmyk.kasgriya.ui

import com.musacmyk.kasgriya.data.Riwayat
import com.musacmyk.kasgriya.uang.IsiTransaksi
import com.musacmyk.kasgriya.uang.Jenis
import com.musacmyk.kasgriya.uang.Transaksi
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Test

class RiwayatTest {
    private val dompet = mapOf("tunai" to "Tunai", "bank" to "Bank")
    private fun t(id: String, isi: IsiTransaksi, oleh: String = "ayah") = Transaksi(id, isi, oleh, oleh, null, null, true, "r")
    private val dasar = IsiTransaksi(Jenis.KELUAR, 25_000, "tunai", null, "Transportasi", "bensin motor", LocalDate.of(2026, 12, 25))
    private val semua = listOf(
        t("a", dasar),
        t("b", dasar.copy(kategori = "Rumah", catatan = "", nominal = 1_250_000), "ibu"),
        t("c", dasar.copy(tanggal = LocalDate.of(2026, 11, 2))),
        t("d", IsiTransaksi(Jenis.PINDAH, 100, "bank", "tunai", tanggal = LocalDate.of(2026, 12, 1))),
        t("e", dasar.copy(dihapus = true)),
    )
    private fun id(s: Saringan) = saring(semua, s).map { it.id }

    @Test fun sampah_tidak_muncul_di_riwayat() = assertEquals(listOf("a", "b", "c", "d"), id(Saringan()))
    @Test fun saring_gabungan() = assertEquals(listOf("a"), id(Saringan(YearMonth.of(2026, 12), "Transportasi", null, "ayah")))
    @Test fun saring_dompet_termasuk_tujuan_pindah() = assertEquals(listOf("d"), id(Saringan(dompetId = "tunai", kata = "pindah")))

    @Test fun cari_catatan_kategori_nominal() {
        assertEquals(listOf("a", "c"), id(Saringan(kata = "BENSIN")))
        assertEquals(listOf("b"), id(Saringan(kata = "rumah")))
        assertEquals(listOf("b"), id(Saringan(kata = "1250000")))
        assertEquals(listOf("b"), id(Saringan(kata = "1.250.000")))
        assertEquals(emptyList<String>(), id(Saringan(kata = "tidak ada")))
    }

    @Test fun kalimat_hanya_yang_berubah() {
        val r = Riwayat("r", "UBAH", dasar, dasar.copy(nominal = 20_000, dompetId = "bank"), "ibu", null)
        assertEquals(listOf("Jumlah: Rp25.000 → Rp20.000", "Dompet: Tunai → Bank"), kalimatPerubahan(r, dompet))
        assertEquals(emptyList<String>(), kalimatPerubahan(r.copy(aksi = "BUAT", sebelum = null), dompet))
    }

    @Test fun anggota_lama_tetap_bernama() {
        assertEquals("Ani", namaAnggota("ibu", mapOf("ibu" to "Ani")))
        assertEquals("Mantan anggota", namaAnggota("x", mapOf("ibu" to "Ani")))
    }
}
