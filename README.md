# Zafira Home

A minimal home screen for an Android car head unit. I made it for the Android stereo in my Opel Zafira. Dark background, date, a large 24-hour clock and four app shortcuts. Kotlin with native views, no services and no extra permissions.

![Home screen on a 1024 × 600 emulator](docs/screenshot.png)

## Install

Download `zafira-home.apk` from the [latest release](https://github.com/tino-q/zafira-home/releases/latest). Android 8 or later.

1. Install the APK with the head unit's file manager.
2. Open **Zafira Home**.
3. Tap each **Choose app** to assign an app.
4. In **Settings → Choose home screen**, select **Zafira Home**.

Long-press a shortcut to change or remove it. **Apps** lists every app Android lets a launcher open. **Settings → Android settings** opens the system settings.

To go back to the previous launcher, select it again in Android's home screen settings.

## Head unit apps

Some head unit firmwares publish their own menu entries (such as a car info screen) with the category `android.intent.category.MYLAUNCHER` instead of the standard `LAUNCHER`. Zafira Home lists both, so you can pin those entries too. On the UI02 firmware I tested, Car Info is `com.ts.MainUI/com.ts.can.CanMainActivity`.

## Build

Needs JDK 17 and the Android SDK with `platforms;android-35` and `build-tools;35.0.0`.

```sh
./build.sh    # builds dist/zafira-home.apk
```

`build.sh` uses `JAVA_HOME` and `ANDROID_HOME` (default `~/Library/Android/sdk`). You can also open the project in Android Studio.

The APK is signed with your local debug key (`~/.android/debug.keystore`). Keep that key to install updates without uninstalling, which would lose your saved shortcuts.

## Compatibility

Landscape, designed for 1024 × 600. It does not replace firmware and does not control CAN, radio or CarPlay. It only opens the apps that are already installed.

The system status or navigation bar can stay visible. What the physical Home button does depends on the firmware.

## License

MIT. See [LICENSE](LICENSE).
