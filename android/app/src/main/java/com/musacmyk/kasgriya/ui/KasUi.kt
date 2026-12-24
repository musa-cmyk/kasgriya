package com.musacmyk.kasgriya.ui

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.musacmyk.kasgriya.Aplikasi
import com.musacmyk.kasgriya.data.Anggota
import com.musacmyk.kasgriya.data.Dompet
import com.musacmyk.kasgriya.data.KasRepo
import com.musacmyk.kasgriya.data.Kiriman
import com.musacmyk.kasgriya.data.Peran
import com.musacmyk.kasgriya.data.Status
import com.musacmyk.kasgriya.uang.Transaksi
import com.musacmyk.kasgriya.uang.saldoPerDompet
import java.time.Instant
import java.time.LocalDate

sealed interface Layar {
    data object Beranda : Layar
    data class Catat(val id: String? = null) : Layar
    data object Riwayat : Layar
    data class Detail(val id: String) : Layar
    data object Sampah : Layar
    data object SaldoAwal : Layar
    data class Betulkan(val dompetId: String) : Layar
    data object TidakTerkirim : Layar
    data object Keluarga : Layar
    data object Pengaturan : Layar
}

/** Semua yang dibutuhkan layar kas, dibaca sekali di satu tempat. */
data class DataKas(
    val semua: List<Transaksi>,
    val dompet: List<Dompet>,
    val anggota: List<Anggota>,
    val kiriman: List<Kiriman>,
    val sinkron: Instant?,
    val peran: Peran,
    val takTerbaca: Int,
) {
    val saldo = saldoPerDompet(semua)
    val namaDompet = dompet.associate { it.id to it.nama }
    val namaAnggota = anggota.associate { it.uid to it.nama }
    val gagal = kiriman.filter { it.ditolak }
    val menunggu = kiriman.size - gagal.size
}

@Composable
fun LayarKas(s: Status.Aktif, a: Aplikasi) {
    if (s.peran == Peran.ANAK) return LayarAnak(a)
    val kas = remember(s.kid, s.uid) { KasRepo(a.layanan, s.kid, s.uid) }
    DisposableEffect(kas) { onDispose { kas.tutup() } }
    val semua by remember(kas) { kas.transaksi() }.collectAsStateWithLifecycle(null)
    val dompet by remember(kas) { kas.dompet() }.collectAsStateWithLifecycle(emptyList())
    val anggota by remember(kas) { a.keluarga.anggota() }.collectAsStateWithLifecycle(emptyList())
    val kotak by kas.kotak.collectAsStateWithLifecycle()
    val kiriman = kotak.filter { it.keluargaId == s.kid }
    val lengkap by kas.lengkap.collectAsStateWithLifecycle()
    val takTerbaca by kas.takTerbaca.collectAsStateWithLifecycle()
    val sinkron by kas.penanda.collectAsStateWithLifecycle()
    val daftar = semua
    if (daftar == null || dompet.isEmpty() || !lengkap) return LayarMemuat()
    IsiKas(DataKas(daftar, dompet, anggota, kiriman, sinkron, s.peran, takTerbaca), kas, a)
}

@Composable
private fun IsiKas(d: DataKas, kas: KasRepo, a: Aplikasi) {
    val tumpukan = remember { mutableStateListOf<Layar>(Layar.Beranda) }
    val buka: (Layar) -> Unit = { if (tumpukan.last() != it) tumpukan.add(it) }
    val kembali: () -> Unit = { if (tumpukan.size > 1) tumpukan.removeAt(tumpukan.lastIndex) }
    BackHandler(tumpukan.size > 1, kembali)
    val ingatan = remember {
        object : DompetTerakhir {
            override var id: String?
                get() = a.layanan.simpanan.getString("dompetTerakhir", null)
                set(v) = a.layanan.simpanan.edit().putString("dompetTerakhir", v).apply()
        }
    }
    val penahan = rememberSaveableStateHolder()
    val layar = tumpukan.last()
    penahan.SaveableStateProvider(layar.toString()) {
        when (layar) {
            Layar.Beranda -> BerandaUi(d, buka)
            is Layar.Catat -> {
                val vm = remember(layar) { CatatViewModel(kas, LocalDate::now, ingatan, d.dompet.map { it.id }, layar.id?.let { id -> d.semua.find { it.id == id } }) }
                CatatUi(vm, d.dompet, layar.id != null, kembali)
            }
            Layar.Riwayat -> RiwayatUi(d, buka, kembali)
            is Layar.Detail -> DetailUi(layar.id, d, kas, buka, kembali)
            Layar.Sampah -> SampahUi(d, kas, buka, kembali)
            Layar.SaldoAwal -> SaldoAwalUi(d, kas, kembali)
            is Layar.Betulkan -> BetulkanUi(layar.dompetId, d, kas, kembali)
            Layar.TidakTerkirim -> TidakTerkirimUi(d, kas, kembali)
            Layar.Keluarga -> KeluargaUi(d, a.keluarga, a.layanan.auth.uid.orEmpty(), kembali)
            Layar.Pengaturan -> PengaturanUi(d, kas, a.akun, buka, kembali)
        }
    }
}
