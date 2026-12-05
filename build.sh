#!/usr/bin/env bash
# Builds PlayGTA5.apk using only the Android SDK command-line tools (no Gradle, no internet).
set -euo pipefail
cd "$(dirname "$0")"

SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$HOME/Android/Sdk}}"
[ -d "$SDK/build-tools" ] || { echo "Android SDK not found. Set ANDROID_HOME (currently: $SDK)"; exit 1; }

BT=$(ls -d "$SDK"/build-tools/* | sort -V | tail -1)
PLAT=$(ls -d "$SDK"/platforms/android-* | grep -E 'android-[0-9]+$' | sort -V | tail -1)
JAR="$PLAT/android.jar"
echo "build-tools: $BT"
echo "platform:    $PLAT"

for t in java javac keytool zip; do
  command -v $t >/dev/null || { echo "Missing '$t'. Run: sudo apt install openjdk-17-jdk zip"; exit 1; }
done

rm -rf build && mkdir -p build/gen build/classes build/dex

"$BT/aapt2" compile --dir res -o build/res.zip
"$BT/aapt2" link -o build/base.apk -I "$JAR" --manifest AndroidManifest.xml \
  --min-sdk-version 21 --target-sdk-version 34 --version-code 1 --version-name 1.0 \
  --java build/gen build/res.zip

javac -source 8 -target 8 -Xlint:-options -bootclasspath "$JAR" -d build/classes \
  $(find src build/gen -name '*.java')

"$BT/d8" --lib "$JAR" --min-api 21 --output build/dex $(find build/classes -name '*.class')
zip -j -q build/base.apk build/dex/classes.dex

"$BT/zipalign" -f -p 4 build/base.apk build/aligned.apk

[ -f release.keystore ] || keytool -genkeypair -keystore release.keystore -alias key \
  -keyalg RSA -keysize 2048 -validity 10000 -storepass android -keypass android \
  -dname "CN=PlayGTA5, O=PlayGTA5, C=US"

"$BT/apksigner" sign --ks release.keystore --ks-pass pass:android --key-pass pass:android \
  --out PlayGTA5.apk build/aligned.apk
"$BT/apksigner" verify PlayGTA5.apk

echo
echo "Done: $(pwd)/PlayGTA5.apk"
echo "Phone: adb install -r PlayGTA5.apk"
echo "TV:    adb connect <tv-ip>:5555 && adb install -r PlayGTA5.apk"
