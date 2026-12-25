# Kasgriya

Pencatat kas keluarga untuk Android. Suami dan istri mencatat dari HP masing-masing, saldonya satu, dan tetap jalan saat offline.

<p align="center">
  <img src="docs/gambar/pembuka.webp" width="230" alt="Animasi pembuka: dua koin masuk ke satu rumah, lalu muncul nama Kasgriya">
  <img src="docs/gambar/beranda.webp" width="230" alt="Beranda: total uang keluarga, saldo dompet, dan catatan terakhir">
  <img src="docs/gambar/catat.webp" width="230" alt="Mencatat pengeluaran: jumlah, kategori, lalu Simpan">
</p>
<p align="center">
  <img src="docs/gambar/riwayat.webp" width="230" alt="Riwayat catatan dengan pencarian dan saringan">
  <img src="docs/gambar/jejak.webp" width="230" alt="Jejak perubahan: siapa mengubah apa dan kapan">
</p>

Gambar diambil dari aplikasi yang berjalan di emulator, dengan data contoh.

**Status:** Tahap 1, versi uji. Belum ada ekspor, jadi tetap simpan catatan keuangan lama.

Aplikasi ini hanya mencatat. Ia tidak terhubung ke bank dan tidak memindahkan uang.

## Data dan hak akses

- Data disimpan di proyek Firebase milik pengelola aplikasi. Yang mengunduh APK tidak bisa membuat keluarga tanpa didaftarkan pengelola.
- Hak akses ditegakkan di `firestore.rules` dan diuji di `firestore-tests/`.
- Pengelola proyek Firebase secara teknis bisa membaca data lewat Firebase Console.
- Repo ini tidak memuat kunci, konfigurasi Firebase, atau data pengguna.

## Memakai proyek Firebase sendiri

1. Buat proyek Firebase, nyalakan Authentication (Email/Password) dan Firestore (Production mode).
2. Tempel `firestore.rules` di Firestore > Rules, lalu Publish.
3. Daftarkan aplikasi Android `com.musacmyk.kasgriya` dan isi secret `GOOGLE_SERVICES_JSON`, `KASGRIYA_KEYSTORE_B64`, dan `KASGRIYA_KEY_PASS`.
4. Daftar di aplikasi, salin kode akunnya, lalu buat dokumen `izin/<kode akun>` dengan kolom `nama`.

## Uji

- Hitungan dan logika layar: `cd android && ./gradlew :app:testDebugUnitTest`
- Aturan server: `cd firestore-tests && npm ci && npm test`
- Dua HP dengan emulator Firebase: `.github/workflows/perangkat.yml`

## Lisensi

GPL-3.0-or-later dengan ketentuan tambahan pasal 7(b). Lihat [LICENSE](LICENSE) dan [NOTICE](NOTICE). Dibuat oleh musa-cmyk · Ruang Digital.
