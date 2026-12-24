package com.musacmyk.kasgriya.uang

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RupiahTest {
    @Test fun format_rupiah() {
        assertEquals("Rp1.250.000", rupiah(1_250_000))
        assertEquals("Rp0", rupiah(0))
        assertEquals("-Rp5.000", rupiah(-5_000))
        assertEquals("Rp999", rupiah(999))
    }

    @Test fun baca_nominal() {
        assertEquals(25_000L, bacaNominal("25.000"))
        assertEquals(25_000L, bacaNominal(" 25000 "))
        listOf("", "abc", "2,5", "-5", "99999999999999999999").forEach { assertNull(it, bacaNominal(it)) }
    }
}
