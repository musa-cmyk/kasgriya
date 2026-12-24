package com.musacmyk.kasgriya.data

import java.security.SecureRandom
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KeluargaRepoTest {
    private fun <T> server(n: T) = Bacaan(n, true)
    private fun <T> cache(n: T) = Bacaan(n, false)

    @Test fun kode_delapan_huruf_tanpa_yang_mirip() = repeat(300) {
        val kode = buatKodeAcak(SecureRandom())
        assertTrue(kode, kode.matches(Regex("^[A-HJKMNP-Z2-9]{8}$")))
    }

    @Test fun kode_diketik_bebas_tetap_dikenali() {
        listOf("abcd-efgh", " ABCDEFGH ", "abcd efgh").forEach { assertEquals("ABCDEFGH", rapikanKode(it)) }
    }

    @Test fun status_akun() {
        assertEquals(Status.BelumMasuk, tentukanStatus(Masukan(null)))
        assertEquals(Status.Memuat, tentukanStatus(Masukan("a")))
        assertEquals(Status.BelumGabung("a", true), tentukanStatus(Masukan("a", server(null), izin = server(true))))
        assertEquals(Status.BelumGabung("a", false), tentukanStatus(Masukan("a", server(null), izin = server(false))))
        assertEquals(Status.Aktif("k", "a", Peran.ISTRI), tentukanStatus(Masukan("a", server("k"), server(Peran.ISTRI))))
        assertEquals(Status.Menunggu, tentukanStatus(Masukan("a", server("k"), server(null), server(true))))
        assertEquals(Status.BelumGabung("a", false), tentukanStatus(Masukan("a", server("k"), server(null), server(false), server(false))))
    }

    @Test fun offline_tidak_dikira_dikeluarkan() {
        assertEquals(Status.Aktif("k", "a", Peran.KEPALA), tentukanStatus(Masukan("a", cache("k"), cache(Peran.KEPALA), pernahAktif = "k")))
        assertEquals(Status.Memuat, tentukanStatus(Masukan("a", cache("k"), cache(null), pernahAktif = "k")))
        assertEquals(Status.Memuat, tentukanStatus(Masukan("a", cache(null))))
    }

    @Test fun dikeluarkan_hanya_kalau_server_yang_bilang() =
        assertEquals(Status.Dikeluarkan("k"), tentukanStatus(Masukan("a", server("k"), server(null), server(false), pernahAktif = "k")))

    @Test fun sandi_dan_nama_diperiksa_sebelum_mendaftar() {
        assertEquals("Isi namamu dulu.", periksaDaftar(" ", "a@contoh.test", "rahasia-1"))
        assertEquals("Alamat email belum benar.", periksaDaftar("Ani", "ani", "rahasia-1"))
        assertEquals("Kata sandi minimal 8 huruf.", periksaDaftar("Ani", "a@contoh.test", "pendek1"))
        assertEquals(null, periksaDaftar("Ani", " a@contoh.test ", "rahasia-1"))
    }

    @Test fun pesan_galat_bahasa_indonesia() {
        val kasus = listOf("ERROR_INVALID_CREDENTIAL", "ERROR_EMAIL_ALREADY_IN_USE", "ERROR_WEAK_PASSWORD", "ERROR_TOO_MANY_REQUESTS", "APA_SAJA")
        val pesan = kasus.map(::pesanAkun)
        assertEquals("Email atau kata sandi salah.", pesan[0])
        assertEquals("Email ini sudah terdaftar. Coba masuk.", pesan[1])
        assertEquals(kasus.size, pesan.toSet().size)
        pesan.forEach { assertFalse(it, it.contains("ERROR")) }
    }
}
