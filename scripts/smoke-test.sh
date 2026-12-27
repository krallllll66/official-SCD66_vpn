#!/usr/bin/env bash
# Installs the APK on the CI emulator, opens it, pokes around and reports crashes.
set -u
adb install -r apk/*.apk || exit 1
adb logcat -c
adb shell am start -W -n com.scd66.vpn/com.mlmvpn.scanner.MainActivity
sleep 30
echo "=== pid after launch: $(adb shell pidof com.scd66.vpn)"
adb shell monkey -p com.scd66.vpn --pct-touch 80 --pct-motion 15 --pct-nav 0 --pct-majornav 5 --pct-syskeys 0 --pct-appswitch 0 --throttle 400 -s 7 250 | tail -5
sleep 5
echo "=== crash buffer"
adb logcat -d -b crash | tail -150
echo "=== runtime errors"
adb logcat -d | grep -E "AndroidRuntime|FATAL|UnsatisfiedLink|ANR in|Fatal signal" | head -80
test -z "$(adb logcat -d -b crash | grep com.scd66.vpn)"
