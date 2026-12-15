#!/usr/bin/env bash
set -euo pipefail

LOG="$PWD/build/ci-diagnostics"
mkdir -p "$LOG"
STAGE=initialization
EMULATOR_PID=''
LOGCAT_PID=''
ADB=''
DEVICE=emulator-5554
export SDK_API="${SDK_API:-37.0}"
case "$SDK_API" in
  36|37.0) ;;
  *) echo "Unsupported Android SDK: $SDK_API" >&2; exit 2 ;;
esac
EXPECTED_API="${SDK_API%%.*}"
AVD="wiki-api${EXPECTED_API}-ci"
BOOT_TIMEOUT=600
IMAGE="system-images;android-$SDK_API;google_apis_playstore;x86_64"

stage() {
  STAGE="$1"
  printf '\n[%s] %s\n' "$(date -u +%FT%TZ)" "$STAGE" | tee -a "$LOG/stages.log"
}

capture_device() {
  [[ -n "$ADB" && -x "$ADB" ]] || return 0
  timeout 5s "$ADB" devices -l > "$LOG/adb-final.txt" 2>&1 || true
  timeout 5s "$ADB" -s "$DEVICE" shell getprop > "$LOG/device-properties.txt" 2>&1 || true
  timeout 15s "$ADB" -s "$DEVICE" logcat -b all -d -v threadtime > "$LOG/logcat-final.txt" 2>&1 || true
  timeout 10s "$ADB" -s "$DEVICE" exec-out screencap -p > "$LOG/boot-screen.png" 2> "$LOG/screencap-error.txt" || rm -f "$LOG/boot-screen.png"
}

cleanup() {
  local rc=$?
  trap - EXIT ERR
  set +e
  if [[ -n "$EMULATOR_PID" ]]; then
    capture_device
    ps -p "$EMULATOR_PID" -o pid,ppid,stat,etime,%cpu,%mem,args > "$LOG/emulator-process.txt" 2>&1
    timeout 5s "$ADB" -s "$DEVICE" emu kill > "$LOG/emulator-stop.txt" 2>&1
    if kill -0 "$EMULATOR_PID" 2>/dev/null; then
      kill "$EMULATOR_PID" 2>/dev/null
    fi
    for _ in {1..10}; do
      kill -0 "$EMULATOR_PID" 2>/dev/null || break
      sleep 1
    done
    kill -KILL "$EMULATOR_PID" 2>/dev/null
    wait "$EMULATOR_PID" 2>/dev/null
  fi
  if [[ -n "$LOGCAT_PID" ]]; then
    kill "$LOGCAT_PID" 2>/dev/null
    wait "$LOGCAT_PID" 2>/dev/null
  fi
  local result
  if [[ "$rc" -eq 0 ]]; then
    result=PASS
  else
    result=FAIL
    echo "::error::Android diagnostic failed at stage: $STAGE (exit $rc)"
    if [[ -f "$LOG/emulator.log" ]]; then
      echo 'Last 60 lines of emulator.log:'
      tail -n 60 "$LOG/emulator.log"
    fi
  fi
  printf '%s | stage=%s | exit=%s\n' "$result" "$STAGE" "$rc" | tee "$LOG/diagnostic-status.txt"
  if [[ -n "${GITHUB_STEP_SUMMARY:-}" ]]; then
    printf '### Android API %s\n\n- Result: **%s**\n- Last stage: `%s`\n- Exit code: `%s`\n' \
      "$EXPECTED_API" "$result" "$STAGE" "$rc" >> "$GITHUB_STEP_SUMMARY"
  fi
  exit "$rc"
}
trap cleanup EXIT
report_error() {
  local rc="$1" line="$2"
  printf '[%s] ERROR stage=%s line=%s exit=%s\n' "$(date -u +%FT%TZ)" "$STAGE" "$line" "$rc" >&2
}
trap 'report_error "$?" "$LINENO"' ERR

