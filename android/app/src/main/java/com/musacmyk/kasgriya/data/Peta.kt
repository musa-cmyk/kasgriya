package com.musacmyk.kasgriya.data

import com.musacmyk.kasgriya.uang.IsiTransaksi
import com.musacmyk.kasgriya.uang.Jenis
import java.time.LocalDate

fun petaDariIsi(i: IsiTransaksi): Map<String, Any?> = mapOf(
    "jenis" to i.jenis.name, "nominal" to i.nominal, "dompetId" to i.dompetId, "dompetTujuanId" to i.dompetTujuanId,
    "kategori" to i.kategori, "catatan" to i.catatan, "tanggal" to i.tanggal.toString(), "dihapus" to i.dihapus,
)

/** null jika bentuknya tidak dikenali, misalnya dibuat versi aplikasi yang lebih baru. */
fun isiDariPeta(p: Map<String, Any?>?): IsiTransaksi? = p?.let {
    runCatching {
        IsiTransaksi(
            Jenis.valueOf(it["jenis"] as String), it["nominal"] as Long, it["dompetId"] as String, it["dompetTujuanId"] as String?,
            it["kategori"] as String?, it["catatan"] as String, LocalDate.parse(it["tanggal"] as String), it["dihapus"] as Boolean,
        )
    }.getOrNull()
}
