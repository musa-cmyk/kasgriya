package com.musacmyk.kasgriya.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.musacmyk.kasgriya.ALAMAT_REPO
import com.musacmyk.kasgriya.ATRIBUSI
import com.musacmyk.kasgriya.Aplikasi
import com.musacmyk.kasgriya.BuildConfig
import com.musacmyk.kasgriya.data.AkunRepo
import com.musacmyk.kasgriya.data.Dompet
import com.musacmyk.kasgriya.data.KasRepo

@Composable
fun PengaturanUi(d: DataKas, kas: KasRepo, akun: AkunRepo, buka: (Layar) -> Unit, kembali: () -> Unit) {
    val ctx = LocalContext.current
    var ganti by remember { mutableStateOf<Dompet?>(null) }
    var keluar by remember { mutableStateOf(false) }
    val t = ingatTindakan()
    Halaman("Pengaturan", kembali) {
        TombolTeks("Keluarga dan undangan", Icons.Outlined.Groups) { buka(Layar.Keluarga) }
        TombolTeks("Sampah (${d.semua.count { it.isi.dihapus }})", Icons.Outlined.Delete) { buka(Layar.Sampah) }
        Text("Dompet", style = MaterialTheme.typography.titleMedium)
        d.dompet.forEach { w -> TombolTeks(w.nama, Icons.Outlined.Edit) { ganti = w } }
        HorizontalDivider()
        Text("Sinkron", style = MaterialTheme.typography.titleMedium)
        TeksRedup("Perubahan terakhir yang diterima: ${d.sinkron?.let(::waktuRingkas) ?: "belum ada"}\n${d.menunggu} belum terkirim, ${d.gagal.size} ditolak")
        if (d.gagal.isNotEmpty()) TombolTeks("Lihat yang tidak terkirim", Icons.Outlined.Close) { buka(Layar.TidakTerkirim) }
        HorizontalDivider()
        Text("Tentang", style = MaterialTheme.typography.titleMedium)
        TeksRedup("Kasgriya ${BuildConfig.VERSION_NAME}\n$ATRIBUSI\nLisensi GPL-3.0-or-later dengan ketentuan atribusi pasal 7(b)")
        TombolTeks("Kode sumber dan lisensi", Icons.AutoMirrored.Outlined.OpenInNew) { runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(ALAMAT_REPO))) } }
        HorizontalDivider()
        TeksGalat(t.galat)
        TombolBiasa("Keluar akun", Icons.AutoMirrored.Outlined.Logout, aktif = !t.berjalan) { keluar = true }
    }
    ganti?.let { w ->
        var nama by remember(w) { mutableStateOf(w.nama) }
        AlertDialog(
            { ganti = null }, { TombolTeks("Simpan", Icons.Outlined.Check, aktif = !t.berjalan) { t.jalankan({ kas.gantiNamaDompet(w.id, nama) }); ganti = null } },
            dismissButton = { TombolTeks("Batal", Icons.Outlined.Close) { ganti = null } }, title = { Text("Nama dompet") },
            text = { OutlinedTextField(nama, { nama = it.take(30) }, Modifier.fillMaxWidth(), singleLine = true) },
        )
    }
    if (keluar) {
        val n = d.kiriman.size
        Tanya(
            "Keluar akun?", if (n > 0) "Ada $n catatan belum terkirim. Kalau keluar sekarang, catatan itu hilang." else "Data keluarga dihapus dari HP ini, tetapi tetap ada di server. Masuk lagi untuk melihatnya.",
            if (n > 0) "Tetap keluar" else "Keluar", Icons.AutoMirrored.Outlined.Logout, { keluar = false },
        ) { t.jalankan({ runCatching { akun.keluar() } }) }
    }
}

/** Akun anak baru dibuka di Tahap 2. */
@Composable
fun LayarAnak(a: Aplikasi) {
    val t = ingatTindakan()
    Halaman("Kasgriya", null) {
        TeksRedup("Halaman untuk anak belum tersedia di versi ini.")
        TombolBiasa("Keluar akun", Icons.AutoMirrored.Outlined.Logout) { t.jalankan({ runCatching { a.akun.keluar() } }) }
    }
}
