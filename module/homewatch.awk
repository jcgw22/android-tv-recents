# SPDX-License-Identifier: GPL-3.0-or-later
# Watches evdev for KEY_HOMEPAGE (Android HOME) without consuming it.
# Android's own double-tap handling still swallows the second press and delays Home by the same
# window, so this only has to mirror its timing (ViewConfiguration double tap timeout, 300ms).
# First press: capture a thumbnail while the app is still on screen. Double press: open Recents.
BEGIN { WINDOW = 0.30; LONG_PRESS = 0.50; lastUp = -1; downAt = -1 }
/EV_KEY/ && /KEY_HOMEPAGE/ {
    if (!match($0, /[0-9]+\.[0-9]+/)) next
    t = substr($0, RSTART, RLENGTH) + 0
    if ($0 ~ /DOWN/) {
        downAt = t
        if (lastUp >= 0 && t - lastUp <= WINDOW) {
            fired = 1
            lastUp = -1
            system("cmd activity start-activity -n dev.tvrecents/.RecentsActivity >/dev/null 2>&1 &")
        } else {
            fired = 0
            system("cmd activity broadcast -n dev.tvrecents/.CaptureReceiver >/dev/null 2>&1 &")
        }
    } else if ($0 ~ /UP/) {
        lastUp = (!fired && t - downAt < LONG_PRESS) ? t : -1
    }
}
