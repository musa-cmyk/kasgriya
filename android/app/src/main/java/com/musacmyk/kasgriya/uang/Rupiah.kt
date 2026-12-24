package com.musacmyk.kasgriya.uang

fun titik(angka: String): String = angka.reversed().chunked(3).joinToString(".").reversed()

fun rupiah(n: Long): String = (if (n < 0) "-Rp" else "Rp") + titik(n.toString().removePrefix("-"))

/** Menerima angka dengan atau tanpa titik ribuan. Selain itu null, supaya tidak ada nominal hasil tebakan. */
fun bacaNominal(teks: String): Long? = teks.trim().replace(".", "").takeIf { t -> t.isNotEmpty() && t.all { it in '0'..'9' } }?.toLongOrNull()
