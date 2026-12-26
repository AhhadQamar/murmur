# Android version support

Murmur runs on **Android 6.0 (API 23) and newer**, and targets Android 16 (API 36).

## Why 23 is the floor

Compose's own minimum is API 23 for the 1.10/1.11 line we use. **Compose 1.12 raised it to API 24**, so
upgrading Compose past 1.11 drops Android 6.0. Do that on purpose, and say so in the release notes.

## What is different on old Android

| Android | What you get differently |
|---|---|
| 6.0 – 7.1 (23–25) | A plain rounded-square icon instead of the adaptive/themed one (adaptive icons are Android 8+). App icons are held as ordinary bitmaps instead of GPU-only ones, which uses more memory. |
| 6.0 – 7.0 (23–24) | No app shortcuts in the long-press menu (Android 7.1+). |
| 6.0 (23) | A work profile that is paused or unlocked isn't announced to us, and suspended apps aren't refreshed (both Android 7.0+). Everything else about work profiles works. |
| 6.0 – 8.x (23–27) | No double-tap-to-lock gesture: Android only lets an accessibility service lock the screen from Android 9. Notification-shade gestures work everywhere. |
| 6.0 – 8.0 (23–26) | No accent colour taken from the wallpaper (Android 8.1+). |

## Rules for code

- Don't use `java.time`, `java.util.stream`, `Optional`, `Map.getOrDefault`/`merge` or other Java 8+ library
  APIs. Use `java.util.Calendar`/`SimpleDateFormat` and Kotlin's own collection functions.
  (Kotlin lambdas and things like `Integer.hashCode(int)` are fine: the build rewrites those for old Android.)
- Anything newer than API 23 goes behind `Build.VERSION.SDK_INT`, or in a function annotated
  `@RequiresApi`, with a fallback. Android lint's `NewApi` check runs in CI and fails the build if one slips by.
- Keep an `mipmap-anydpi` (plain) icon next to the adaptive one in `mipmap-anydpi-v26`.

## Testing

Unit tests run on the JVM and say nothing about old devices. Before a release, run the app on an
API 23 and an API 25 emulator (Android Studio → Device Manager) and check: the home screen draws, apps list,
launching works, pins persist.
