# Murmur

A quiet Android launcher. Package: `app.murmur.launcher`.

## Requirements

- JDK 17
- Android SDK with platform 36 (Android Studio installs it)

## Build

```bash
./gradlew assembleDebug            # debug APK
./gradlew lintDebug testDebugUnitTest
./gradlew bundleRelease            # needs signing, see docs/SIGNING.md
```

## Toolchain

AGP 8.13.2, Kotlin 2.3.0, Gradle 8.14.3, Compose BOM 2026.06.00 (Compose 1.11), `compileSdk`/`targetSdk` 36,
`minSdk` 26. Google Play requires `targetSdk` 36 for new apps and updates.
Compose 1.12+ needs AGP 9 and `compileSdk 37`: upgrade deliberately, in its own change.

## Layout

```
app/src/main/java/app/murmur/launcher/
  MainActivity.kt        home activity (HOME intent filter)
  ui/theme/              design tokens: Palette, Color, Type, Theme
  ui/home/               home screen (skeleton)
  apps/                  installed apps across profiles: AppRepository, AppEntry, icon rendering
  search/                pure-Kotlin search engine: Calc, bangs, settings shortcuts, app ranking
docs/                    SIGNING, DESIGN, PORTING
```

## Licence

Not decided yet. Until a LICENSE file exists, all rights are reserved.
Decide open-core vs closed before the repository goes public.
