#!/system/bin/sh
# SPDX-License-Identifier: GPL-3.0-or-later
# Boot guard. Wireless ADB needs a booted system, so a bad build could not be removed remotely.
# service.sh resets the counter once boot finishes; three boots that never get there disable us.
MODDIR=${0%/*}

# Magisk serves the app folder with a 1970 date, so the system always treats its cached parse as
# current. Upgrades would keep the old manifest and never register new components.
rm -f /data/system/package_cache/*/TvRecents-*

COUNT=$(cat "$MODDIR/bootcount" 2>/dev/null)
COUNT=$((${COUNT:-0} + 1))
if [ "$COUNT" -ge 3 ]; then
    touch "$MODDIR/disable"
    rm -f "$MODDIR/bootcount"
else
    echo "$COUNT" > "$MODDIR/bootcount"
fi
