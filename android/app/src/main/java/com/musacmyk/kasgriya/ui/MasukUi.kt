package com.musacmyk.kasgriya.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Login
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.GroupAdd
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.musacmyk.kasgriya.ATRIBUSI
import com.musacmyk.kasgriya.data.AkunRepo
import com.musacmyk.kasgriya.data.KeluargaRepo
import com.musacmyk.kasgriya.data.KotakKeluar
import com.musacmyk.kasgriya.data.Status
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Satu tindakan sekali jalan: mengunci tombol selama berjalan dan menampilkan pesan galatnya. */
class Tindakan(private val lingkup: CoroutineScope) {
    var berjalan by mutableStateOf(false)
        private set
    var galat by mutableStateOf<String?>(null)
    fun <T> jalankan(kerja: suspend () -> Result<T>, berhasil: (T) -> Unit = {}) {
        if (berjalan) return
        berjalan = true; galat = null
        lingkup.launch {
            try { kerja().onSuccess(berhasil).onFailure { galat = it.message } } finally { berjalan = false }
        }
    }
}

@Composable
fun ingatTindakan(): Tindakan { val l = rememberCoroutineScope(); return remember { Tindakan(l) } }

@Composable
fun LayarMemuat() {
    var lama by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { delay(6_000); lama = true }
    Column(Modifier.fillMaxSize(), Arrangement.spacedBy(16.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) {
        CircularProgressIndicator()
        if (lama) TeksRedup("Menunggu internet untuk memeriksa akunmu.")
    }
}

@Composable
fun LayarMasuk(akun: AkunRepo) {
    var daftar by remember { mutableStateOf(false) }
    var nama by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var sandi by remember { mutableStateOf("") }
    var tampak by remember { mutableStateOf(false) }
    var info by remember { mutableStateOf<String?>(null) }
    val t = ingatTindakan()
    Halaman("Kasgriya", null) {
        Text(if (daftar) "Buat akun" else "Masuk", style = MaterialTheme.typography.headlineLarge)
        TeksRedup("Catat uang keluarga bersama, dari HP masing-masing.")
        if (daftar) OutlinedTextField(nama, { nama = it.take(60) }, Modifier.fillMaxWidth(), label = { Text("Nama") }, singleLine = true, keyboardOptions = KeyboardOptions(KeyboardCapitalization.Words))
        OutlinedTextField(email, { email = it }, Modifier.fillMaxWidth(), label = { Text("Email") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email))
        OutlinedTextField(
            sandi, { sandi = it }, Modifier.fillMaxWidth(), label = { Text("Kata sandi") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            visualTransformation = if (tampak) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = { IconButton({ tampak = !tampak }) { Icon(if (tampak) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility, if (tampak) "Sembunyikan sandi" else "Lihat sandi") } },
            supportingText = if (daftar) ({ Text("Minimal 8 huruf") }) else null,
        )
        TeksGalat(t.galat)
        info?.let { TeksRedup(it) }
        TombolUtama(if (daftar) "Daftar" else "Masuk", if (daftar) Icons.Outlined.PersonAdd else Icons.AutoMirrored.Outlined.Login, aktif = !t.berjalan) {
            info = null; t.jalankan({ if (daftar) akun.daftar(nama, email, sandi) else akun.masuk(email, sandi) })
        }
        TombolTeks(if (daftar) "Sudah punya akun" else "Belum punya akun", if (daftar) Icons.AutoMirrored.Outlined.Login else Icons.Outlined.PersonAdd) { daftar = !daftar; t.galat = null; info = null }
        if (!daftar) TombolTeks("Lupa kata sandi", Icons.Outlined.Key, aktif = !t.berjalan) { t.jalankan({ akun.lupaSandi(email) }) { info = "Kalau email itu terdaftar, tautan ganti sandi sudah dikirim. Cek juga folder Spam." } }
        TeksRedup(ATRIBUSI)
    }
}

@Composable
fun LayarBelumGabung(s: Status.BelumGabung, keluarga: KeluargaRepo, akun: AkunRepo) {
    var kode by remember { mutableStateOf("") }
    var nama by remember { mutableStateOf("") }
    var disalin by remember { mutableStateOf(false) }
    val papan = LocalClipboardManager.current
    val gabung = ingatTindakan(); val buat = ingatTindakan(); val keluar = ingatTindakan()
    Halaman("Kasgriya", null) {
        Text("Gabung keluarga", style = MaterialTheme.typography.headlineLarge)
        TeksRedup("Minta kode undangan kepada kepala keluarga.")
        OutlinedTextField(kode, { kode = it.take(12) }, Modifier.fillMaxWidth(), label = { Text("Kode undangan") }, singleLine = true, keyboardOptions = KeyboardOptions(KeyboardCapitalization.Characters))
        TeksGalat(gabung.galat)
        TombolUtama("Gabung", Icons.Outlined.GroupAdd, aktif = !gabung.berjalan && kode.isNotBlank()) { gabung.jalankan({ keluarga.gabung(kode) }) }
        Kartu(Modifier.fillMaxWidth()) {
            Text("Buat keluarga baru", style = MaterialTheme.typography.titleMedium)
            if (s.punyaIzin) {
                OutlinedTextField(nama, { nama = it.take(60) }, Modifier.fillMaxWidth(), label = { Text("Nama keluarga") }, singleLine = true, keyboardOptions = KeyboardOptions(KeyboardCapitalization.Words))
                TeksGalat(buat.galat)
                TombolBiasa("Buat keluarga", Icons.Outlined.Home, aktif = !buat.berjalan) { buat.jalankan({ keluarga.buat(nama) }) }
            } else {
                TeksRedup("Akunmu belum didaftarkan untuk membuat keluarga. Pemilik aplikasi perlu mendaftarkan kode akun ini di Firebase:")
                Text(s.uid, style = MaterialTheme.typography.bodyLarge)
                TombolBiasa(if (disalin) "Tersalin" else "Salin kode akun", Icons.Outlined.ContentCopy) { papan.setText(AnnotatedString(s.uid)); disalin = true }
            }
        }
        TombolTeks("Keluar akun", Icons.AutoMirrored.Outlined.Logout, aktif = !keluar.berjalan) { keluar.jalankan({ runCatching { akun.keluar() } }) }
    }
}

@Composable
fun LayarMenunggu(keluarga: KeluargaRepo, akun: AkunRepo) {
    val batal = ingatTindakan(); val keluar = ingatTindakan()
    Halaman("Kasgriya", null) {
        Text("Menunggu persetujuan", style = MaterialTheme.typography.headlineLarge)
        TeksRedup("Kepala keluarga perlu menyetujuimu di menu Keluarga. Layar ini terbuka sendiri setelah disetujui.")
        TeksGalat(batal.galat)
        TombolBiasa("Batalkan permohonan", Icons.Outlined.Close, aktif = !batal.berjalan) { batal.jalankan({ keluarga.batalkanPermohonan() }) }
        TombolTeks("Keluar akun", Icons.AutoMirrored.Outlined.Logout, aktif = !keluar.berjalan) { keluar.jalankan({ runCatching { akun.keluar() } }) }
    }
}

@Composable
fun LayarDikeluarkan(keluarga: KeluargaRepo, kotak: KotakKeluar) {
    val sisa by kotak.isi.collectAsStateWithLifecycle()
    val t = ingatTindakan()
    Halaman("Kasgriya", null) {
        Text("Kamu tidak lagi terhubung", style = MaterialTheme.typography.headlineLarge)
        TeksRedup("Kepala keluarga sudah mengeluarkan akun ini. Data keluarga di HP ini akan dihapus.")
        if (sisa.isNotEmpty()) {
            Text("Catatan ini belum sampai. Salin dulu kalau perlu:", style = MaterialTheme.typography.titleMedium)
            SalinanKiriman(sisa)
        }
        TeksGalat(t.galat)
        TombolUtama("Hapus data dan lanjutkan", Icons.Outlined.Close, aktif = !t.berjalan) { t.jalankan({ keluarga.lepaskan() }) }
    }
}
