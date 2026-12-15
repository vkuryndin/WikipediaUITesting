#!/usr/bin/env bash
set -euo pipefail

# GitHub-hosted Linux runners may omit shared libraries needed by QEMU,
# even when the emulator is started without audio or a window.
case "${1:-}" in
  dependencies)
    sudo apt-get update -qq
    sudo apt-get install -y --no-install-recommends \
      libpulse0 libasound2t64 libnss3 libnspr4 libdbus-1-3 \
      libgl1 libegl1 libgl1-mesa-dri libvulkan1 mesa-vulkan-drivers \
      libx11-6 libx11-xcb1 libxcb1 libxcb-cursor0 libxcb-icccm4 \
      libxcb-image0 libxcb-keysyms1 libxcb-randr0 libxcb-render-util0 \
      libxcb-shape0 libxcb-shm0 libxcb-sync1 libxcb-xfixes0 libxcb-xinerama0 \
      libxcb-xkb1 libxkbcommon0 libxkbcommon-x11-0 libxcomposite1 \
      libxcursor1 libxdamage1 libxi6 libxtst6 libxrandr2 libxrender1 \
      libxext6 libxfixes3 libfontconfig1 libfreetype6 libglib2.0-0t64 \
      curl jq
    ;;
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
    echo 'Android SDK Command-line Tools before update:'
    "$SDK_MANAGER" --sdk_root="$SDK_ROOT" --version
    # sdkmanager cannot reliably replace the directory from which it is running.
    # Bootstrap outside the SDK and move old latest directories out of its inventory.
    BOOTSTRAP="$(mktemp -d "${RUNNER_TEMP:-/tmp}/android-tools.XXXXXX")"
    cp -a "$(dirname "$(dirname "$SDK_MANAGER")")/." "$BOOTSTRAP/tools/"
    mkdir -p "$BOOTSTRAP/previous"
    for old in "$SDK_ROOT/cmdline-tools/latest" "$SDK_ROOT"/cmdline-tools/latest-[0-9]*; do
      [[ -e "$old" || -L "$old" ]] || continue
      mv "$old" "$BOOTSTRAP/previous/"
    done
    # Only ignore SIGPIPE from yes; sdkmanager's status remains authoritative.
    if ! (set +o pipefail; yes 2>/dev/null | "$BOOTSTRAP/tools/bin/sdkmanager" --sdk_root="$SDK_ROOT" --install 'cmdline-tools;latest' --channel=0); then
      echo 'Failed to install current Android SDK command-line tools' >&2
      exit 1
    fi
    SDK_MANAGER="$SDK_ROOT/cmdline-tools/latest/bin/sdkmanager"
    test -x "$SDK_MANAGER"
    test -x "$SDK_ROOT/cmdline-tools/latest/bin/avdmanager"
    echo 'Android SDK Command-line Tools after update:'
    "$SDK_MANAGER" --sdk_root="$SDK_ROOT" --version
    cat "$SDK_ROOT/cmdline-tools/latest/source.properties"
    rm -rf "$BOOTSTRAP"
    if [[ -n "${GITHUB_PATH:-}" ]]; then
      echo "$(dirname "$SDK_MANAGER")" >> "$GITHUB_PATH"
    fi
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
