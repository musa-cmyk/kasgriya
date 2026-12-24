package com.musacmyk.kasgriya.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.musacmyk.kasgriya.uang.Transaksi
import com.musacmyk.kasgriya.uang.ringkasanBulan
import com.musacmyk.kasgriya.uang.rupiah
import java.time.LocalDate
import java.time.YearMonth

@Composable
fun BerandaUi(d: DataKas, buka: (Layar) -> Unit) = Column {
    val kini = LocalDate.now()
    val bulan = YearMonth.from(kini)
    val ringkas = ringkasanBulan(d.semua, bulan)
    val aktif = d.semua.filterNot { it.isi.dihapus }
    BilahAtas("Kasgriya", null) {
        IconButton({ buka(Layar.Keluarga) }) { Icon(Icons.Outlined.Groups, "Keluarga") }
        IconButton({ buka(Layar.Pengaturan) }) { Icon(Icons.Outlined.Settings, "Pengaturan") }
    }
    LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (d.gagal.isNotEmpty()) item {
            Kartu(Modifier.fillMaxWidth(), { buka(Layar.TidakTerkirim) }) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.ErrorOutline, null, tint = MaterialTheme.colorScheme.error)
                    Text("${d.gagal.size} catatan tidak terkirim. Ketuk untuk melihat.", color = MaterialTheme.colorScheme.error)
                }
            }
        }
        if (d.takTerbaca > 0) item { TeksGalat("${d.takTerbaca} catatan tidak bisa dibaca dan belum dihitung. Perbarui aplikasinya.") }
        item {
            Column {
                TeksRedup("Uang keluarga sekarang")
                Text(rupiah(d.dompet.sumOf { d.saldo[it.id] ?: 0 }), style = MaterialTheme.typography.headlineLarge)
                TeksRedup("${namaBulan(bulan)}: masuk ${rupiah(ringkas.masuk)} · keluar ${rupiah(ringkas.keluar)}", Modifier.padding(top = 4.dp))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                d.dompet.forEach { w ->
                    Kartu(Modifier.weight(1f), { buka(Layar.Betulkan(w.id)) }) {
                        Icon(ikonDompet(w.jenis), null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        TeksRedup(w.nama)
                        Text(rupiah(d.saldo[w.id] ?: 0), style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }
        if (aktif.isEmpty()) item {
            Kartu(Modifier.fillMaxWidth()) {
                Text("Berapa uang yang ada sekarang?", style = MaterialTheme.typography.titleMedium)
                TeksRedup("Isi sekali di awal supaya sisanya cocok. Boleh dilewati dan langsung mencatat.")
                TombolBiasa("Isi saldo awal", Icons.Outlined.AccountBalanceWallet) { buka(Layar.SaldoAwal) }
            }
        } else item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Catatan terakhir", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                TombolTeks("Semua", Icons.AutoMirrored.Outlined.ReceiptLong) { buka(Layar.Riwayat) }
            }
        }
        items(aktif.take(10), { it.id }) { BarisTransaksi(it, d, kini) { buka(Layar.Detail(it.id)) } }
    }
    TombolUtama("Catat", Icons.Outlined.Add, Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) { buka(Layar.Catat()) }
}

@Composable
fun BarisTransaksi(t: Transaksi, d: DataKas, kini: LocalDate?, onKlik: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onKlik).padding(vertical = 10.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
        Icon(ikonIsi(t.isi), null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Column(Modifier.weight(1f)) {
            Text(judul(t.isi), style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            val info = listOfNotNull(kini?.let { namaHari(t.isi.tanggal, it) }, namaAnggota(t.dibuatOleh, d.namaAnggota), t.isi.catatan.ifBlank { null })
            Text(info.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (!t.terkirim) Icon(Icons.Outlined.Schedule, "Belum terkirim", Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(jumlahBertanda(t.isi), style = MaterialTheme.typography.titleSmall)
    }
}