stage 'Inspect runner resources'
{ uname -a; lscpu; free -h; df -h; ls -l /dev/kvm; } 2>&1 | tee "$LOG/runner.txt"
export ANDROID_HOME="${ANDROID_HOME:-${ANDROID_SDK_ROOT:?Android SDK is missing}}"
export ANDROID_SDK_ROOT="$ANDROID_HOME"
export ANDROID_SERIAL="$DEVICE"
ADB="$ANDROID_HOME/platform-tools/adb"

stage 'Enable KVM'
bash .github/ci/android-setup.sh kvm 2>&1 | tee "$LOG/kvm-setup.log"
test -r /dev/kvm
test -w /dev/kvm

stage 'Install Linux emulator dependencies'
bash .github/ci/android-setup.sh dependencies 2>&1 | tee "$LOG/linux-dependencies.log"

stage 'Update Android SDK command-line tools'
bash .github/ci/android-setup.sh sdk 2>&1 | tee "$LOG/sdk-setup.log"
SDK_MANAGER="$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager"
AVD_MANAGER="$ANDROID_HOME/cmdline-tools/latest/bin/avdmanager"
test -x "$SDK_MANAGER"
test -x "$AVD_MANAGER"

stage "Install emulator and Android $SDK_API image"
# Ignore only the expected SIGPIPE from yes when sdkmanager finishes.
(set +o pipefail; yes 2>/dev/null | "$SDK_MANAGER" --sdk_root="$ANDROID_HOME" --licenses) 2>&1 | tee "$LOG/sdk-licenses.log"
(set +o pipefail; yes 2>/dev/null | "$SDK_MANAGER" --sdk_root="$ANDROID_HOME" --install --channel=0 \
  'platform-tools' 'emulator' "platforms;android-$SDK_API" "$IMAGE") 2>&1 | tee "$LOG/sdk-install.log"
EMU="$ANDROID_HOME/emulator/emulator"
export PATH="$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/platform-tools:$ANDROID_HOME/emulator:$PATH"

stage 'Check emulator shared libraries'
QEMU="$ANDROID_HOME/emulator/qemu/linux-x86_64/qemu-system-x86_64"
test -x "$QEMU"
EMU_LIBS="$ANDROID_HOME/emulator/lib64:$ANDROID_HOME/emulator/lib64/qt/lib:$ANDROID_HOME/emulator/lib64/gles_swiftshader"
LD_LIBRARY_PATH="$EMU_LIBS${LD_LIBRARY_PATH:+:$LD_LIBRARY_PATH}" ldd "$QEMU" 2>&1 | tee "$LOG/emulator-libraries.txt"
if grep -q 'not found' "$LOG/emulator-libraries.txt"; then
  echo 'QEMU has unresolved shared libraries:' >&2
  grep 'not found' "$LOG/emulator-libraries.txt" >&2
  exit 1
fi

stage 'Check emulator and KVM acceleration'
{ "$SDK_MANAGER" --sdk_root="$ANDROID_HOME" --version; "$EMU" -version; "$ADB" version; "$EMU" -accel-check; } 2>&1 | tee "$LOG/versions.txt"

stage "Create Android $SDK_API AVD"
printf 'no\n' | "$AVD_MANAGER" create avd --force --name "$AVD" --package "$IMAGE" 2>&1 | tee "$LOG/avd-create.log"
"$AVD_MANAGER" list avd 2>&1 | tee "$LOG/avd-list.txt"
AVD_HOME="${ANDROID_AVD_HOME:-${ANDROID_USER_HOME:-$HOME/.android}/avd}"
if [[ -f "$AVD_HOME/$AVD.avd/config.ini" ]]; then
  cp "$AVD_HOME/$AVD.avd/config.ini" "$LOG/avd-config.ini"
fi

stage 'Launch emulator'
"$ADB" start-server 2>&1 | tee "$LOG/adb-server.log"
# Android 17 already requires at least 4 GB. Give Android 16 the same
# guest memory budget to reduce memory pressure on instrumentation.
MEMORY_ARGS=()
if [[ "$EXPECTED_API" == 36 ]]; then
  MEMORY_ARGS=(-memory 4096)
