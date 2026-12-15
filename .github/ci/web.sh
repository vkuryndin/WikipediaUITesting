#!/usr/bin/env bash
set -eo pipefail

mkdir -p build/ci-diagnostics
case "$BROWSER" in
  chrome) google-chrome --version ;;
  firefox) firefox --version ;;
esac | tee build/ci-diagnostics/browser.txt
bash gradlew --no-daemon --offline test -Dweb.headless=true \
  "-Dweb.browser=$BROWSER" "-Dweb.mobile.emulation=$EMULATION" "-PwebForks=1"
