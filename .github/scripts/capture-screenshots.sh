#!/usr/bin/env bash
# يثبّت التطبيق على المحاكي ويلتقط لقطات الشاشة الحقيقية.
set -euo pipefail

echo "== waiting for device =="
adb wait-for-device
for i in $(seq 1 90); do
  booted="$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')"
  [ "$booted" = "1" ] && break
  sleep 2
done
echo "boot_completed=$(adb shell getprop sys.boot_completed | tr -d '\r')"
adb shell settings put global window_animation_scale 0 || true
adb shell settings put global transition_animation_scale 0 || true
adb shell settings put global animator_duration_scale 0 || true

APK="$(ls app/build/outputs/apk/debug/*.apk | head -n1)"
echo "== installing $APK =="
adb install -r -t "$APK"

echo "== granting runtime permissions =="
adb shell pm grant com.zapks.saltuk android.permission.POST_NOTIFICATIONS || true
adb shell pm grant com.zapks.saltuk android.permission.ACCESS_FINE_LOCATION || true
adb shell pm grant com.zapks.saltuk android.permission.ACCESS_COARSE_LOCATION || true
adb shell settings put system font_scale 1.0 || true

echo "== capturing =="
python3 .github/scripts/capture_screenshots.py
