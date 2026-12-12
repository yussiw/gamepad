# GamepadOverlay

GamepadOverlay is an open-source Android application that displays virtual on-screen gamepad controls over other apps and games.

The project is built for Android and integrates with [Shizuku](https://github.com/RikkaApps/Shizuku).

> **Development status:** The project is under development. Features and compatibility may change. GamepadOverlay is not currently listed on F-Droid.

## Requirements

- Android 7.0 (API 24) or newer.
- Shizuku installed and configured.
- Permission to display over other apps.

Some games may block overlays or behave differently depending on the Android version and device.

## Installation

1. Open the [GitHub Releases](https://github.com/yussiw/gamepad/releases) page.
2. Download the APK from the release you want.
3. Install the APK on your Android device.
4. Install and configure Shizuku if it is not already available.
5. Open GamepadOverlay and follow the permission prompts shown by Android and the app.

Only download APKs from releases published by this repository.

## Building from source

### Build requirements

- JDK 17
- Android SDK with Android SDK Platform 34
- Gradle 8.7

### Build a debug APK

From the repository root, run:

```bash
gradle assembleDebug
```

The APK is generated at:

```
app/build/outputs/apk/debug/app-debug.apk
```

The project uses the following Shizuku dependencies:

- `dev.rikka.shizuku:api:13.1.5`
- `dev.rikka.shizuku:provider:13.1.5`

## Permissions and integration

GamepadOverlay uses Android's overlay capability to display controls above other apps. It also integrates with Shizuku for privileged operations supported by the app.

Grant only the permissions requested by Android and that you understand.

## License

GamepadOverlay is licensed under the **GNU General Public License v3.0**. See [LICENSE](LICENSE) for the complete license text.

## Source code

- Repository: https://github.com/yussiw/gamepad
- Releases: https://github.com/yussiw/gamepad/releases

