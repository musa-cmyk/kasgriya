package com.musacmyk.kasgriya.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Label
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.RestoreFromTrash
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.musacmyk.kasgriya.data.KasRepo
import com.musacmyk.kasgriya.data.Kiriman
import com.musacmyk.kasgriya.uang.rupiah
import java.time.LocalDate
import java.time.YearMonth

@Composable
fun RiwayatUi(d: DataKas, buka: (Layar) -> Unit, kembali: () -> Unit) = Column {
    var s by remember { mutableStateOf(Saringan()) }
    val kini = LocalDate.now()
    val aktif = d.semua.filterNot { it.isi.dihapus }
    val hasil = remember(d.semua, s) { saring(d.semua, s) }
    BilahAtas("Riwayat", kembali)
    OutlinedTextField(s.kata, { s = s.copy(kata = it) }, Modifier.fillMaxWidth().padding(horizontal = 20.dp), placeholder = { Text("Cari catatan, kategori, atau jumlah") }, leadingIcon = { Icon(Icons.Outlined.Search, null) }, singleLine = true)
    Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp), Arrangement.spacedBy(8.dp)) {
        PilihSaring("Bulan", Icons.Outlined.CalendarMonth, s.bulan, aktif.map { YearMonth.from(it.isi.tanggal) }.distinct(), ::namaBulan) { s = s.copy(bulan = it) }
        PilihSaring("Kategori", Icons.AutoMirrored.Outlined.Label, s.kategori, aktif.mapNotNull { it.isi.kategori }.distinct().sorted(), { it }) { s = s.copy(kategori = it) }
        PilihSaring("Dompet", Icons.Outlined.AccountBalanceWallet, s.dompetId, d.dompet.map { it.id }, { d.namaDompet[it] ?: it }) { s = s.copy(dompetId = it) }
        PilihSaring("Pencatat", Icons.Outlined.Person, s.pencatat, aktif.map { it.dibuatOleh }.distinct(), { namaAnggota(it, d.namaAnggota) }) { s = s.copy(pencatat = it) }
    }
    LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp)) {
        if (hasil.isEmpty()) item { TeksRedup("Tidak ada yang cocok.", Modifier.padding(top = 24.dp)) }
        hasil.groupBy { it.isi.tanggal }.forEach { (hari, isi) ->
            item(hari.toString()) { Text(namaHari(hari, kini), Modifier.padding(top = 16.dp), style = MaterialTheme.typography.titleSmall) }
            items(isi, { it.id }) { BarisTransaksi(it, d, null) { buka(Layar.Detail(it.id)) } }
        }
    }
}

@Composable
private fun <T> PilihSaring(label: String, ikon: ImageVector, dipilih: T?, pilihan: List<T>, nama: (T) -> String, onPilih: (T?) -> Unit) {
    var buka by remember { mutableStateOf(false) }
    Column {
        ChipIkon(dipilih?.let(nama) ?: label, ikon, dipilih != null) { buka = true }
        DropdownMenu(buka, { buka = false }) {
            if (dipilih != null) DropdownMenuItem({ Text("Hapus saringan") }, { onPilih(null); buka = false }, leadingIcon = { Icon(Icons.Outlined.Close, null) })
            pilihan.forEach { p -> DropdownMenuItem({ Text(nama(p)) }, { onPilih(p); buka = false }, leadingIcon = { Icon(ikon, null) }) }
        }
    }
}

