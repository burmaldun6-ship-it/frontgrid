#!/usr/bin/env bash
# Generates isolated JSSE test identities for two disposable listeners; never touches the APK signing key.
set -euo pipefail
cd "$(dirname "$0")/../.."
work=$(mktemp -d)
trap 'rm -rf -- "$work"' EXIT
android="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-}}/platforms/android-${ANDROID_API:-35}/android.jar"
[[ -f "$android" ]] || { echo "Android SDK platform 35 required" >&2; exit 2; }
# This passphrase protects only the per-run throwaway JVM fixture, not an app identity.
pass=local-fixture-080
for id in A B; do
  keytool -genkeypair -noprompt -alias "test$id" -keyalg EC -groupname secp256r1 -storetype PKCS12 \
    -keystore "$work/$id.p12" -storepass "$pass" -keypass "$pass" -dname "CN=Room Test $id" -validity 2 >/dev/null 2>&1
done
mkdir -p "$work/out"
javac -encoding UTF-8 -cp "$android" -d "$work/out" app/src/main/java/com/dotstudio/frontgrid/*.java tests/lan/RoomJourney.java
java -cp "$work/out:$android" com.dotstudio.frontgrid.RoomJourney "$work/A.p12" "$work/B.p12" "$pass"
