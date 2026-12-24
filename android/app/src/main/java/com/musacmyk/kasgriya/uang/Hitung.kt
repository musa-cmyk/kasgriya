package com.musacmyk.kasgriya.uang

import java.time.LocalDate
import java.time.YearMonth

const val NOMINAL_MAKS = 999_999_999_999L
const val CATATAN_MAKS = 200

/** Saldo tidak pernah disimpan; selalu dihitung dari transaksi yang tidak ada di Sampah. */
fun saldoPerDompet(semua: List<Transaksi>): Map<String, Long> {
    val saldo = mutableMapOf<String, Long>()
    fun geser(dompet: String, jumlah: Long) { saldo[dompet] = (saldo[dompet] ?: 0) + jumlah }
    semua.map { it.isi }.filterNot { it.dihapus }.forEach {
        when (it.jenis) {
            Jenis.MASUK, Jenis.SALDO_AWAL, Jenis.SESUAI_TAMBAH -> geser(it.dompetId, it.nominal)
            Jenis.KELUAR, Jenis.SESUAI_KURANG -> geser(it.dompetId, -it.nominal)
            Jenis.PINDAH -> { geser(it.dompetId, -it.nominal); it.dompetTujuanId?.let { tujuan -> geser(tujuan, it.nominal) } }
        }
    }
    return saldo
}

/** Hanya pemasukan dan pengeluaran sungguhan; pindah dompet, saldo awal, dan penyesuaian tidak dihitung. */
fun ringkasanBulan(semua: List<Transaksi>, bulan: YearMonth): Ringkasan {
    val isi = semua.map { it.isi }.filter { !it.dihapus && YearMonth.from(it.tanggal) == bulan }
    return Ringkasan(isi.filter { it.jenis == Jenis.MASUK }.sumOf { it.nominal }, isi.filter { it.jenis == Jenis.KELUAR }.sumOf { it.nominal })
}

fun penyesuaian(tercatat: Long, sebenarnya: Long, dompetId: String, tanggal: LocalDate): IsiTransaksi? = when {
    sebenarnya > tercatat -> IsiTransaksi(Jenis.SESUAI_TAMBAH, sebenarnya - tercatat, dompetId, tanggal = tanggal)
    sebenarnya < tercatat -> IsiTransaksi(Jenis.SESUAI_KURANG, tercatat - sebenarnya, dompetId, tanggal = tanggal)
    else -> null
}

/** null = sah. Aturan yang sama ditegakkan lagi di firestore.rules. */
fun periksa(isi: IsiTransaksi): String? = when {
    isi.nominal <= 0 -> "Isi jumlah uangnya dulu."
    isi.nominal > NOMINAL_MAKS -> "Jumlahnya terlalu besar."
    isi.jenis == Jenis.PINDAH && isi.dompetTujuanId == null -> "Pilih dompet tujuannya dulu."
    isi.jenis == Jenis.PINDAH && isi.dompetTujuanId == isi.dompetId -> "Dompet asal dan tujuan tidak boleh sama."
    isi.jenis in setOf(Jenis.MASUK, Jenis.KELUAR) && isi.kategori.isNullOrBlank() -> "Pilih kategorinya dulu."
    isi.catatan.length > CATATAN_MAKS -> "Catatan paling panjang $CATATAN_MAKS huruf."
    else -> null
}
