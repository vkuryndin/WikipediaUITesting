#!/usr/bin/env bash
set -euo pipefail

mkdir -p build/ci-diagnostics
export ANDROID_HOME="${ANDROID_HOME:-${ANDROID_SDK_ROOT:?Android SDK is missing}}"
ADB="$ANDROID_HOME/platform-tools/adb"
DEVICE="${ANDROID_SERIAL:-emulator-5554}"
APP=org.wikipedia

# Capture diagnostics before the emulator runner shuts the device down.
appium_pid=''
cleanup() {
  timeout 15s "$ADB" -s "$DEVICE" exec-out screencap -p > build/ci-diagnostics/final-screen.png 2>/dev/null || rm -f build/ci-diagnostics/final-screen.png
  timeout 30s "$ADB" -s "$DEVICE" logcat -d > build/ci-diagnostics/logcat.txt 2>&1 || true
  if [[ -n "$appium_pid" ]]; then
    kill "$appium_pid" 2>/dev/null || true
    wait "$appium_pid" 2>/dev/null || true
  fi
}
trap cleanup EXIT

timeout 10s "$ADB" -s "$DEVICE" shell getprop ro.build.version.sdk
timeout 10s "$ADB" -s "$DEVICE" shell input keyevent 82
timeout 180s "$ADB" -s "$DEVICE" install -g "$RUNNER_TEMP/wikipedia.apk"
timeout 15s "$ADB" -s "$DEVICE" shell pm path "$APP"
timeout 30s "$ADB" -s "$DEVICE" shell monkey -p "$APP" -c android.intent.category.LAUNCHER 1

# Complete initial setup on the fresh emulator using the actual UI.
# No application data files or private preferences are edited.
python3 - "$ADB" "$DEVICE" <<'PY'
import re
import subprocess
import sys
import time
import xml.etree.ElementTree as ET
from pathlib import Path

adb, device = sys.argv[1:]
app = 'org.wikipedia'
remote = '/sdcard/wiki-ci-window.xml'
local = Path('build/ci-diagnostics/onboarding.xml')


def command(*args, timeout=25):
    return subprocess.run([adb, '-s', device, *args], check=True,
                          capture_output=True, text=True, timeout=timeout).stdout


def tap(node):
    x1, y1, x2, y2 = map(int, re.findall(r'\d+', node.get('bounds', '')))
    command('shell', 'input', 'tap', str((x1 + x2) // 2), str((y1 + y2) // 2))


end = time.monotonic() + 180
while time.monotonic() < end:
    try:
        command('shell', 'rm', '-f', remote)
        command('shell', 'uiautomator', 'dump', remote)
        xml = command('shell', 'cat', remote)
        local.write_text(xml)
        tree = ET.fromstring(xml)
        nodes = list(tree.iter('node'))
        parents = {child: parent for parent in tree.iter() for child in parent}
    except (subprocess.SubprocessError, ET.ParseError) as error:
        print(f'Waiting for onboarding UI: {error}', flush=True)
        time.sleep(2)
        continue
    app_nodes = [node for node in nodes if node.get('package') == app]
    if any(node.get('resource-id') == app + ':id/main_nav_bar' for node in app_nodes):
        print('Wikipedia main navigation is ready.', flush=True)
        break
    # Keep the default English language and skip optional account/feature offers.
    choices = ('skip', 'not now', 'no thanks', 'get started', 'continue', 'next', 'forward', 'done')
    for choice in choices:
        node = next((node for node in app_nodes
                     if (node.get('text', '').strip().lower() == choice
                         or node.get('content-desc', '').strip().lower() == choice)
                     and node.get('enabled') == 'true'
                     and re.fullmatch(r'\[\d+,\d+\]\[\d+,\d+\]', node.get('bounds', ''))), None)
        if node is not None:
            print(f'Onboarding: {choice}', flush=True)
            # Compose may expose the label on a child of the clickable control.
            target = node
            while target.get('clickable') != 'true' and target in parents:
                target = parents[target]
            tap(target if target.get('clickable') == 'true' else node)
            break
    time.sleep(2)
else:
    raise SystemExit('Wikipedia onboarding did not reach main_nav_bar; inspect onboarding.xml and logcat.')
PY

appium --address 127.0.0.1 --port 4723 > build/ci-diagnostics/appium.log 2>&1 &
appium_pid=$!
ready=false
for attempt in {1..60}; do
  if curl --silent --fail --max-time 3 http://127.0.0.1:4723/status | jq -e '.value.ready == true' >/dev/null; then
    ready=true
    break
  fi
  kill -0 "$appium_pid" 2>/dev/null || break
  sleep 2
done
if [[ "$ready" != true ]]; then
  cat build/ci-diagnostics/appium.log
  exit 1
fi

bash gradlew --no-daemon --offline mobileTest \
  "-Dmobile.adb.path=$ADB" "-Dmobile.udid=$DEVICE" \
  "-Dmobile.device.name=$DEVICE" -Dmobile.wait.for.idle.timeout.ms=2000
