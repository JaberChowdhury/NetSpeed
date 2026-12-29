# NetSpeed Indicator

Android network-speed indicator: current speed in the status bar and notification.

- **UI:** Kotlin + Jetpack Compose, Material 3 dynamic color (Material You), spring animations
- **Core:** Rust (`rust-core/`, zero dependencies) via JNI — speed maths and formatting
- **Formats:** stacked (`3.20` over `kB/s`) or inline (`3.20 kB/s`), your choice
- Total / download / upload icon, bytes or bits, daily mobile + Wi-Fi usage,
  compact or expanded notification, start on boot, battery-optimisation helper
- Usage history graph (24h / 7 days, 30 days kept), per-app usage (24h),
  monthly data-cap alert, CSV export, home-screen widget
- Ping + IP info tools, session stats (down/up/peak)
- Material seed-color generator: presets + custom hue, or wallpaper colors

## Build
```sh
./build.sh   # Rust arm64 .so + assembleDebug -> app/build/outputs/apk/debug/
```
Requires JDK 17+, Android SDK 35 + NDK, Rust `aarch64-linux-android` target.
