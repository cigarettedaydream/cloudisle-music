# Third-party notices

## DiPlay-CN — ADB protocol client

- Project: https://github.com/serein-morii/DiPlay-CN
- Files adapted: `app/src/main/java/com/cloudisle/music/adb/AdbPacket.kt`, `AdbKeys.kt`, `LocalAdb.kt`
- Source revision: `e14e5732f4e2ac81e8c032e372493c6452e55b7a`
- License: GNU General Public License v3.0 (see `LICENSE` in this repository)
- Changes: package rename, CloudIsle ADB key name, Base64 helper replaced with Android's Base64, and integration with BydLightController.

The ambient-light implementation approach and the ADB worker design were also informed by the DiPlay-CN documentation `docs/BYD_AMBIENT_LIGHTING.md`.

Because these GPL-3.0 files are distributed with CloudIsle Music, the combined work is distributed under GPL-3.0. The original CloudIsle Music code remains available under its MIT license in `LICENSE-MIT`.

This project is not affiliated with or endorsed by DiPlay-CN.
