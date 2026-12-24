#!/usr/bin/env bash
# Gagal (kode 1) jika folder memuat kunci atau berkas konfigurasi rahasia. Hanya nama berkas yang dicetak.
# Pakai --apk untuk isi APK: kunci web Firebase (AIza...) memang tertanam di sana dan bukan rahasia.
set -u
apk=0; [ "${1:-}" = "--apk" ] && { apk=1; shift; }
folder="${1:?Pemakaian: cek-rahasia.sh [--apk] <folder>}"
[ -d "$folder" ] || { echo "Folder tidak ada: $folder"; exit 2; }
pola='AQ\.[0-9A-Za-z_-]{30,}|-----BEGIN [A-Z ]*PRIVATE KEY-----'
[ $apk -eq 0 ] && pola="AIza[0-9A-Za-z_-]{35}|$pola"
berkas="$(find "$folder" \( -name .git -o -name node_modules \) -prune -o -type f \( -name 'google-services.json' -o -name '*.p12' -o -name '*.jks' -o -name '*.keystore' \) -print)"
[ -n "$berkas" ] && { echo "Berkas rahasia ditemukan:"; echo "$berkas"; exit 1; }
temuan="$(grep -rlaE --exclude-dir=.git --exclude-dir=node_modules -e "$pola" "$folder")"
case $? in
  0) echo "Rahasia ditemukan di:"; echo "$temuan"; exit 1 ;;
  1) echo "Tidak ada rahasia di $folder"; exit 0 ;;
  *) echo "Pemeriksaan gagal dijalankan"; exit 2 ;;
esac
