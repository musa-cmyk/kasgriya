package com.musacmyk.kasgriya.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DirectionsBus
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocalHospital
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.ShoppingBasket
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.VolunteerActivism
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.musacmyk.kasgriya.uang.IsiTransaksi
import com.musacmyk.kasgriya.uang.Jenis
import com.musacmyk.kasgriya.uang.titik

@Composable
fun BilahAtas(judul: String, onKembali: (() -> Unit)?, aksi: @Composable RowScope.() -> Unit = {}) {
    Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        if (onKembali != null) IconButton(onKembali) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Kembali") }
        Text(judul, Modifier.weight(1f).padding(horizontal = 12.dp), style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
        aksi()
    }
}

/** Halaman biasa: bilah atas lalu isi yang bisa digulir. */
@Composable
fun Halaman(judul: String, onKembali: (() -> Unit)?, isi: @Composable ColumnScope.() -> Unit) = Column {
    BilahAtas(judul, onKembali)
    Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 32.dp), Arrangement.spacedBy(16.dp), content = isi)
}

@Composable
fun TeksRedup(teks: String, modifier: Modifier = Modifier) = Text(teks, modifier, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

@Composable
fun TeksGalat(teks: String?) { if (teks != null) Text(teks, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error) }

@Composable
fun Kartu(modifier: Modifier = Modifier, onKlik: (() -> Unit)? = null, isi: @Composable ColumnScope.() -> Unit) = Surface(
    if (onKlik != null) modifier.clickable(onClick = onKlik) else modifier, MaterialTheme.shapes.large, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
) { Column(Modifier.padding(16.dp), Arrangement.spacedBy(8.dp), content = isi) }

@Composable
fun TombolUtama(teks: String, ikon: ImageVector, modifier: Modifier = Modifier, aktif: Boolean = true, onKlik: () -> Unit) =
    Button(onKlik, modifier.fillMaxWidth().heightIn(min = 52.dp), aktif) { IsiTombol(teks, ikon) }

@Composable
fun TombolBiasa(teks: String, ikon: ImageVector, modifier: Modifier = Modifier, aktif: Boolean = true, onKlik: () -> Unit) = OutlinedButton(onKlik, modifier.heightIn(min = 48.dp), aktif) { IsiTombol(teks, ikon) }

@Composable
fun TombolTeks(teks: String, ikon: ImageVector, modifier: Modifier = Modifier, aktif: Boolean = true, onKlik: () -> Unit) = TextButton(onKlik, modifier.heightIn(min = 48.dp), aktif) { IsiTombol(teks, ikon) }

@Composable
private fun IsiTombol(teks: String, ikon: ImageVector) { Icon(ikon, null, Modifier.padding(end = 8.dp).size(18.dp)); Text(teks) }

@Composable
fun ChipIkon(teks: String, ikon: ImageVector, dipilih: Boolean, onKlik: () -> Unit) =
    FilterChip(dipilih, onKlik, { Text(teks) }, leadingIcon = { Icon(ikon, null, Modifier.size(18.dp)) })

@Composable
fun Tanya(judul: String, isi: String, ya: String, ikon: ImageVector, onTutup: () -> Unit, onYa: () -> Unit) = AlertDialog(
    onTutup, { TombolTeks(ya, ikon) { onTutup(); onYa() } }, dismissButton = { TombolTeks("Batal", Icons.Outlined.Close, onKlik = onTutup) }, title = { Text(judul) }, text = { Text(isi) },
)

/** Letak kursor setelah titik ribuan disisipkan: angka di kiri ditambah titik yang sudah dilewati. */
fun letakKursor(panjang: Int, offset: Int): Int = offset + (1..offset).count { it < panjang && (panjang - it) % 3 == 0 && it < offset }

/** Kolom uang: menyimpan angka polos, menampilkan titik ribuan. */
@Composable
fun KolomUang(angka: String, onUbah: (String) -> Unit, modifier: Modifier = Modifier, label: String = "Jumlah") = OutlinedTextField(
    angka, onUbah, modifier.fillMaxWidth(), label = { Text(label) }, prefix = { Text("Rp") }, singleLine = true,
    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), visualTransformation = TitikRibuan, textStyle = MaterialTheme.typography.headlineMedium,
)

object TitikRibuan : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val asal = text.text; val hasil = titik(asal)
        val peta = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int = letakKursor(asal.length, offset)
            override fun transformedToOriginal(offset: Int): Int = hasil.take(offset).count { it != '.' }
        }
        return TransformedText(AnnotatedString(hasil), peta)
    }
}

fun ikonDompet(jenis: String): ImageVector = if (jenis == "BANK") Icons.Outlined.AccountBalance else Icons.Outlined.AccountBalanceWallet

fun ikonKategori(k: String?): ImageVector = when (k) {
    "Belanja dapur" -> Icons.Outlined.ShoppingBasket
    "Makan di luar" -> Icons.Outlined.Restaurant
    "Transportasi" -> Icons.Outlined.DirectionsBus
    "Listrik & air" -> Icons.Outlined.Bolt
    "Pulsa & internet" -> Icons.Outlined.PhoneAndroid
    "Kesehatan" -> Icons.Outlined.LocalHospital
    "Pendidikan" -> Icons.Outlined.School
    "Rumah" -> Icons.Outlined.Home
    "Pakaian" -> Icons.Outlined.Checkroom
    "Zakat & sedekah" -> Icons.Outlined.VolunteerActivism
    "Sosial & hajatan" -> Icons.Outlined.Groups
    "Gaji" -> Icons.Outlined.Payments
    "Usaha" -> Icons.Outlined.Storefront
    "Hadiah" -> Icons.Outlined.CardGiftcard
    else -> Icons.Outlined.MoreHoriz
}

fun ikonIsi(i: IsiTransaksi): ImageVector = when (i.jenis) {
    Jenis.PINDAH -> Icons.Outlined.SwapHoriz
    Jenis.SALDO_AWAL -> Icons.Outlined.AccountBalanceWallet
    Jenis.SESUAI_TAMBAH, Jenis.SESUAI_KURANG -> Icons.Outlined.Tune
    else -> ikonKategori(i.kategori)
}
