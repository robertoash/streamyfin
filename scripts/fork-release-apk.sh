#!/usr/bin/env bash
# Builds the Streamyfin Fix release APK, signed with the fork's key:
#   scripts/fork-release-apk.sh  ->  ~/.cache/streamyfin-fix/streamyfin-fix.apk
# Key: ~/.local/share/streamyfin-fix/{release.jks,signing.properties}, backed up
# and restored by store-apk-key streamyfin-fix. Needs bun, jq, JDK 17 (what
# upstream CI builds with; JDK 21 fails on mismatched Kotlin/Java JVM targets)
# on PATH or in JAVA_HOME, and the Android SDK (ANDROID_HOME, default
# ~/Android/Sdk). ABIs: arm64-v8a (phones) and x86_64 (emulator) unless
# ORG_GRADLE_PROJECT_reactNativeArchitectures says otherwise.
set -euo pipefail
ROOT=$(cd "$(dirname "$0")/.." && pwd)
KEY_DIR="$HOME/.local/share/streamyfin-fix"
JKS="$KEY_DIR/release.jks"
PROPS="$KEY_DIR/signing.properties"
OUT="$HOME/.cache/streamyfin-fix"
export ANDROID_HOME="${ANDROID_HOME:-$HOME/Android/Sdk}"
export ORG_GRADLE_PROJECT_reactNativeArchitectures="${ORG_GRADLE_PROJECT_reactNativeArchitectures:-arm64-v8a,x86_64}"
[[ -n "${JAVA_HOME:-}" ]] && export PATH="$JAVA_HOME/bin:$PATH"
BT="$ANDROID_HOME/build-tools/$(ls "$ANDROID_HOME/build-tools" | sort -V | tail -n1)"

die() { echo "❌ $*" >&2; exit 1; }
prop() { sed -nE "s/^[[:space:]]*$1[[:space:]]*[=:][[:space:]]*//p" "$PROPS" | head -n1 | tr -d '\r'; }
java -version 2>&1 | head -n1 | grep -q '"17\.' || die "JDK 17 needed (java -version: $(java -version 2>&1 | head -n1))"
[[ -f "$JKS" && -f "$PROPS" ]] || die "no key in $KEY_DIR: store-apk-key streamyfin-fix --restore writes it"

mkdir -p "$OUT"
cd "$ROOT"
bun install --frozen-lockfile
PKG=$(bunx expo config --json --type public | jq -r '.android.package')
jq --arg pkg "$PKG" '.client[].client_info.android_client_info.package_name = $pkg' \
  google-services.json >"$OUT/google-services.json"
export GOOGLE_SERVICES_JSON="$OUT/google-services.json"
bunx expo prebuild --platform android --clean --no-install
(cd android && ./gradlew --no-daemon assembleRelease)
BUILT=$(ls android/app/build/outputs/apk/release/*.apk | head -n1)
"$BT/zipalign" -f -p 4 "$BUILT" "$OUT/aligned.apk"
STOREPASS=$(prop storePassword) KEYPASS=$(prop keyPassword) "$BT/apksigner" sign \
  --ks "$JKS" --ks-key-alias "$(prop keyAlias)" \
  --ks-pass env:STOREPASS --key-pass env:KEYPASS \
  --out "$OUT/streamyfin-fix.apk" "$OUT/aligned.apk"
rm -f "$OUT/aligned.apk" "$OUT/streamyfin-fix.apk.idsig"
"$BT/apksigner" verify --print-certs "$OUT/streamyfin-fix.apk" | grep -m1 'SHA-256'
echo "✅ $OUT/streamyfin-fix.apk ($PKG)"
