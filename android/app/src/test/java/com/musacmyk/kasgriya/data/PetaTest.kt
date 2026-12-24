package com.musacmyk.kasgriya.data

import com.musacmyk.kasgriya.uang.IsiTransaksi
import com.musacmyk.kasgriya.uang.Jenis
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PetaTest {
    private val isi = IsiTransaksi(Jenis.PINDAH, 25_000, "tunai", "bank", null, "pasar", LocalDate.of(2026, 12, 25), true)

    @Test fun bolak_balik_utuh() = assertEquals(isi, isiDariPeta(petaDariIsi(isi)))

    @Test fun semua_kolom_selalu_ditulis() = assertEquals(
        setOf("jenis", "nominal", "dompetId", "dompetTujuanId", "kategori", "catatan", "tanggal", "dihapus"),
        petaDariIsi(isi.copy(dompetTujuanId = null)).keys,
    )

    @Test fun data_rusak_tidak_membuat_aplikasi_berhenti() {
        val sah = petaDariIsi(isi)
        assertNull(isiDariPeta(null))
        assertNull(isiDariPeta(sah + ("jenis" to "BONUS")))
        assertNull(isiDariPeta(sah + ("nominal" to "25000")))
        assertNull(isiDariPeta(sah + ("tanggal" to "25/12/2026")))
    }
}
