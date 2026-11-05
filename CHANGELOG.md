# Changelog

## 0.1.0-alpha.2

### Added

- The Guide button (HID usage `0x0C008D`) opens and closes Recents on the onn `wayne`

### Fixed

- Upgrades kept the manifest from the first install, so new components never registered and the
  system reported the old version

### Changed

- The module now installs a second framework overlay, on the onn `wayne` only
- Thumbnails are also captured when Guide opens Recents

## 0.1.0-alpha.1

First public release.

- Recent apps screen based on AOSP's TV Recents, opened by double-pressing Home
- Switch between apps and dismiss them
- Thumbnails captured when you leave an app with Home
- Magisk module with a boot failure safeguard
