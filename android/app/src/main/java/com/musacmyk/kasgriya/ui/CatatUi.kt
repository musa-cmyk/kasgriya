package com.musacmyk.kasgriya.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.CallMade
import androidx.compose.material.icons.automirrored.outlined.CallReceived
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.musacmyk.kasgriya.data.Dompet
import com.musacmyk.kasgriya.uang.Jenis
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CatatUi(vm: CatatViewModel, dompet: List<Dompet>, mengubah: Boolean, kembali: () -> Unit) = Column {
    val s by vm.state.collectAsStateWithLifecycle()
    val fokus = remember { FocusRequester() }
    var pilihTanggal by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { if (!mengubah) fokus.requestFocus() }
    BilahAtas(if (mengubah) "Ubah catatan" else "Catat", kembali)
    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp), Arrangement.spacedBy(12.dp)) {
        if (s.jenis in listOf(Jenis.KELUAR, Jenis.MASUK, Jenis.PINDAH)) Pilihan {
            ChipIkon("Keluar", Icons.AutoMirrored.Outlined.CallMade, s.jenis == Jenis.KELUAR) { vm.pilihJenis(Jenis.KELUAR) }
            ChipIkon("Masuk", Icons.AutoMirrored.Outlined.CallReceived, s.jenis == Jenis.MASUK) { vm.pilihJenis(Jenis.MASUK) }
            if (dompet.size > 1) ChipIkon("Pindah", Icons.Outlined.SwapHoriz, s.jenis == Jenis.PINDAH) { vm.pilihJenis(Jenis.PINDAH) }
        }
        KolomUang(s.angka, vm::ketik, Modifier.focusRequester(fokus))
        val kategori = kategoriUntuk(s.jenis)
        if (kategori.isNotEmpty()) {
            Text("Untuk apa?".takeIf { s.jenis == Jenis.KELUAR } ?: "Dari mana?", style = MaterialTheme.typography.titleSmall)
            Pilihan { kategori.forEach { k -> ChipIkon(k, ikonKategori(k), s.kategori == k) { vm.pilihKategori(k) } } }
        }
        Text(if (s.jenis == Jenis.PINDAH) "Dari dompet" else "Dompet", style = MaterialTheme.typography.titleSmall)
        Pilihan { dompet.forEach { w -> ChipIkon(w.nama, ikonDompet(w.jenis), s.dompet == w.id) { vm.pilihDompet(w.id) } } }
        if (s.jenis == Jenis.PINDAH) {
            Text("Ke dompet", style = MaterialTheme.typography.titleSmall)
            Pilihan { dompet.forEach { w -> ChipIkon("${w.nama} ", ikonDompet(w.jenis), s.tujuan == w.id) { vm.pilihTujuan(w.id) } } }
        }
        TombolBiasa(namaHari(s.tanggal, LocalDate.now()), Icons.Outlined.CalendarMonth) { pilihTanggal = true }
        OutlinedTextField(s.catatan, vm::catatan, Modifier.fillMaxWidth(), label = { Text("Catatan (boleh kosong)") }, maxLines = 3)
    }
    Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp), Arrangement.spacedBy(8.dp)) {
        TeksGalat(s.pesan)
        TombolUtama("Simpan", Icons.Outlined.Check) { if (vm.simpan()) kembali() }
    }
    if (pilihTanggal) PilihTanggal(s.tanggal, { pilihTanggal = false }, vm::pilihTanggal)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Pilihan(isi: @Composable () -> Unit) = FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { isi() }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PilihTanggal(awal: LocalDate, tutup: () -> Unit, pilih: (LocalDate) -> Unit) {
    val s = rememberDatePickerState(awal.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli())
    DatePickerDialog(tutup, {
        TombolTeks("Pilih", Icons.Outlined.Check) { s.selectedDateMillis?.let { pilih(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()) }; tutup() }
    }, dismissButton = { TombolTeks("Batal", Icons.Outlined.Close, onKlik = tutup) }) { DatePicker(s) }
}
