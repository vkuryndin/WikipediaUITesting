#!/usr/bin/env bash
set -eo pipefail

case "${1:-}" in
  kvm)
    test -e /dev/kvm
    echo 'KERNEL=="kvm", GROUP="kvm", MODE="0666", OPTIONS+="static_node=kvm"' | sudo tee /etc/udev/rules.d/99-kvm4all.rules
    sudo udevadm control --reload-rules
    sudo udevadm trigger --name-match=kvm
    sudo chmod 666 /dev/kvm
    ;;
  install)
    npm install --global appium@4.1.0
    appium driver install uiautomator2@10.8.6
    appium driver list --installed
    curl --fail --silent --show-error --location --retry 3 \
      'https://releases.wikimedia.org/mobile/android/wikipedia/stable/wikipedia-50624-r-2026-12-11.apk' \
      -o "$RUNNER_TEMP/wikipedia.apk"
    ;;
  sdk)
    mkdir -p build/ci-diagnostics
    SDK_ROOT="${ANDROID_HOME:-${ANDROID_SDK_ROOT:?Android SDK is missing}}"
    SDK_MANAGER="$SDK_ROOT/cmdline-tools/latest/bin/sdkmanager"
    if [[ ! -x "$SDK_MANAGER" ]]; then
      SDK_MANAGER="$(find "$SDK_ROOT/cmdline-tools" -type f -name sdkmanager | sort -V | tail -n 1)"
    fi
    if [[ -z "$SDK_MANAGER" || ! -x "$SDK_MANAGER" ]]; then
      echo 'Android SDK command-line tools not found' | tee build/ci-diagnostics/sdk-packages.txt
      exit 1
    fi
    if [[ "$SDK_API" == '37.0' ]]; then
      echo 'Android SDK Command-line Tools before update:'
      "$SDK_MANAGER" --sdk_root="$SDK_ROOT" --version
      # The emulator action uses cmdline-tools/latest/bin to create the AVD.
      (set +o pipefail; yes | "$SDK_MANAGER" --sdk_root="$SDK_ROOT" --install 'cmdline-tools;latest' --channel=0)
      SDK_MANAGER="$SDK_ROOT/cmdline-tools/latest/bin/sdkmanager"
      test -x "$SDK_MANAGER"
      test -x "$SDK_ROOT/cmdline-tools/latest/bin/avdmanager"
      echo 'Android SDK Command-line Tools after update:'
      "$SDK_MANAGER" --sdk_root="$SDK_ROOT" --version
    fi
    echo "$(dirname "$SDK_MANAGER")" >> "$GITHUB_PATH"
    "$SDK_MANAGER" --sdk_root="$SDK_ROOT" --list --channel=0 2>&1 | tee build/ci-diagnostics/sdk-packages.txt
    for package in "platforms;android-$SDK_API" "system-images;android-$SDK_API;google_apis_playstore;x86_64"; do
      if ! awk -F '|' -v pkg="$package" '{gsub(/^[[:space:]]+|[[:space:]]+$/, "", $1); if ($1 == pkg) found=1} END {exit !found}' build/ci-diagnostics/sdk-packages.txt; then
        echo "Required stable Android SDK package is unavailable: $package" | tee -a build/ci-diagnostics/sdk-packages.txt
        exit 1
      fi
    done
    ;;
  *) echo "Unknown command: ${1:-}" >&2; exit 2 ;;
esac
