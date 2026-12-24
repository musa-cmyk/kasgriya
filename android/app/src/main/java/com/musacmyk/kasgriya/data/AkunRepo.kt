package com.musacmyk.kasgriya.data

import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.UserProfileChangeRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

fun periksaDaftar(nama: String, email: String, sandi: String): String? = when {
    nama.isBlank() -> "Isi namamu dulu."
    !Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$").matches(email.trim()) -> "Alamat email belum benar."
    sandi.length < 8 -> "Kata sandi minimal 8 huruf."
    else -> null
}

fun pesanAkun(kode: String): String = when (kode) {
    "ERROR_INVALID_CREDENTIAL", "ERROR_WRONG_PASSWORD", "ERROR_USER_NOT_FOUND", "ERROR_INVALID_EMAIL" -> "Email atau kata sandi salah."
    "ERROR_EMAIL_ALREADY_IN_USE" -> "Email ini sudah terdaftar. Coba masuk."
    "ERROR_WEAK_PASSWORD" -> "Kata sandi terlalu mudah ditebak."
    "ERROR_TOO_MANY_REQUESTS" -> "Terlalu banyak percobaan. Tunggu beberapa menit."
    "ERROR_USER_DISABLED" -> "Akun ini dinonaktifkan."
    "ERROR_OPERATION_NOT_ALLOWED" -> "Login email belum dinyalakan di Firebase."
    else -> "Belum berhasil. Coba lagi."
}

class AkunRepo(private val l: Layanan) {
    suspend fun daftar(nama: String, email: String, sandi: String): Result<Unit> {
        periksaDaftar(nama, email, sandi)?.let { return Result.failure(GalatPengguna(it)) }
        return coba {
            val akun = l.auth.createUserWithEmailAndPassword(email.trim(), sandi).await().user!!
            akun.updateProfile(UserProfileChangeRequest.Builder().setDisplayName(nama.trim().take(60)).build()).await()
        }
    }

    suspend fun masuk(email: String, sandi: String): Result<Unit> {
        if (email.isBlank() || sandi.isEmpty()) return Result.failure(GalatPengguna("Isi email dan kata sandi dulu."))
        return coba { l.auth.signInWithEmailAndPassword(email.trim(), sandi).await() }
    }

    suspend fun lupaSandi(email: String): Result<Unit> {
        if ('@' !in email) return Result.failure(GalatPengguna("Isi alamat emailmu dulu."))
        return coba { l.auth.sendPasswordResetEmail(email.trim()).await() }
    }

    /** Data keluarga dihapus dari HP supaya tidak terlihat akun berikutnya. */
    suspend fun keluar() = l.tuntas { l.tandaiBersih(); l.auth.signOut(); l.bersihkan() }

    private suspend fun coba(kerja: suspend () -> Any?): Result<Unit> = try {
        kerja(); Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: FirebaseNetworkException) {
        Result.failure(GalatPengguna("Tidak ada internet. Coba lagi saat tersambung."))
    } catch (e: FirebaseTooManyRequestsException) {
        Result.failure(GalatPengguna(pesanAkun("ERROR_TOO_MANY_REQUESTS")))
    } catch (e: Exception) {
        Result.failure(GalatPengguna(pesanAkun((e as? FirebaseAuthException)?.errorCode.orEmpty())))
    }
}
