# Porting from Shell

Shell (`app.minimalshell`) is archived. Port logic, not UI. Each port gets a review and unit tests.
Shell's git log holds hard-won fixes (Android 6 compat, shortcut-host permission, keyboard inset,
uninstall permission). Read the commit history of a file before rewriting it.

| Shell file | Port as | Status / notes |
|---|---|---|
| `Calc.kt` | `search/Calc.kt` | **Done.** Faithful port plus 9 tests (precedence, right-assoc power, `%` rules, formatting, phone/date guards, deep nesting). |
| `Drawer.kt` (`buildModel`, `matchRank`) | `search/AppSearch.kt` | **Done.** `AppSearch.search()`, `.sections()`, `SearchResults.soleApp`. Blank/space-only queries are now "no query" (Shell matched every multi-word app on a lone space). |
| `SearchExtras.kt` | `search/Bangs.kt`, `search/SettingsShortcuts.kt` | **Done.** Web engines renamed `WebEngine(s)` to avoid clashing with app search. Settings actions are plain strings (verified equal to `Settings.ACTION_*` on API 34). User-defined bangs still to do. |
| `AppRepository.kt`, `AppEntry.kt` | `apps/` | **Done.** Now lists every profile (work, Private Space), refreshes only the packages that changed, runs Binder calls off the main thread, and launches/opens info/starts shortcuts in the entry's own profile. Compile-checked against the API 36 `android.jar`; the pure parts (`appKey`, `mergePackage`) are unit-tested. **Needs a device test**: work profile, Private Space lock/unlock. |
| `Actions.kt` | `system/Actions.kt`, `system/ClockApps.kt` | **Done, except the notification shade** (comes with the gesture/accessibility step, where its accessibility-service half lives). Launch animation, uninstall (work-profile aware, needs `REQUEST_DELETE_PACKAGES` on Android 9+), default-home request, open URL/settings, clipboard. Every function returns `Boolean` instead of toasting; the ViewModel turns a failure into a `UiEvent`. Clock-app lookup is pure and tested. |
| `ShellAccessibilityService.kt` | `system/MurmurAccessibilityService.kt` | Lock + shade only. Needs the onboarding disclosure (Play policy). |
| `SystemInfo.kt` | `system/SystemInfo.kt`, `system/TimeFormat.kt`, `system/RememberSystemSnapshot.kt` | **Done: clock, date, battery, next alarm.** Rewritten without `java.time` (Android 6). The clock now follows the phone's 12/24-hour setting. Refreshes on Android's minute tick, and only while the screen is started. Formatting is pure and tested, including time zones and day boundaries. **Not yet:** wallpaper accent colours (Android 8.1+), the day-fraction/week-number extras (not in the Signal design). |
| `DrawerState.kt` | `ui/drawer/` | Drag physics, with the real drawer. |
| `SettingsStore.kt`, `ShellViewModel.kt` | `settings/`, `MurmurViewModel.kt`, `MurmurState.kt` | **Done, redesigned.** One immutable `Settings` object (add a setting = one field + two lines), `Library` for pins/hidden/launch counts, atomic DataStore updates, one `StateFlow<MurmurState>`. Pure logic (`Settings`, `Library`, `Codec`) has 23 tests. No migration from Shell's SharedPreferences: this is a new app. |
| `Drawer.kt` (UI half), `Home.kt`, `Settings.kt` | `ui/drawer/`, `ui/home/`, `ui/settings/` | **Rewritten.** Grid drawer with search and the press-and-hold menu; home with the dock arc and left-hand mirror; a settings screen for every setting that has an effect. To do: Index and Tide drawers, moods. |
| `Ui.kt`, `Tide.kt`, `Shell.kt` | **rewrite** | New design system. `Tide` is the basis of the Tide drawer (still to do). |

## Decisions that differ from Shell

- **No automatic pruning of pins/hidden/counts.** Shell deleted entries for apps that disappeared from the list. Android
  can't tell "uninstalled" from "hidden by the phone maker", "SD card unmounted" or "work profile paused" without the
  `QUERY_ALL_PACKAGES` permission, so pruning could silently wipe a user's pins. Murmur keeps them and filters at display
  time; stale pins don't count against the dock limit, and a reinstalled app gets its pin back. `Library.forget()` exists
  for when we *know* an app is gone (an uninstall started from Murmur).
- **Updates are transactions.** Each change reads, transforms and writes inside one DataStore edit. Shell wrote values it
  had captured earlier, which could overwrite a newer change.
- **Settings that did not survive the redesign:** `shellBackdrop`, `drawerPage` (the one-page wall was rejected),
  `livingMotion`. `moodFollowsDay` became `Mood`. New: `dockSlots`, `mirrorLayout`, `drawerStyle`.

## Known gaps to decide later

- Private Space and work-profile behaviour is unverified on a real device (it compiles; broadcasts are guarded by API level).
- Entries are keyed by profile serial number, which differs between devices, so pins/hidden state for work apps won't survive a restore onto a new phone. Personal-profile keys are portable.
- Non-Latin app labels (Arabic, Urdu, CJK) all sort under `#`. Needs a section strategy per script.
- `Calc` treats `100-2000` as a phone-number-like string, not a subtraction. Kept from Shell on purpose.
