#!/bin/bash
# SPDX-License-Identifier: GPL-3.0-or-later
# Installs the built module on the connected device and reboots it. Run ./build.sh first.
set -euo pipefail
cd "$(dirname "$0")"
ZIP="$(find out -maxdepth 1 -name 'tvrecents-*.zip' | head -1)"
adb push "$ZIP" /data/local/tmp/tvrecents-module.zip
adb shell 'su -c "magisk --install-module /data/local/tmp/tvrecents-module.zip"'
adb shell 'rm -f /data/local/tmp/tvrecents-module.zip'
adb reboot
