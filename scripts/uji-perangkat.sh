#!/usr/bin/env bash
# Dijalankan di dalam firebase emulators:exec, dengan emulator Android sudah menyala.
kode=0
(cd android && ./gradlew :app:connectedDebugAndroidTest --stacktrace) || kode=$?
exit $kode
