package com.musacmyk.kasgriya.uang

import java.time.Instant
import java.time.LocalDate

enum class Jenis { MASUK, KELUAR, PINDAH, SALDO_AWAL, SESUAI_TAMBAH, SESUAI_KURANG }

/** Bagian yang bisa diubah pengguna. Disimpan utuh di transaksi dan disalin ke riwayat. */
data class IsiTransaksi(
    val jenis: Jenis,
    val nominal: Long,
    val dompetId: String,
    val dompetTujuanId: String? = null,
    val kategori: String? = null,
    val catatan: String = "",
    val tanggal: LocalDate,
    val dihapus: Boolean = false,
)

data class Transaksi(
    val id: String,
    val isi: IsiTransaksi,
    val dibuatOleh: String,
    val diubahOleh: String,
    val dibuat: Instant?,
    val diubah: Instant?,
    val terkirim: Boolean,
    val riwayatId: String,
)

data class Ringkasan(val masuk: Long, val keluar: Long)
