package com.musacmyk.kasgriya.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.musacmyk.kasgriya.data.KasRepo
import com.musacmyk.kasgriya.uang.IsiTransaksi
import com.musacmyk.kasgriya.uang.Jenis
import com.musacmyk.kasgriya.uang.penyesuaian
import com.musacmyk.kasgriya.uang.rupiah
import java.time.LocalDate

private fun angkaSaja(t: String) = t.filter { it in '0'..'9' }.take(12)

@Composable
fun SaldoAwalUi(d: DataKas, kas: KasRepo, kembali: () -> Unit) {
    val angka = remember { mutableStateMapOf<String, String>() }
    var sudah by remember { mutableStateOf(false) }
    Halaman("Saldo awal", kembali) {
        TeksRedup("Tulis uang yang benar-benar ada hari ini. Kosongkan kalau tidak ada.")
        d.dompet.forEach { w -> KolomUang(angka[w.id].orEmpty(), { angka[w.id] = angkaSaja(it) }, label = w.nama) }
        TombolUtama("Simpan", Icons.Outlined.Check, aktif = !sudah && angka.values.any { (it.toLongOrNull() ?: 0) > 0 }) {
            sudah = true
            d.dompet.forEach { w -> angka[w.id]?.toLongOrNull()?.takeIf { it > 0 }?.let { kas.buat(IsiTransaksi(Jenis.SALDO_AWAL, it, w.id, tanggal = LocalDate.now())) } }
            kembali()
        }
    }
}

@Composable
fun BetulkanUi(dompetId: String, d: DataKas, kas: KasRepo, kembali: () -> Unit) {
    var angka by remember { mutableStateOf("") }
    var sudah by remember { mutableStateOf(false) }
    val tercatat = d.saldo[dompetId] ?: 0
    val usul = angka.toLongOrNull()?.let { penyesuaian(tercatat, it, dompetId, LocalDate.now()) }
    Halaman(d.namaDompet[dompetId] ?: "Dompet", kembali) {
        TeksRedup("Tercatat")
        Text(rupiah(tercatat), style = MaterialTheme.typography.headlineLarge)
        Text("Uang sebenarnya berapa?", style = MaterialTheme.typography.titleMedium)
        KolomUang(angka, { angka = angkaSaja(it) }, label = "Uang sebenarnya")
        if (angka.isNotEmpty()) TeksRedup(when (usul?.jenis) {
            Jenis.SESUAI_TAMBAH -> "Lebih ${rupiah(usul.nominal)} dari catatan. Selisihnya dicatat sebagai Penyesuaian."
            Jenis.SESUAI_KURANG -> "Kurang ${rupiah(usul.nominal)} dari catatan. Selisihnya dicatat sebagai Penyesuaian."
            else -> "Sudah cocok. Tidak ada yang perlu dibetulkan."
        })
        TombolUtama("Betulkan saldo", Icons.Outlined.Check, aktif = usul != null && !sudah) { usul?.let { sudah = true; kas.buat(it); kembali() } }
    }
}
