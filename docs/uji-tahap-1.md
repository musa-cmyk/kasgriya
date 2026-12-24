# Uji Tahap 1 di dua HP

Sebelum memasang APK: tempel `firestore.rules` di Firebase Console > Firestore > Rules, lalu Publish.

| Uji | Lulus jika | Hasil |
|---|---|---|
| Catat belanja dari Beranda | Kurang dari 10 detik | |
| Suami mencatat, istri melihat | Muncul di HP istri saat keduanya online | |
| Keduanya mode pesawat, masing-masing 3 catatan, lalu online | 6 catatan dan saldo sama di kedua HP | |
| Ketik jumlah, pindah ke WhatsApp, kembali | Isian masih ada | |
| Istri mengubah catatan suami | Jejak menyebut nama istri dan nilai lamanya | |
| Hapus lalu pulihkan | Saldo kembali seperti semula | |
| Pindah Bank ke Tunai | Total kas tetap | |
| Akun ketiga dengan kode, belum disetujui | Tidak melihat apa pun | |
| Akun ketiga mencoba membuat keluarga | Tidak bisa | |
| Keluar, lalu masuk di HP lain | Semua catatan muncul | |
| Pasang versi berikutnya di atasnya | Tetap masuk dan data utuh | |
