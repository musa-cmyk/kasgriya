package com.musacmyk.kasgriya.data

import com.musacmyk.kasgriya.uang.IsiTransaksi
import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

data class Kiriman(val riwayatId: String, val transaksiId: String, val keluargaId: String, val aksi: String, val isi: IsiTransaksi, val ditolak: Boolean = false)

/**
 * Salinan catatan yang belum dipastikan sampai di server. Firestore membuang perubahan yang ditolak server,
 * jadi tanpa salinan ini catatan offline bisa lenyap tanpa pemberitahuan.
 */
class KotakKeluar(private val berkas: File) {
    private val aliran = MutableStateFlow(baca())
    val isi: StateFlow<List<Kiriman>> = aliran.asStateFlow()

    fun tambah(k: Kiriman) = ganti { it + k }
    fun hapus(riwayatId: String) = ganti { l -> l.filterNot { it.riwayatId == riwayatId } }
    fun tandaiDitolak(riwayatId: String) = ganti { l -> l.map { if (it.riwayatId == riwayatId) it.copy(ditolak = true) else it } }
    fun kosongkan() = ganti { emptyList() }

    @Synchronized private fun ganti(ubah: (List<Kiriman>) -> List<Kiriman>) {
        val baru = ubah(aliran.value)
        if (baru == aliran.value) return
        val larik = JSONArray()
        baru.forEach { k ->
            val isi = JSONObject(); petaDariIsi(k.isi).forEach { (kunci, nilai) -> isi.put(kunci, nilai ?: JSONObject.NULL) }
            larik.put(JSONObject().put("riwayatId", k.riwayatId).put("transaksiId", k.transaksiId).put("keluargaId", k.keluargaId).put("aksi", k.aksi).put("ditolak", k.ditolak).put("isi", isi))
        }
        val sementara = File(berkas.path + ".tmp")
        sementara.writeText(larik.toString())
        sementara.renameTo(berkas)
        aliran.value = baru
    }

    private fun baca(): List<Kiriman> {
        if (!berkas.exists()) return emptyList()
        return runCatching {
            val larik = JSONArray(berkas.readText())
            (0 until larik.length()).map { n ->
                val o = larik.getJSONObject(n); val i = o.getJSONObject("isi")
                val peta = i.keys().asSequence().associateWith { k -> if (i.isNull(k)) null else i.get(k) } + ("nominal" to i.getLong("nominal"))
                Kiriman(o.getString("riwayatId"), o.getString("transaksiId"), o.getString("keluargaId"), o.getString("aksi"), isiDariPeta(peta)!!, o.getBoolean("ditolak"))
            }
        }.getOrElse { berkas.renameTo(File(berkas.path + ".rusak")); emptyList() }
    }
}
