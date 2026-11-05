#!/bin/bash
# SPDX-License-Identifier: GPL-3.0-or-later
# Runs homewatch.awk against simulated getevent output, with its commands replaced by labels.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
WATCHER="$(mktemp)"
trap 'rm -f "$WATCHER"' EXIT
sed -e 's/system("cmd activity start-activity[^"]*")/print "OPEN"/' \
    -e 's/system("cmd activity broadcast[^"]*")/print "CAPTURE"/' \
    "$ROOT/module/homewatch.awk" > "$WATCHER"

failures=0

event() {
    printf '[%14.6f] /dev/input/event1: EV_KEY       %-20s %s\n' "$1" "${3:-KEY_HOMEPAGE}" "$2"
}

check() {
    local name="$1" expected="$2" actual
    actual="$(awk -f "$WATCHER" | tr '\n' ' ' | sed 's/ $//')"
    if [ "$actual" = "$expected" ]; then
        echo "ok: $name"
    else
        echo "FAILED: $name: expected '$expected', got '$actual'"
        failures=$((failures + 1))
    fi
}

{ event 100.0 DOWN; event 100.1 UP; event 100.3 DOWN; event 100.4 UP; } |
    check "double press opens Recents" "CAPTURE OPEN"
{ event 100.0 DOWN; event 100.1 UP; event 100.6 DOWN; event 100.7 UP; } |
    check "two slow presses stay separate" "CAPTURE CAPTURE"
{ event 100.0 DOWN; event 100.8 UP; event 100.9 DOWN; event 101.0 UP; } |
    check "long press does not start a double press" "CAPTURE CAPTURE"
{ event 100.0 DOWN; event 100.1 UP; event 100.2 DOWN; event 100.3 UP; event 100.4 DOWN; event 100.5 UP; } |
    check "third press starts over" "CAPTURE OPEN CAPTURE"
{ event 100.0 DOWN; event 100.1 UP; event 100.15 DOWN KEY_BACK; event 100.2 DOWN; event 100.3 UP; } |
    check "other keys are ignored" "CAPTURE OPEN"
{ event 100.0 DOWN KEY_HOME; event 100.1 UP KEY_HOME; } |
    check "KEY_HOME is not the Home button" ""

exit "$failures"
