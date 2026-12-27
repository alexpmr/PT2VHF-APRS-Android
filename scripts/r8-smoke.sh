#!/usr/bin/env bash
# Teste de fumaça do build com R8 (1.6): instala, abre, passa o monkey e procura falhas no logcat.
set -uo pipefail
apk="$1"
pkg=com.pt2vhf.aprs
mkdir -p r8-smoke
adb install -r -g "$apk"
adb logcat -c
adb shell am start -W -n "$pkg/.MainActivity"
sleep 8
adb shell pidof "$pkg" || { echo "app não está rodando depois de abrir"; adb logcat -d > r8-smoke/logcat.txt; exit 1; }
adb exec-out screencap -p > r8-smoke/start.png || true
# Sem teclas de sistema nem troca de app; sem configuração de indicativo o app não transmite nada.
adb shell monkey -p "$pkg" -s 1606 --throttle 250 --pct-syskeys 0 --pct-appswitch 0 --pct-anyevent 0 \
  --ignore-security-exceptions --ignore-timeouts -v 1500 > r8-smoke/monkey.txt 2>&1
status=$?
adb exec-out screencap -p > r8-smoke/end.png || true
adb logcat -d > r8-smoke/logcat.txt
grep -E "^// (CRASH|NOT RESPONDING)|^Events injected|^// Monkey finished" r8-smoke/monkey.txt || true
# ANR no emulador com GPU por software não reprova (aparelho lento demais para valer como sinal); só avisa.
grep -q "NOT RESPONDING" r8-smoke/monkey.txt && { echo "aviso: ANR no emulador"; grep -A 12 "NOT RESPONDING" r8-smoke/monkey.txt | head -40; }
# Só falhas do próprio app: o logcat traz ClassNotFound de apps do sistema que não interessam.
if grep -A 40 "FATAL EXCEPTION" r8-smoke/logcat.txt | grep -q "Process: $pkg"; then
  echo "falha do app no logcat"; grep -A 40 "FATAL EXCEPTION" r8-smoke/logcat.txt | head -80; exit 1
fi
if grep -q "// CRASH" r8-smoke/monkey.txt || { [ $status -ne 0 ] && ! grep -q "NOT RESPONDING" r8-smoke/monkey.txt; }; then echo "monkey encontrou falha"; exit 1; fi
echo "R8 smoke OK"
