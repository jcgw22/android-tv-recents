#!/system/bin/sh
# SPDX-License-Identifier: GPL-3.0-or-later
MODDIR=${0%/*}
until [ "$(getprop sys.boot_completed)" = "1" ]; do sleep 2; done
rm -f "$MODDIR/bootcount"
while true; do
    getevent -lqt 2>/dev/null | awk -f "$MODDIR/homewatch.awk"
    sleep 2
done
