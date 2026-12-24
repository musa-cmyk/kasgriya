package com.musacmyk.kasgriya.ui

import com.musacmyk.kasgriya.data.Kas
import com.musacmyk.kasgriya.uang.CATATAN_MAKS
import com.musacmyk.kasgriya.uang.IsiTransaksi
import com.musacmyk.kasgriya.uang.Jenis
import com.musacmyk.kasgriya.uang.KATEGORI_KELUAR
import com.musacmyk.kasgriya.uang.KATEGORI_MASUK
import com.musacmyk.kasgriya.uang.Transaksi
import com.musacmyk.kasgriya.uang.periksa
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

interface DompetTerakhir { var id: String? }

data class CatatState(
    val jenis: Jenis,
    val angka: String,
    val kategori: String?,
    val dompet: String,
    val tujuan: String?,
    val tanggal: LocalDate,
    val catatan: String,
    val pesan: String? = null,
)

fun kategoriUntuk(jenis: Jenis): List<String> = when (jenis) {
    Jenis.KELUAR -> KATEGORI_KELUAR
    Jenis.MASUK -> KATEGORI_MASUK
    else -> emptyList()
}

class CatatViewModel(
    private val kas: Kas,
    hariIni: () -> LocalDate,
    private val ingatan: DompetTerakhir,
    private val dompet: List<String>,
    private val mengubah: Transaksi? = null,
    jenisAwal: Jenis = Jenis.KELUAR,
) {
    private var sudah = false
    private val aliran = MutableStateFlow(
        mengubah?.isi?.let { CatatState(it.jenis, it.nominal.toString(), it.kategori, it.dompetId, it.dompetTujuanId, it.tanggal, it.catatan) }
            ?: CatatState(jenisAwal, "", null, ingatan.id?.takeIf { it in dompet } ?: dompet.first(), null, hariIni(), ""),
    )
    val state: StateFlow<CatatState> = aliran.asStateFlow()

    fun ketik(teks: String) = ubah { it.copy(angka = teks.filter { c -> c in '0'..'9' }.trimStart('0').take(12)) }
    fun pilihKategori(k: String) = ubah { it.copy(kategori = k) }
    fun pilihTanggal(t: LocalDate) = ubah { it.copy(tanggal = t) }
    fun catatan(teks: String) = ubah { it.copy(catatan = teks.take(CATATAN_MAKS)) }
    fun pilihDompet(id: String) = ubah { it.copy(dompet = id, tujuan = if (it.jenis == Jenis.PINDAH) lain(id, it.tujuan) else null) }
    fun pilihTujuan(id: String) = ubah { it.copy(tujuan = id, dompet = lain(id, it.dompet)!!) }

    fun pilihJenis(j: Jenis) = ubah {
        it.copy(jenis = j, kategori = it.kategori?.takeIf { k -> k in kategoriUntuk(j) }, tujuan = if (j == Jenis.PINDAH) lain(it.dompet, it.tujuan) else null)
    }

    /** Dompet pasangan untuk pindah: pertahankan pilihan lama selama tidak sama. */
    private fun lain(id: String, sekarang: String?) = if (sekarang != null && sekarang != id) sekarang else dompet.firstOrNull { it != id }

    private fun ubah(f: (CatatState) -> CatatState) = aliran.update { f(it).copy(pesan = null) }

    /** true = tersimpan. Ketukan kedua tidak membuat catatan kedua. */
    fun simpan(): Boolean {
        if (sudah) return true
        val s = state.value
        val isi = IsiTransaksi(s.jenis, s.angka.toLongOrNull() ?: 0, s.dompet, s.tujuan, s.kategori, s.catatan.trim(), s.tanggal)
        periksa(isi)?.let { p -> aliran.update { it.copy(pesan = p) }; return false }
        sudah = true
        if (mengubah != null) kas.ubah(mengubah, isi) else { kas.buat(isi); ingatan.id = isi.dompetId }
        return true
    }
}
