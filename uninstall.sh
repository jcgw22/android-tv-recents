#!/bin/bash
# SPDX-License-Identifier: GPL-3.0-or-later
# Marks the module for removal; Magisk deletes it on the reboot that follows.
set -euo pipefail
adb shell 'su -c "touch /data/adb/modules/tvrecents/remove"'
adb reboot