@Composable
fun DetailUi(id: String, d: DataKas, kas: KasRepo, buka: (Layar) -> Unit, kembali: () -> Unit) {
    val t = d.semua.find { it.id == id } ?: return Halaman("Catatan", kembali) { TeksRedup("Catatan ini tidak ada lagi di HP ini.") }
    val riwayat by remember(id) { kas.riwayat(id) }.collectAsStateWithLifecycle(emptyList())
    val i = t.isi
    Halaman(judul(i), kembali) {
        Text(jumlahBertanda(i), style = MaterialTheme.typography.headlineLarge)
        val dompet = listOfNotNull(d.namaDompet[i.dompetId], i.dompetTujuanId?.let { d.namaDompet[it] }).joinToString(" → ")
        TeksRedup("${namaHari(i.tanggal, LocalDate.now())} · $dompet · ${namaAnggota(t.dibuatOleh, d.namaAnggota)}")
        if (i.catatan.isNotBlank()) Text(i.catatan, style = MaterialTheme.typography.bodyLarge)
        if (!t.terkirim) TeksRedup("Belum terkirim. Akan dikirim otomatis saat ada internet.")
        if (i.dihapus) {
            TeksRedup("Catatan ini ada di Sampah dan tidak dihitung.")
            TombolBiasa("Pulihkan", Icons.Outlined.RestoreFromTrash) { kas.pulihkan(t) }
        } else Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TombolBiasa("Ubah", Icons.Outlined.Edit) { buka(Layar.Catat(id)) }
            TombolBiasa("Hapus", Icons.Outlined.Delete) { kas.keSampah(t) }
        }
        HorizontalDivider()
        Text("Jejak perubahan", style = MaterialTheme.typography.titleMedium)
        if (riwayat.isEmpty()) TeksRedup("Jejak lengkap tampil saat ada internet.")
        riwayat.forEach { r ->
            Column {
                Text("${judulAksi(r.aksi)} oleh ${namaAnggota(r.oleh, d.namaAnggota)}", style = MaterialTheme.typography.bodyLarge)
                TeksRedup(waktuRingkas(r.waktu))
                kalimatPerubahan(r, d.namaDompet).forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
            }
        }
    }
}

@Composable
fun SampahUi(d: DataKas, kas: KasRepo, buka: (Layar) -> Unit, kembali: () -> Unit) {
    val isi = d.semua.filter { it.isi.dihapus }
    Halaman("Sampah", kembali) {
        TeksRedup(if (isi.isEmpty()) "Sampah kosong." else "Tidak dihitung di saldo. Bisa dipulihkan kapan saja.")
        isi.forEach { t ->
            Column {
                BarisTransaksi(t, d, LocalDate.now()) { buka(Layar.Detail(t.id)) }
                TombolTeks("Pulihkan", Icons.Outlined.RestoreFromTrash) { kas.pulihkan(t) }
            }
        }
    }
}

@Composable
fun SalinanKiriman(isi: List<Kiriman>) = SelectionContainer {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        isi.forEach { k -> Text("${k.isi.tanggal} · ${judul(k.isi)} · ${rupiah(k.isi.nominal)}" + if (k.isi.catatan.isBlank()) "" else " · ${k.isi.catatan}") }
    }
}

@Composable
fun TidakTerkirimUi(d: DataKas, kas: KasRepo, kembali: () -> Unit) {
    var buang by remember { mutableStateOf<Kiriman?>(null) }
    Halaman("Tidak terkirim", kembali) {
        TeksRedup(if (d.gagal.isEmpty()) "Semua catatan sudah aman." else "Server menolak catatan ini, jadi belum dihitung. Coba kirim lagi, atau buang kalau memang tidak perlu.")
        d.gagal.forEach { k ->
            Kartu(Modifier.fillMaxWidth()) {
                Text("${judul(k.isi)} · ${rupiah(k.isi.nominal)}", style = MaterialTheme.typography.titleMedium)
                TeksRedup(listOf(judulAksi(k.aksi), namaHari(k.isi.tanggal, LocalDate.now()), k.isi.catatan).filter { it.isNotBlank() }.joinToString(" · "))
                Row {
                    TombolTeks("Coba lagi", Icons.Outlined.Refresh) { kas.cobaLagi(k, d.semua) }
                    TombolTeks("Buang", Icons.Outlined.Delete) { buang = k }
                }
            }
        }
    }
    buang?.let { k -> Tanya("Buang catatan ini?", "Isinya hilang dari HP ini dan tidak bisa dikembalikan.", "Buang", Icons.Outlined.Delete, { buang = null }) { kas.buang(k) } }
}
