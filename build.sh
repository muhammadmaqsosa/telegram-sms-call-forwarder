#!/usr/bin/env bash
# Builds and signs the APK with plain command-line tools (no Gradle).
# Requirements: JDK 17+, Android SDK with platforms;android-34 and build-tools;34.0.0
#   export ANDROID_HOME=/path/to/sdk
#   export KS_PATH=/path/to/release.jks KS_ALIAS=forwarder KS_PASS=yourpassword   (or leave unset to create a throwaway debug key)
set -euo pipefail
: "${ANDROID_HOME:?set ANDROID_HOME}"
BT="$ANDROID_HOME/build-tools/34.0.0"; AJ="$ANDROID_HOME/platforms/android-34/android.jar"
cd "$(dirname "$0")"
rm -rf out && mkdir -p out/compiled out/gen out/classes out/dex
"$BT/aapt2" compile --dir app/res -o out/compiled
"$BT/aapt2" link -o out/base.apk -I "$AJ" --manifest app/AndroidManifest.xml --java out/gen \
  --min-sdk-version 24 --target-sdk-version 34 --version-code 4 --version-name 1.3 out/compiled/*.flat
javac -encoding UTF-8 -source 8 -target 8 -Xlint:-options -bootclasspath "$AJ" -d out/classes $(find app/src out/gen -name '*.java')
"$BT/d8" --release --min-api 24 --lib "$AJ" --output out/dex $(find out/classes -name '*.class')
cp out/base.apk out/unsigned.apk && (cd out/dex && zip -q ../unsigned.apk classes.dex)
"$BT/zipalign" -f -p 4 out/unsigned.apk out/aligned.apk
if [ -z "${KS_PATH:-}" ]; then
  KS_PATH=out/debug.jks; KS_ALIAS=forwarder; KS_PASS=changeit
  [ -f "$KS_PATH" ] || keytool -genkeypair -keystore "$KS_PATH" -alias "$KS_ALIAS" -keyalg RSA -keysize 2048 -validity 10000 \
      -storepass "$KS_PASS" -keypass "$KS_PASS" -dname "CN=Debug, O=Personal, C=DE"
fi
export KSPW="$KS_PASS"
"$BT/apksigner" sign --ks "$KS_PATH" --ks-key-alias "${KS_ALIAS:-forwarder}" --ks-pass env:KSPW --key-pass env:KSPW --out telegram-forwarder.apk out/aligned.apk
"$BT/apksigner" verify telegram-forwarder.apk && echo "Built telegram-forwarder.apk"
