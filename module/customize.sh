#!/system/bin/sh
# SPDX-License-Identifier: GPL-3.0-or-later
# The Guide overlay replaces the whole global key table, so only the device it was copied from
# can use it. Anywhere else it would remove that device's own button mappings.
if [ "$(getprop ro.product.device)" != "wayne" ]; then
    rm -f "$MODPATH/system/product/overlay/TvRecentsGuideOverlay.apk"
    ui_print "- Guide button mapping skipped: not an onn wayne"
fi
