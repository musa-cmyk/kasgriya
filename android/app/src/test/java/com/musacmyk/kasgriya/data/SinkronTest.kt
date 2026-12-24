package com.musacmyk.kasgriya.data

import java.time.Duration
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SinkronTest {
    private val jam10 = Instant.parse("2026-12-25T10:00:00Z")

    @Test fun batas_unduh() {
        assertNull(batasUnduh(null))
        assertEquals(Instant.parse("2026-12-25T09:50:00Z"), batasUnduh(jam10))
        assertEquals(jam10, batasUnduh(jam10, Duration.ZERO))
    }

    @Test fun penanda_tidak_maju_dari_data_cache() {
        assertEquals(jam10, penandaBaru(jam10, dariCache = true, diubah = listOf(jam10.plusSeconds(60))))
        assertNull(penandaBaru(null, dariCache = true, diubah = listOf(jam10)))
    }

    @Test fun penanda_maju_ke_yang_terbaru_dari_server() {
        assertEquals(jam10.plusSeconds(60), penandaBaru(jam10, false, listOf(jam10.plusSeconds(60), jam10.minusSeconds(5))))
        assertEquals(jam10, penandaBaru(jam10, false, emptyList()))
        assertEquals(jam10, penandaBaru(jam10, false, listOf(jam10.minusSeconds(5))))
    }
}
