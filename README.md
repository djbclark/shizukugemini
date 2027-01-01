# shizukugemini

Android app **SystemEnforcer** (`com.systemenforcer`). It uses Shizuku to run shell commands with elevated privileges and re-applies a user-selected set of system settings on a loop.

## What it does

1. **Scan.** The Scan button lists the framework services (`cmd -l`) and binaries in `/system/bin` and `/vendor/bin` that are present, and builds a dictionary of commands for them, such as display, game, power, package, and app-ops commands. The dictionary is stored in a Room database.
2. **Choose.** The main screen lists the commands. Each entry can hold an operator-supplied value and be locked for enforcement.
3. **Enforce.** A foreground service (`EnforcementService`) runs every 5 seconds. When Shizuku is available and authorized, it re-runs each locked command that has a nonempty saved value through `sh -c` via Shizuku.
4. **Safety checks.** The loop idles when the battery is below 15% and not charging. If any thermal zone reads 50 °C or higher, it switches to power-save mode, sets the brightness to 128, and skips enforcement for that pass. It also idles when the foreground app is known and is neither `com.pubg.imobile` nor a package whose name contains "game".
5. **Controls.** The service can be started from the main screen or toggled with the **System Enforcer** Quick Settings tile, and `BootReceiver` starts it after boot.

## Requirements

1. Android 8.0 (API 26) or newer; the app targets API 34.
2. Shizuku installed, running, and authorized for the app. The app uses Shizuku API 12.1.0.
3. Usage access (`PACKAGE_USAGE_STATS`) for the foreground-app check.
4. To build: JDK 17 and Gradle 8.4 (Android Gradle Plugin 8.2.0).

## Build

```sh
gradle assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`. GitHub Actions builds it on pushes and pull requests to `main`; the "Build Debug APK" workflow also uploads it as the `debug-apk` artifact and can be started manually.

## Layout

| Path | Contents |
| --- | --- |
| `app/src/main/java/com/systemenforcer/MainActivity.java`, `MainViewModel.java`, `CommandAdapter.java` | Main screen, Shizuku status, scan and start buttons, command list |
| `app/src/main/java/com/systemenforcer/Scanners.java` | Detects available services and binaries and seeds the command dictionary |
| `app/src/main/java/com/systemenforcer/CommandDictionary.java`, `CommandDao.java`, `AppDatabase.java` | Room entity, data access, and database |
| `app/src/main/java/com/systemenforcer/EnforcementService.java` | Foreground enforcement loop and safety checks |
| `app/src/main/java/com/systemenforcer/ShizukuRunner.java` | Runs commands through Shizuku and captures output |
| `app/src/main/java/com/systemenforcer/BootReceiver.java`, `QuickSettingsService.java` | Start on boot and Quick Settings tile toggle |
| `.github/workflows/` | Build workflows |

## License

No license file is included in this repository.
