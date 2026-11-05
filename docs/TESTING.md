# Testing

This records what has been tested for each release, how, and what hasn't been tested.

## 0.1.0-alpha.1

**Device:** onn 4K Streaming Device (`wayne`), Android 14 (`UKRB.251217.001.A1`), 32-bit
`armeabi-v7a`, 2 GB RAM, Magisk 30.7, with LTvLauncher as the launcher.

**Method:** manual testing on that one device. Most tests used injected input: `sendevent` for real
kernel Home key events, and `input keyevent` for navigation. Results were checked with logcat,
`dumpsys` and screenshots. The physical remote was used on an earlier development build, and it
opened Recents and dismissed a card. The final build has not been tried with the physical remote.

This release was compared with the last pre-release build installed on the test device. The
decompiled code and resources are identical. The only differences are version numbers, the debug
line numbers shifted by the added license headers, and the release build's own signature.

### Passed

| Test | Build |
|---|---|
| Boots normally with the module installed, with the watcher running | Final |
| Recents opens after a reboot and lists tasks, with no crashes logged | Final |
| Back closes Recents with no side effects | Final |
| Stale duplicate cards are hidden after a reboot | Final |
| Double-Home over Home opens Recents, and Select switches to a running app | Previous |
| Select opens a restored app, including one Android 14 blocks (SmartTube) | Previous |
| Select release no longer reaches the launcher | Previous |
| Single Home press goes Home after the 300 ms wait | Previous |
| Thumbnail captured when leaving an app with Home | Previous |
| Double-Home over a running app keeps it behind Recents, and Select switches away | Earlier |
| Double-Home closes Recents when it's open | Earlier |
| Overlay applied, and `recents` role and all four permissions granted | Earlier |
| Dismiss with Down, then Select | Earlier (physical remote) |

"Final" is the last pre-release build. "Previous" is the build before it, which differs only in hiding
duplicate cards. "Earlier" builds predate later fixes to key handling and restored apps.

### Automated

CI runs on every push: the double-press timing tests in `tests/homewatch_test.sh`, shell linting, a
full build, and the module checks in `tests/verify_module.py`. CI can't run the app, so it doesn't
test the UI or anything on a device.

### Not tested

- Any other device, Android version, launcher, remote or 64-bit build
- The boot failure safeguard: it has never been triggered
- Long-term use, memory use or stability over time
- DRM apps: the black-frame fallback for Netflix and similar apps
- PiP, HDMI-CEC remotes, the Google TV remote app, or multiple users
- Dismissing a card since Select moved to acting on key release
