package com.musacmyk.kasgriya

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.musacmyk.kasgriya.data.Status
import com.musacmyk.kasgriya.ui.KasgriyaTheme
import com.musacmyk.kasgriya.ui.LayarBelumGabung
import com.musacmyk.kasgriya.ui.LayarDikeluarkan
import com.musacmyk.kasgriya.ui.LayarKas
import com.musacmyk.kasgriya.ui.LayarMasuk
import com.musacmyk.kasgriya.ui.LayarMemuat
import com.musacmyk.kasgriya.ui.LayarMenunggu
import com.musacmyk.kasgriya.ui.LayarPembuka

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val a = application as Aplikasi
        setContent {
            KasgriyaTheme {
                var pembuka by rememberSaveable { mutableStateOf(savedInstanceState == null) }
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Surface(Modifier.safeDrawingPadding().imePadding(), color = MaterialTheme.colorScheme.background) {
                        val status by a.status.collectAsStateWithLifecycle()
                        when (val s = status) {
                            Status.Memuat -> LayarMemuat()
                            Status.BelumMasuk -> LayarMasuk(a.akun)
                            is Status.BelumGabung -> LayarBelumGabung(s, a.keluarga, a.akun)
                            Status.Menunggu -> LayarMenunggu(a.keluarga, a.akun)
                            is Status.Dikeluarkan -> LayarDikeluarkan(a.keluarga, a.layanan.kotak)
                            is Status.Aktif -> LayarKas(s, a)
                        }
                    }
                    // Isi aplikasi sudah dimuat di belakang; animasi hanya tampil saat aplikasi dibuka dari awal.
                    if (pembuka) LayarPembuka { pembuka = false }
                }
            }
        }
    }
}
