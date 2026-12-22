#!/usr/bin/env bash
# Build the native Java Android game with official command-line SDK tools; no Gradle or network needed.
set -euo pipefail

root=$(cd -- "$(dirname -- "$0")" && pwd)
source_dir="$root/app/src/main"
build_dir="$root/.build"
sdk="$(printenv ANDROID_SDK_ROOT || printenv ANDROID_HOME || true)"
if [[ -z "$sdk" ]]; then
  for try in "$HOME/Android/Sdk" "$HOME/Library/Android/sdk"; do
    if [[ -d "$try" ]]; then sdk="$try"; break; fi
  done
fi
if [[ -z "$sdk" || ! -d "$sdk" ]]; then
  echo "Set ANDROID_SDK_ROOT (or ANDROID_HOME) to a local Android SDK." >&2; exit 2
fi
api="$(printenv ANDROID_API || printf 35)"
tools_version="$(printenv ANDROID_BUILD_TOOLS || printf 35.0.0)"
minimum=24
target=35
android="$sdk/platforms/android-$api/android.jar"
bt="$sdk/build-tools/$tools_version"
out="$root/Frontgrid.apk"
if [[ $# -gt 1 ]]; then echo "Usage: $0 [output.apk]" >&2; exit 2; fi
if [[ $# -eq 1 ]]; then
  if [[ "$1" == /* ]]; then out="$1"; else out="$PWD/$1"; fi
fi
if [[ -n "$(printenv JAVA_HOME || true)" ]]; then
  java_home="$(printenv JAVA_HOME)"
  export PATH="$java_home/bin:$PATH"
fi
for bin in javac java keytool zip; do command -v "$bin" >/dev/null || { echo "Missing tool: $bin; use JDK 17+ and zip." >&2; exit 2; }; done
for bin in aapt2 d8 zipalign apksigner; do [[ -x "$bt/$bin" ]] || { echo "Missing $bt/$bin; install build-tools;$tools_version." >&2; exit 2; }; done
[[ -f "$android" ]] || { echo "Missing $android; install platforms;android-$api." >&2; exit 2; }
[[ -f "$source_dir/AndroidManifest.xml" ]] || { echo "AndroidManifest.xml not found." >&2; exit 2; }
[[ "$out" == *.apk ]] || { echo "Output path must end in .apk." >&2; exit 2; }

mkdir -p "$build_dir" "$(dirname -- "$out")"
work="$(mktemp -d "$build_dir/work.XXXXXX")"
cleanup() { rm -rf -- "$work"; }
trap cleanup EXIT
mkdir -p "$work/gen" "$work/class" "$work/dex"
resource_inputs=()
if [[ -d "$source_dir/res" ]] && [[ -n "$(find "$source_dir/res" -type f -print -quit)" ]]; then
  "$bt/aapt2" compile --dir "$source_dir/res" -o "$work/res.zip"
  resource_inputs+=("$work/res.zip")
fi
asset_inputs=()
if [[ -d "$source_dir/assets" ]]; then asset_inputs+=(-A "$source_dir/assets"); fi
"$bt/aapt2" link -I "$android" --manifest "$source_dir/AndroidManifest.xml" \
  --java "$work/gen" --min-sdk-version "$minimum" --target-sdk-version "$target" \
  -o "$work/unsigned.apk" "${asset_inputs[@]}" "${resource_inputs[@]}"

find "$source_dir/java" "$work/gen" -type f -name '*.java' -print0 |
  xargs -0 javac -source 8 -target 8 -Xlint:-options -encoding UTF-8 -bootclasspath "$bt/core-lambda-stubs.jar:$android" -d "$work/class"
find "$work/class" -type f -name '*.class' -print0 |
  xargs -0 "$bt/d8" --release --min-api "$minimum" --lib "$android" --output "$work/dex"
(
  cd -- "$work/dex"
  zip -q -0 "$work/unsigned.apk" classes*.dex
)
"$bt/zipalign" -f -p 4 "$work/unsigned.apk" "$work/aligned.apk"
# Store this project's test signing material outside the checkout/scratch/zip.
# For future builds, set FRONTGRID_SIGNING_DIR to the same private directory if moved.
signing_dir="${FRONTGRID_SIGNING_DIR:-${XDG_DATA_HOME:-$HOME/.local/share}/frontgrid/signing}"
umask 077
mkdir -p -- "$signing_dir"
keystore="$signing_dir/frontgrid-test.p12"
pass_file="$signing_dir/store.pass"
expected_cert="${FRONTGRID_EXPECT_CERT_SHA256:-}"
if [[ -n "$expected_cert" && ! "$expected_cert" =~ ^[0-9a-f]{64}$ ]]; then
  echo "FRONTGRID_EXPECT_CERT_SHA256 must be the verified lower-case SHA-256 certificate fingerprint." >&2; exit 2
fi
if [[ ! -e "$keystore" && ! -e "$pass_file" ]]; then
  if [[ -n "$expected_cert" ]]; then
    echo "Expected existing signer is missing. Restore the private signing files; no new signer generated." >&2; exit 2
  fi
  command -v openssl >/dev/null || { echo "OpenSSL is needed once to generate the local signing password." >&2; exit 2; }
  openssl rand -hex 24 > "$pass_file"
  if ! keytool -genkeypair -keystore "$keystore" -storetype PKCS12 \
    -storepass:file "$pass_file" -keypass:file "$pass_file" -alias frontgridtest -keyalg RSA \
    -keysize 3072 -validity 3650 -dname "CN=Frontgrid Local Test, O=Android, C=US"; then
    echo "Signing initialization failed. Inspect the private signing directory before retrying." >&2
    exit 2
  fi
fi
if [[ ! -f "$keystore" || ! -s "$pass_file" ]]; then
  echo "Incomplete signing material. Restore both private signing files before rebuilding." >&2; exit 2
fi
"$bt/apksigner" sign --v4-signing-enabled false --ks "$keystore" \
  --ks-key-alias frontgridtest --ks-pass "file:$pass_file" \
  --out "$work/signed.apk" "$work/aligned.apk"
"$bt/apksigner" verify --verbose "$work/signed.apk"
actual_cert=$("$bt/apksigner" verify --print-certs "$work/signed.apk" | awk '/Signer #1 certificate SHA-256 digest:/ {print $NF; exit}')
if [[ ! "$actual_cert" =~ ^[0-9a-f]{64}$ || ( -n "$expected_cert" && "$actual_cert" != "$expected_cert" ) ]]; then
  echo "APK signer doesn't match the expected certificate; no output installed." >&2; exit 2
fi
printf 'Signer SHA-256: %s\n' "$actual_cert"
"$bt/zipalign" -c -p 4 "$work/signed.apk"
mv -f -- "$work/signed.apk" "$out"
printf 'APK: %s\n' "$out"

