#!/usr/bin/env bash
# Uji scripts/cek-rahasia.sh. Contoh rahasia dirangkai saat berjalan supaya berkas ini sendiri tidak terdeteksi.
set -u
cek="$(cd "$(dirname "$0")" && pwd)/cek-rahasia.sh"
gagal=0
uji() { # nama uji, nama berkas, isi, kode keluar yang diharapkan, pilihan tambahan
  local d keluaran kode; d="$(mktemp -d)"
  printf '%s\n' "$3" > "$d/$2"
  keluaran="$(bash "$cek" ${5:-} "$d" 2>&1)"; kode=$?
  if [ "$kode" -ne "$4" ]; then echo "GAGAL: $1 (kode $kode, seharusnya $4)"; gagal=1
  elif [ "$4" -eq 1 ] && printf '%s' "$keluaran" | grep -qF -- "$3"; then echo "GAGAL: $1 (isi rahasia ikut tercetak)"; gagal=1
  else echo "LOLOS: $1"; fi
  rm -rf "$d"
}
a35="$(printf 'a%.0s' $(seq 35))"
uji "berkas bersih" contoh.txt 'val nama = "Kasgriya"' 0
uji "kunci Google di kode" contoh.txt "AIza$a35" 1
uji "kunci Firebase di APK" contoh.txt "AIza$a35" 0 --apk
uji "kunci privat di kode" contoh.txt "-----BEGIN PRIVATE"" KEY-----" 1
uji "kepala PEM milik pustaka di APK" contoh.txt "-----BEGIN PRIVATE"" KEY-----" 0 --apk
uji "kunci privat berisi di APK" contoh.txt "-----BEGIN PRIVATE"" KEY-----
MII$a35$a35" 1 --apk
uji "konfigurasi Firebase" google-services.json '{"project_info":1}' 1
uji "kunci tanda tangan" kasgriya.p12 'biner' 1
exit $gagal
