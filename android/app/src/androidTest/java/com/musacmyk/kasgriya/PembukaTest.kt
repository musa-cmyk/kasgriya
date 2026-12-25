package com.musacmyk.kasgriya

import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.musacmyk.kasgriya.ui.AdeganPembuka
import com.musacmyk.kasgriya.ui.KasgriyaTheme
import com.musacmyk.kasgriya.ui.LAMA_PEMBUKA
import com.musacmyk.kasgriya.ui.LayarPembuka
import java.io.FileInputStream
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PembukaTest {
    @get:Rule val r = createComposeRule()

    @Test fun selesai_sendiri_sekali() {
        var selesai = 0
        r.mainClock.autoAdvance = false
        r.setContent { KasgriyaTheme { LayarPembuka { selesai++ } } }
        r.mainClock.advanceTimeBy(LAMA_PEMBUKA / 2L); assertEquals(0, selesai)
        r.mainClock.advanceTimeBy(LAMA_PEMBUKA + 1_000L); r.runOnIdle { assertEquals(1, selesai) }
    }

    @Test fun ketukan_melewati_animasi() {
        var selesai = 0
        r.mainClock.autoAdvance = false
        r.setContent { KasgriyaTheme { LayarPembuka { selesai++ } } }
        r.mainClock.advanceTimeBy(300); r.onRoot().performClick()
        r.mainClock.advanceTimeBy(500); r.runOnIdle { assertEquals(1, selesai) }
        r.mainClock.advanceTimeBy(5_000); r.runOnIdle { assertEquals(1, selesai) }
    }

    /** Potret tiap tahap adegan untuk diperiksa mata dan dipakai di README. */
    @Test fun potret_adegan() {
        var t by mutableFloatStateOf(0f)
        r.setContent { KasgriyaTheme { AdeganPembuka(t) } }
        val alat = InstrumentationRegistry.getInstrumentation()
        (0..44).forEach { n ->
            r.runOnUiThread { t = n / 44f }; r.waitForIdle(); Thread.sleep(100)
            alat.uiAutomation.executeShellCommand("screencap -p /data/local/tmp/layar/pembuka-%02d.png".format(n)).use { FileInputStream(it.fileDescriptor).readBytes() }
        }
    }
}
