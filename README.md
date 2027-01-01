# Murmur

A quiet Android launcher. Free software, licensed GPL-3.0-or-later.

> **Status: early development.** What works today: a home screen with the clock, a status line, your frequent apps
> and a dock of pinned apps on an arc under your thumb (with a left-hand mirror); swipe up for the app drawer (an
> icon grid) with search at the bottom (calculator, bangs such as `y cats`, apps, settings screens, web); press and
> hold any app for its menu; a settings screen (press and hold the clock, or tap "settings" in the drawer). Still
> being built: the Index and Tide drawers, day/wallpaper moods, and the swipe-down and double-tap gestures.

Murmur's design is a calm, text-first home screen with ripples radiating from the corner your thumb rests
on. See [docs/DESIGN.md](docs/DESIGN.md).

## Install

Download an APK from [Releases](../../releases). Needs Android 6.0 (API 23) or newer; see [docs/COMPATIBILITY.md](docs/COMPATIBILITY.md) for what is different on old versions.

- **Stable**: the release marked *Latest*.
- **Nightly**: the `nightly` pre-release is rebuilt on every change to `main`. Newest, least tested.

Every release has a `.sha256` file next to the APK: `sha256sum -c Murmur-v0.2.0.apk.sha256`.
All builds are signed with the same key, so nightly and stable update over each other.
[Obtainium](https://github.com/ImranR98/Obtainium) can follow this repository's releases for you.

After installing, open Murmur and choose it when Android asks which home app to use.

## Build from source

You need JDK 17 and an Android SDK with platform 36.

```bash
./gradlew assembleDebug                  # debug APK
./gradlew lintDebug testDebugUnitTest    # what CI runs
```

Release builds need a signing key: [docs/SIGNING.md](docs/SIGNING.md).
How nightly and stable releases are made: [docs/RELEASING.md](docs/RELEASING.md).

AGP 8.13.2, Kotlin 2.3.0, Gradle 8.14.3, Compose 1.11 (BOM 2026.06.00), `minSdk` 23, `compileSdk` and `targetSdk` 36.
Compose 1.12+ needs AGP 9, `compileSdk` 37 and `minSdk` 24 (it drops Android 6.0), so that upgrade is its own change.

## Layout

```
app/src/main/java/app/murmur/launcher/
  MainActivity.kt        home activity (HOME intent filter)
  MurmurViewModel.kt     owns the app list, settings and pins; MurmurState is what the UI draws from
  apps/                  installed apps across profiles: AppRepository, AppEntry, icon rendering
  system/                clock/date/battery formatting, launch/uninstall/default-home actions
  settings/              Settings, Library (pins/hidden/counts), DataStore storage
  search/                pure-Kotlin search: Calc, bangs, settings shortcuts, app ranking
  ui/theme/              design tokens: Palette, Color, Type, Theme
  ui/home/               home screen and the dock arc (DockGeometry is pure and tested)
  ui/drawer/             the app drawer: icon grid, search box, results
  ui/menu/               the press-and-hold app menu
  ui/settings/           the settings screen
  ui/Gestures.kt         tap-and-hold and vertical-swipe helpers
docs/                    DESIGN, COMPATIBILITY, RELEASING, SIGNING, PORTING (what came over from the old Shell launcher)
```

## License

Murmur is licensed under the **GNU General Public License v3.0 or later** (see [LICENSE](LICENSE)).
Source files carry an `SPDX-License-Identifier: GPL-3.0-or-later` header.

The bundled font, DM Mono, is licensed under the SIL Open Font License 1.1 ([OFL-DMMono.txt](OFL-DMMono.txt)).
