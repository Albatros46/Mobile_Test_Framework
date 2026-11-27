#!/usr/bin/env bash
# Test edilen uygulamaları apps/ altına indirir (CI): My Demo App (Android apk + iOS simülatör uygulaması) ve Wikipedia.
# Yayımlanan SHA-256 ile eşleşmeyen dosya kabul edilmez. İsteğe bağlı APK_CACHE_DIR: ':' ile ayrılmış birden fazla
# klasör olabilir, aynı adlı dosya önce oralarda aranır ve karması doğrulanmadan yayımlanmaz.
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
APPS="$ROOT/apps"
mkdir -p "$APPS"

sha256_of() {
  if command -v sha256sum >/dev/null 2>&1; then
    sha256sum "$1" | cut -d' ' -f1
  else
    shasum -a 256 "$1" | cut -d' ' -f1
  fi
}

# save_verified HEDEF SHA256(küçük harf) URL...  karması tutan ilk kaynak kazanır
save_verified() {
  local target="$1" expected="$2"
  shift 2
  local part="${target}.part" name url cached dir
  name="$(basename "$target")"

  # Var olan dosya yalnızca karması tutuyorsa korunur.
  if [ -f "$target" ]; then
    if [ "$(sha256_of "$target")" = "$expected" ]; then
      return 0
    fi
    # Bozuk ya da eski dosya silinir ve aşağıda yeniden indirilir.
    rm -f "$target"
    echo "SHA-256 of $name does not match the published value, downloading again" >&2
  fi

  rm -f "$part"
  # Önbellek klasörlerinde aynı adlı dosya varsa indirmeden kopyalanır; karma yayımlamadan önce denetlenir.
  if [ -n "${APK_CACHE_DIR:-}" ]; then
    local IFS=':'
    for dir in $APK_CACHE_DIR; do
      [ -n "$dir" ] || continue
      cached="$dir/$name"
      if [ -f "$cached" ]; then
        cp "$cached" "$part"
        if [ "$(sha256_of "$part")" = "$expected" ]; then
          mv -f "$part" "$target"
          return 0
        fi
        rm -f "$part"
        echo "Cached $cached does not match the published SHA-256, skipped" >&2
      fi
    done
    unset IFS
  fi

  for url in "$@"; do
    rm -f "$part"
    # Yönlendirmeler dahil yalnızca HTTPS.
    if ! curl --proto '=https' --proto-redir '=https' -fL -sS --retry 3 -o "$part" "$url"; then
      rm -f "$part"
      echo "Download from $url failed" >&2
      continue
    fi
    if [ "$(sha256_of "$part")" != "$expected" ]; then
      rm -f "$part"
      echo "SHA-256 from $url does not match the published value" >&2
      continue
    fi
    mv -f "$part" "$target"
    return 0
  done

  rm -f "$part"
  echo "Could not download $name" >&2
  exit 1
}

# My Demo App, Android: apk olduğu gibi kullanılır
APK="$APPS/mda-2.3.0-27.apk"
save_verified "$APK" "bd3a3d6f2d50e076b2701ed2cc6a0ca82157b40a7033cf5be9f5d084b6591ec8" \
  "https://github.com/saucelabs/my-demo-app-android/releases/download/2.3.0/mda-2.3.0-27.apk"

# My Demo App, iOS: simülatör zip'i Payload/My Demo App.app içerir; testlerin kullandığı ada taşınır
# Zip her çalıştırmada doğrulanır ve uygulama klasörü her seferinde ondan yeniden açılır,
# böylece önceden var olan klasör karma denetimini atlatamaz.
IOS_APP="$APPS/SauceLabs-Demo-App.app"
ZIP="$APPS/SauceLabs-Demo-App.Simulator.zip"
save_verified "$ZIP" "576285b16a750115bd8a294e4c50c86a88bcf28ba3d167c09e4223e7c91e9f18" \
  "https://github.com/saucelabs/my-demo-app-ios/releases/download/2.3.0/SauceLabs-Demo-App.Simulator.zip"
EXTRACT="$APPS/ios-extract"
rm -rf "$EXTRACT" "$IOS_APP"
unzip -q "$ZIP" -d "$EXTRACT"
mv "$EXTRACT/Payload/My Demo App.app" "$IOS_APP"
rm -rf "$EXTRACT"

# Wikipedia, F-Droid kararlı sürüm; F-Droid /repo'dan kaldırsa da arşiv adresi hâlâ sunar
WIKIPEDIA="$APPS/org.wikipedia_50619.apk"
save_verified "$WIKIPEDIA" "ce0cd4a602bc6ae28d1b9e84623346a807b01d28a728a2f1dac10c5a6f37f367" \
  "https://f-droid.org/repo/org.wikipedia_50619.apk" \
  "https://f-droid.org/archive/org.wikipedia_50619.apk"

echo "OK: $APK"
echo "OK: $IOS_APP"
echo "OK: $WIKIPEDIA"
