#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-or-later
"""Checks a built module zip. Usage: verify_module.py out/tvrecents-<version>.zip"""
import io
import re
import struct
import sys
import xml.etree.ElementTree as ET
import zipfile

REQUIRED = [
    "module.prop", "post-fs-data.sh", "service.sh", "homewatch.awk", "LICENSE", "NOTICE",
    "META-INF/com/google/android/update-binary",
    "META-INF/com/google/android/updater-script",
    "system/priv-app/TvRecents/TvRecents.apk",
    "system/product/overlay/TvRecentsFrameworkOverlay.apk",
    "system/product/overlay/TvRecentsGuideOverlay.apk",
    "customize.sh",
    "system/etc/permissions/privapp-permissions-tvrecents.xml",
    "system/etc/sysconfig/tvrecents-hiddenapi.xml",
]
# A privileged permission missing from the allowlist stops the device booting when
# ro.control_privapp_permissions=enforce, so this list must match the allowlist exactly.
PRIVILEGED = {"android.permission.REAL_GET_TASKS", "android.permission.START_TASKS_FROM_RECENTS"}
FORBIDDEN = re.compile(r"\.(p12|jks|keystore)$")


def check_apk(data, name, needs_dex):
    apk = zipfile.ZipFile(io.BytesIO(data))
    names = set(apk.namelist())
    assert "AndroidManifest.xml" in names, f"{name}: no manifest"
    assert any(n.endswith(".RSA") for n in names), f"{name}: not signed"
    assert not needs_dex or "classes.dex" in names, f"{name}: no classes.dex"
    info = apk.getinfo("resources.arsc")
    assert info.compress_type == zipfile.ZIP_STORED, f"{name}: resources.arsc is compressed"
    name_len, extra_len = struct.unpack("<HH", data[info.header_offset + 26:info.header_offset + 30])
    offset = info.header_offset + 30 + name_len + extra_len
    assert offset % 4 == 0, f"{name}: resources.arsc is not aligned"


def main():
    module = zipfile.ZipFile(sys.argv[1])
    names = set(module.namelist())
    for required in REQUIRED:
        assert required in names, f"missing {required}"
    bad = [n for n in names if FORBIDDEN.search(n)]
    assert not bad, f"signing key in module: {bad}"

    prop = dict(line.split("=", 1) for line in module.read("module.prop").decode().splitlines())
    assert prop["id"] == "tvrecents", "wrong module id"
    assert prop["versionCode"].isdigit(), "versionCode must be a number"

    root = ET.fromstring(module.read("system/etc/permissions/privapp-permissions-tvrecents.xml"))
    allowed = {p.get("name") for p in root.iter("permission")}
    assert allowed == PRIVILEGED, f"privapp allowlist is {allowed}"

    check_apk(module.read("system/priv-app/TvRecents/TvRecents.apk"), "app", True)
    check_apk(module.read("system/product/overlay/TvRecentsFrameworkOverlay.apk"), "overlay", False)
    check_apk(module.read("system/product/overlay/TvRecentsGuideOverlay.apk"), "guide overlay", False)
    print(f"ok: {sys.argv[1]} ({prop['version']})")


if __name__ == "__main__":
    main()
