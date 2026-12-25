package com.musacmyk.kasgriya

import android.app.Application
import com.musacmyk.kasgriya.data.AkunRepo
import com.musacmyk.kasgriya.data.KeluargaRepo
import com.musacmyk.kasgriya.data.Layanan
import com.musacmyk.kasgriya.data.Status
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn

const val ATRIBUSI = "Dibuat oleh musa-cmyk · Ruang Digital"
const val BYLINE = "by musa-cmyk"
const val ALAMAT_REPO = "https://github.com/musa-cmyk/kasgriya"

class Aplikasi : Application() {
    val layanan by lazy { Layanan(this) }
    val akun by lazy { AkunRepo(layanan) }
    val keluarga by lazy { KeluargaRepo(layanan) }
    /** Dipantau selama aplikasi hidup, supaya kembali dari aplikasi lain tidak memulai dari "memuat". */
    val status by lazy { keluarga.status.stateIn(CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate), SharingStarted.Eagerly, Status.Memuat) }
}
