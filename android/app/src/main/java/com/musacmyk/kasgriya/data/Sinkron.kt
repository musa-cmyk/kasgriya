package com.musacmyk.kasgriya.data

import java.time.Duration
import java.time.Instant

/** Mundur sedikit dari penanda, karena urutan waktu server antarkiriman tidak dijamin persis. null = unduh semua. */
fun batasUnduh(terakhir: Instant?, mundur: Duration = Duration.ofMinutes(10)): Instant? = terakhir?.minus(mundur)

/** Hanya data yang dipastikan server yang boleh memajukan penanda. */
fun penandaBaru(lama: Instant?, dariCache: Boolean, diubah: List<Instant>): Instant? =
    if (dariCache) lama else (diubah + listOfNotNull(lama)).maxOrNull()
