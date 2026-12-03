# AppGuard 2.0.0 — rebuilt properly

The old folder contained **only APKs, no source code**. This project is a
clean rebuild of AppGuard (`dev.jackson4rocks.appguard`) with the same
intended features, actually working end to end.

## Install

- Release (signed, 1.9 MB): `../AppGuard-v2.0.0-release.apk`
- Debug: `../AppGuard-v2.0.0-debug.apk`

```bash
adb install AppGuard-v2.0.0-release.apk
```

> Note: this release is signed with a local dev keystore in
> `keystore/appguard.keystore` (password `appguard`). Replace it with your
> own before publishing. If you previously installed the old AppGuard,
> uninstall it first — the signature differs.

## How to use

1. Open AppGuard → create a PIN (4–12 digits, confirmed).
2. **Apps** tab → search and toggle the apps to protect.
3. Open **Security** and grant both **Usage access** and **Display over
   other apps**. These Android permissions let AppGuard detect protected
   apps and show its lock screen.
4. Open a protected app → AppGuard locks it. Unlock with your PIN or
   biometrics (enable biometrics in **Security**).
5. Choose relock timing, screen-off behavior, and accent color in **More**.
6. Back press on the lock screen goes to the home screen — it never
   dismisses the lock into the protected app.

## Features

- PIN setup / change, salted PBKDF2-HMAC-SHA256 verifier (never plain text), constant-time verify
- Biometric unlock (fingerprint/face) with PIN fallback, gracefully
  disabled when hardware isn't available
- Usage-access foreground monitoring and an Android overlay lock screen,
  with configurable relock timing (Immediately / 5 or 30 seconds / 1, 5,
  15, or 30 minutes / screen off)
- Lock on screen off (optional)
- Brute-force protection: 5 wrong PINs → 30 s lockout
- Dashboard: Home protection status, searchable Apps list, Security, and More settings
- Fully offline — **no INTERNET permission**, PIN/preferences excluded
  from cloud backup
- **Material 3 dark UI**: mint-accent surfaces, bottom navigation, app
  cards and filter chips, themed PIN keypad, and seven selectable accent colors
- **Icon**: M3 adaptive icon — emerald `#006A4E` background, white shield
  with emerald lock + keyhole, plus a monochrome themed-icon layer

## Bugs fixed vs. the old APKs

| Old behaviour | Fix |
|---|---|
| Startup/compose crashes with no recovery | Guarded loading state + friendly error screen |
| Lock screen re-appeared instantly after unlock (overlay loop) | Per-app unlock timestamp + configurable grace period |
| Permission status cached forever | Usage-access and overlay status re-checked on every resume |
| Biometric prompt crashed without hardware | `BiometricManager.canAuthenticate` check first |
| Settings and protected-app state drifted | Persisted settings with synchronized protected-app lists |
| App list blocked UI / crashed on bad packages | Loaded on IO dispatcher, bad packages skipped, sorted A–Z |
| Back button bypassed the lock | Back goes home, lock persists |
| PIN handling (plain/weak) | Random salt + PBKDF2-HMAC-SHA256, min length, confirmation |
| Unlocked apps re-locked at the wrong time | Per-app session state applies immediate, timeout, and screen-off policies |

## Build

Requires JDK 17+, Android SDK (platform 34). SDK path is in
`local.properties` — update it to your machine.

```bash
./gradlew assembleRelease   # signed release APK (needs keystore/appguard.keystore)
./gradlew assembleDebug
./gradlew testDebugUnitTest # PinStore tests
```

Stack: Kotlin, Android Gradle Plugin, Gradle 9.7, Compose BOM 2024.10,
minSdk 26 / compileSdk 34 / targetSdk 34.

## Project layout

```
app/src/main/java/dev/jackson4rocks/appguard/
├── MainActivity.kt                  # setup gate + Home/Apps/Settings navigation
├── LockActivity.kt                  # full-screen lock activity
├── AppLockMonitorService.kt         # UsageStats foreground watcher
├── OverlayService.kt                # lock screen overlay
├── data/
│   ├── AppPreferences.kt            # DataStore settings
│   ├── PinStore.kt                  # salted PIN hashing
│   ├── InstalledApps.kt             # launcher app loading
│   └── BiometricSupport.kt          # safe biometric prompt
└── ui/
    ├── theme/Theme.kt
    └── screens/                     # Setup, Home, Apps, Settings, Lock, PinPad
```
