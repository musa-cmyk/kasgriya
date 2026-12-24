package com.musacmyk.kasgriya.ui

import androidx.compose.ui.text.AnnotatedString
import org.junit.Assert.assertEquals
import org.junit.Test

class KolomUangTest {
    @Test fun nominal_tampil_dengan_titik() = assertEquals("1.250.000", TitikRibuan.filter(AnnotatedString("1250000")).text.text)

    @Test fun kursor_selalu_kembali_ke_angka_yang_sama() = (0..12).forEach { panjang ->
        val h = TitikRibuan.filter(AnnotatedString("123456789012".take(panjang)))
        (0..panjang).forEach { i ->
            val letak = h.offsetMapping.originalToTransformed(i)
            assert(letak in 0..h.text.length) { "$panjang/$i -> $letak" }
            assertEquals("$panjang/$i", i, h.offsetMapping.transformedToOriginal(letak))
        }
        assertEquals(h.text.length, h.offsetMapping.originalToTransformed(panjang))
    }
}
