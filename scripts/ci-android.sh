#!/usr/bin/env bash
# CI'da emülatör açıldıktan sonra çalışır: Appium'u başlatır, önce normal senaryoları, sonra
# uygulamayı çökerten bilinen hata senaryosunu ayrı bir Maven çağrısında koşar.
# Her çalıştırmanın raporları ayrı klasöre taşınır; ikisinden biri başarısızsa betik de başarısız olur.
set -uo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
RESULTS="$ROOT/results"
rm -rf "$RESULTS"
mkdir -p "$RESULTS"
cd "$ROOT"

adb shell dumpsys webviewupdate | grep -i "current webview" || true

nohup npx appium --port 4723 --address 127.0.0.1 \
  --allow-insecure uiautomator2:chromedriver_autodownload > "$RESULTS/appium-android.log" 2>&1 &

# Appium 60 saniye içinde yanıt vermezse koşu hiç başlamadan durur.
ready=false
for _ in $(seq 1 30); do
  if curl -sf http://127.0.0.1:4723/status > /dev/null; then
    ready=true
    break
  fi
  sleep 2
done
if [ "$ready" != true ]; then
  echo "Appium did not start on 127.0.0.1:4723" >&2
  tail -n 50 "$RESULTS/appium-android.log" >&2 || true
  exit 1
fi

# run_suite AD ETİKETLER: Maven'i koşar ve tests/target raporlarını results/AD altına taşır.
run_suite() {
  local name="$1" tags="$2" status=0
  mvn -B test -DexcludedGroups=unit -Dplatform=android -Dtarget=local \
    -Dcucumber.filter.tags="$tags" || status=$?
  mkdir -p "$RESULTS/$name"
  for f in cucumber-report.html cucumber.json summary.json evidence surefire-reports; do
    if [ -e "tests/target/$f" ]; then
      mv "tests/target/$f" "$RESULTS/$name/"
    fi
  done
  return "$status"
}

main=0
known=0
run_suite main "not @known-bug and not @cloud" || main=$?
run_suite known-bug "@known-bug and @android" || known=$?

echo "main suite exit=$main, known-bug suite exit=$known"
if [ "$main" -ne 0 ] || [ "$known" -ne 0 ]; then
  exit 1
fi
