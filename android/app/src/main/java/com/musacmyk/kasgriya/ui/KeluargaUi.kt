package com.musacmyk.kasgriya.ui

import android.content.Intent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.PersonRemove
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.musacmyk.kasgriya.data.Anggota
import com.musacmyk.kasgriya.data.KeluargaRepo
import com.musacmyk.kasgriya.data.Peran
import kotlinx.coroutines.flow.flowOf

@Composable
fun KeluargaUi(d: DataKas, keluarga: KeluargaRepo, uid: String, kembali: () -> Unit) {
    val ctx = LocalContext.current
    val kepala = d.peran == Peran.KEPALA
    val permohonan by remember(kepala) { if (kepala) keluarga.permohonan() else flowOf(emptyList()) }.collectAsStateWithLifecycle(emptyList())
    var kode by remember { mutableStateOf<String?>(null) }
    var keluarkan by remember { mutableStateOf<Anggota?>(null) }
    val t = ingatTindakan()
    Halaman("Keluarga", kembali) {
        if (kepala) permohonan.forEach { p ->
            Kartu(Modifier.fillMaxWidth()) {
                Text("${p.nama} ingin bergabung", style = MaterialTheme.typography.titleMedium)
                TeksRedup("${p.email}\nTanyakan langsung apakah dia yang baru mendaftar. Setelah disetujui, semua kas keluarga terlihat olehnya.")
                Row {
                    TombolTeks("Setujui sebagai istri", Icons.Outlined.Check, aktif = !t.berjalan) { t.jalankan({ keluarga.setujui(p) }) { kode = null } }
                    TombolTeks("Tolak", Icons.Outlined.Close, aktif = !t.berjalan) { t.jalankan({ keluarga.tolak(p) }) }
                }
            }
        }
        d.anggota.forEach { a ->
            Row(Modifier.fillMaxWidth()) {
                Column(Modifier.weight(1f)) {
                    Text(a.nama + if (a.uid == uid) " (kamu)" else "", style = MaterialTheme.typography.bodyLarge)
                    TeksRedup(a.peran.sebutan)
                }
                if (kepala && a.uid != uid) TombolTeks("Keluarkan", Icons.Outlined.PersonRemove, aktif = !t.berjalan) { keluarkan = a }
            }
        }
        TeksGalat(t.galat)
        if (kepala) Kartu(Modifier.fillMaxWidth()) {
            Text("Undang istri", style = MaterialTheme.typography.titleMedium)
            val k = kode
            if (k == null) {
                TeksRedup("Kode berlaku 24 jam. Dia tetap perlu kamu setujui di layar ini.")
                TombolBiasa("Buat kode undangan", Icons.Outlined.PersonAdd, aktif = !t.berjalan) { t.jalankan({ keluarga.buatKode() }) { kode = it } }
            } else {
                Text("${k.take(4)}-${k.drop(4)}", style = MaterialTheme.typography.headlineLarge)
                TombolBiasa("Bagikan", Icons.Outlined.Share) {
                    val pesan = "Kode gabung Kasgriya: ${k.take(4)}-${k.drop(4)} (berlaku 24 jam). Daftar di aplikasi, lalu masukkan kode ini."
                    ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, pesan), "Bagikan kode"))
                }
            }
        }
    }
    keluarkan?.let { a ->
        Tanya("Keluarkan ${a.nama}?", "Dia langsung tidak bisa melihat kas keluarga. Catatan yang sudah dia buat tetap ada.", "Keluarkan", Icons.Outlined.PersonRemove, { keluarkan = null }) { t.jalankan({ keluarga.keluarkan(a.uid) }) }
    }
}
