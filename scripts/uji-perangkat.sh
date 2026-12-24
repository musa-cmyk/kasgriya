#!/usr/bin/env bash
# Dijalankan di dalam firebase emulators:exec, dengan emulator Android sudah menyala.
kode=0
adb shell wm size 720x1520; adb shell wm density 320
adb shell "rm -rf /data/local/tmp/layar; mkdir -p /data/local/tmp/layar; chmod 777 /data/local/tmp/layar"
(cd android && ./gradlew :app:connectedDebugAndroidTest --stacktrace) || kode=$?
[ $kode -ne 0 ] && adb logcat -d -t 4000 | grep -E "Firestore|AndroidRuntime|kasgriya" | tail -80
adb pull /data/local/tmp/layar layar > /dev/null
# Gambar juga dicetak ke log, karena artefak tidak selalu bisa diunduh.
for f in layar/*.png; do echo "GAMBAR $(basename "$f") $(base64 -w0 "$f")"; done
exit $kode