fi
"$EMU" -avd "$AVD" -port 5554 -cores 2 -accel on "${MEMORY_ARGS[@]}" \
  -no-window -gpu software -no-snapshot -noaudio -no-boot-anim \
  -verbose -show-kernel > "$LOG/emulator.log" 2>&1 &
EMULATOR_PID=$!
echo "Emulator PID: $EMULATOR_PID"

stage 'Wait for Android boot and package manager'
start=$SECONDS
while (( SECONDS - start < BOOT_TIMEOUT )); do
  if ! kill -0 "$EMULATOR_PID" 2>/dev/null; then
    if wait "$EMULATOR_PID"; then rc=0; else rc=$?; fi
    echo "Emulator exited before boot (exit $rc)" | tee -a "$LOG/boot-progress.log"
    if [[ "$rc" -eq 0 ]]; then rc=1; fi
    exit "$rc"
  fi
  state=$(timeout 5s "$ADB" -s "$DEVICE" get-state 2>/dev/null || true)
  boot=''
  if [[ "$state" == device ]]; then
    if [[ -z "$LOGCAT_PID" ]]; then
      "$ADB" -s "$DEVICE" logcat -b all -v threadtime > "$LOG/boot-logcat.txt" 2>&1 &
      LOGCAT_PID=$!
    fi
    boot=$(timeout 5s "$ADB" -s "$DEVICE" shell getprop sys.boot_completed 2>/dev/null | tr -d '\r\n' || true)
  fi
  printf '[%s] elapsed=%ss adb=%s sys.boot_completed=%s\n' "$(date -u +%FT%TZ)" "$((SECONDS-start))" "${state:-unavailable}" "${boot:-unset}" | tee -a "$LOG/boot-progress.log"
  if [[ "$boot" == 1 ]] && timeout 10s "$ADB" -s "$DEVICE" shell pm path android | grep '^package:' >/dev/null; then
    break
  fi
  tail -n 5 "$LOG/emulator.log" || true
  sleep 10
done
if [[ "$boot" != 1 ]] || ! timeout 10s "$ADB" -s "$DEVICE" shell pm path android | grep '^package:' >/dev/null; then
  echo 'Android boot or package manager readiness timed out.' >&2
  exit 1
fi

stage 'Verify Android version and prepare device'
api=$(timeout 10s "$ADB" -s "$DEVICE" shell getprop ro.build.version.sdk | tr -d '\r\n')
release=$(timeout 10s "$ADB" -s "$DEVICE" shell getprop ro.build.version.release | tr -d '\r\n')
printf 'Android %s / API %s\n' "$release" "$api" | tee "$LOG/android-version.txt"
if [[ "$api" != "$EXPECTED_API" ]]; then
  echo "Unexpected API level: expected $EXPECTED_API, got $api" >&2
  exit 1
fi
if [[ "$EXPECTED_API" == 36 ]]; then
  timeout 10s "$ADB" -s "$DEVICE" shell cat /proc/meminfo | tee "$LOG/guest-memory.txt"
fi
# Wake and unlock the fresh AVD before launching Wikipedia.
timeout 10s "$ADB" -s "$DEVICE" shell input keyevent KEYCODE_WAKEUP
timeout 10s "$ADB" -s "$DEVICE" shell wm dismiss-keyguard
for key in window_animation_scale transition_animation_scale animator_duration_scale; do
  timeout 10s "$ADB" -s "$DEVICE" shell settings put global "$key" 0
done

stage 'Install Appium and download Wikipedia APK'
bash .github/ci/android-setup.sh install 2>&1 | tee "$LOG/appium-install.log"
stage 'Run Android UI tests'
bash .github/ci/mobile.sh 2>&1 | tee "$LOG/mobile-tests.log"
stage 'Android UI tests completed'
