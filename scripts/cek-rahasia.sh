#!/usr/bin/env bash
# Gagal (kode 1) jika folder memuat kunci atau berkas konfigurasi rahasia. Hanya nama berkas yang dicetak.
# Pakai --apk untuk isi APK: kunci web Firebase (AIza...) memang tertanam di sana dan bukan rahasia, dan pustaka
# jaringan memuat tulisan pembuka PEM tanpa kunci. Di APK, pembuka PEM baru dianggap bocor kalau diikuti isi kuncinya.
set -u
apk=0; [ "${1:-}" = "--apk" ] && { apk=1; shift; }
folder="${1:?Pemakaian: cek-rahasia.sh [--apk] <folder>}"
[ -d "$folder" ] || { echo "Folder tidak ada: $folder"; exit 2; }
pem='-----BEGIN [A-Z ]*PRIVATE KEY-----'
if [ $apk -eq 1 ]; then pola="AQ\\.[0-9A-Za-z_-]{30,}|$pem([[:space:]]|\\\\n)*[0-9A-Za-z+/=]{40}"
else pola="AIza[0-9A-Za-z_-]{35}|AQ\\.[0-9A-Za-z_-]{30,}|$pem"; fi
berkas="$(find "$folder" \( -name .git -o -name node_modules \) -prune -o -type f \( -name 'google-services.json' -o -name '*.p12' -o -name '*.jks' -o -name '*.keystore' \) -print)"
[ -n "$berkas" ] && { echo "Berkas rahasia ditemukan:"; echo "$berkas"; exit 1; }
temuan="$(grep -rlazE --exclude-dir=.git --exclude-dir=node_modules -e "$pola" "$folder")"
case $? in
  0) echo "Rahasia ditemukan di:"; echo "$temuan"; exit 1 ;;
  1) echo "Tidak ada rahasia di $folder"; exit 0 ;;
  *) echo "Pemeriksaan gagal dijalankan"; exit 2 ;;
esac
