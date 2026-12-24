package com.musacmyk.kasgriya

import android.app.Application
import com.musacmyk.kasgriya.data.AkunRepo
import com.musacmyk.kasgriya.data.KeluargaRepo
import com.musacmyk.kasgriya.data.Layanan

const val ATRIBUSI = "Dibuat oleh musa-cmyk · Ruang Digital"
const val ALAMAT_REPO = "https://github.com/musa-cmyk/kasgriya"

class Aplikasi : Application() {
    val layanan by lazy { Layanan(this) }
    val akun by lazy { AkunRepo(layanan) }
    val keluarga by lazy { KeluargaRepo(layanan) }
}
