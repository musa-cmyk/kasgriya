package com.musacmyk.kasgriya.ui

import com.musacmyk.kasgriya.data.Riwayat
import com.musacmyk.kasgriya.uang.IsiTransaksi
import com.musacmyk.kasgriya.uang.Jenis
import com.musacmyk.kasgriya.uang.Transaksi
import com.musacmyk.kasgriya.uang.rupiah
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val INDONESIA: Locale = Locale.forLanguageTag("id-ID")
private fun pola(p: String) = DateTimeFormatter.ofPattern(p, INDONESIA)

fun namaBulan(b: YearMonth): String = b.format(pola("MMMM yyyy"))
fun namaHari(t: LocalDate, kini: LocalDate): String = when (t) {
    kini -> "Hari ini"
    kini.minusDays(1) -> "Kemarin"
    else -> t.format(pola("EEEE, d MMMM yyyy"))
}
fun waktuRingkas(w: Instant?): String = w?.atZone(ZoneId.systemDefault())?.format(pola("d MMM yyyy, HH.mm")) ?: "menunggu terkirim"
fun namaAnggota(uid: String, nama: Map<String, String>): String = nama[uid] ?: "Mantan anggota"

fun judul(i: IsiTransaksi): String = when (i.jenis) {
    Jenis.MASUK, Jenis.KELUAR -> i.kategori ?: "Lainnya"
    Jenis.PINDAH -> "Pindah dompet"
    Jenis.SALDO_AWAL -> "Saldo awal"
    Jenis.SESUAI_TAMBAH, Jenis.SESUAI_KURANG -> "Penyesuaian"
}

fun jumlahBertanda(i: IsiTransaksi): String = when (i.jenis) {
    Jenis.KELUAR, Jenis.SESUAI_KURANG -> rupiah(-i.nominal)
    Jenis.PINDAH -> rupiah(i.nominal)
    else -> "+" + rupiah(i.nominal)
}

data class Saringan(val bulan: YearMonth? = null, val kategori: String? = null, val dompetId: String? = null, val pencatat: String? = null, val kata: String = "")

fun saring(semua: List<Transaksi>, s: Saringan): List<Transaksi> {
    val kata = s.kata.trim().lowercase(); val angka = kata.replace(".", "")
    return semua.filter { t ->
        val i = t.isi
        !i.dihapus && (s.bulan == null || YearMonth.from(i.tanggal) == s.bulan) && (s.kategori == null || i.kategori == s.kategori) &&
            (s.dompetId == null || i.dompetId == s.dompetId || i.dompetTujuanId == s.dompetId) && (s.pencatat == null || t.dibuatOleh == s.pencatat) &&
            (kata.isEmpty() || kata in i.catatan.lowercase() || kata in judul(i).lowercase() || angka == i.nominal.toString())
    }
}

fun kalimatPerubahan(r: Riwayat, dompet: Map<String, String>): List<String> {
    val a = r.sebelum ?: return emptyList(); val b = r.sesudah
    fun nama(id: String?) = id?.let { dompet[it] ?: it } ?: "–"
    fun beda(label: String, x: String, y: String) = if (x == y) null else "$label: $x → $y"
    return listOfNotNull(
        beda("Jumlah", rupiah(a.nominal), rupiah(b.nominal)),
        beda("Jenis", judulJenis(a.jenis), judulJenis(b.jenis)),
        beda("Kategori", a.kategori ?: "–", b.kategori ?: "–"),
        beda("Dompet", nama(a.dompetId), nama(b.dompetId)),
        beda("Dompet tujuan", nama(a.dompetTujuanId), nama(b.dompetTujuanId)),
        beda("Tanggal", a.tanggal.format(pola("d MMM yyyy")), b.tanggal.format(pola("d MMM yyyy"))),
        beda("Catatan", a.catatan.ifBlank { "kosong" }, b.catatan.ifBlank { "kosong" }),
    )
}

fun judulJenis(j: Jenis): String = when (j) {
    Jenis.MASUK -> "Masuk"; Jenis.KELUAR -> "Keluar"; Jenis.PINDAH -> "Pindah"
    Jenis.SALDO_AWAL -> "Saldo awal"; Jenis.SESUAI_TAMBAH, Jenis.SESUAI_KURANG -> "Penyesuaian"
}
fun judulAksi(aksi: String): String = when (aksi) { "BUAT" -> "Dicatat"; "UBAH" -> "Diubah"; "HAPUS" -> "Dihapus"; "PULIHKAN" -> "Dipulihkan"; else -> aksi }
