# Porting from Shell

Shell (`app.minimalshell`) is archived. Port logic, not UI. Each port gets a review and unit tests.
Shell's git log holds hard-won fixes (Android 6 compat, shortcut-host permission, keyboard inset,
uninstall permission). Read the commit history of a file before rewriting it.

| Shell file | Port as | Status / notes |
|---|---|---|
| `Calc.kt` | `search/Calc.kt` | **Done.** Faithful port plus 9 tests (precedence, right-assoc power, `%` rules, formatting, phone/date guards, deep nesting). |
| `Drawer.kt` (`buildModel`, `matchRank`) | `search/AppSearch.kt` | **Done.** `AppSearch.search()`, `.sections()`, `SearchResults.soleApp`. Blank/space-only queries are now "no query" (Shell matched every multi-word app on a lone space). |
| `SearchExtras.kt` | `search/Bangs.kt`, `search/SettingsShortcuts.kt` | **Done.** Web engines renamed `WebEngine(s)` to avoid clashing with app search. Settings actions are plain strings (verified equal to `Settings.ACTION_*` on API 34). User-defined bangs (Pro) still to do. |
| `AppRepository.kt`, `AppEntry.kt` | `apps/` | **Done.** Now lists every profile (work, Private Space), refreshes only the packages that changed, runs Binder calls off the main thread, and launches/opens info/starts shortcuts in the entry's own profile. Compile-checked against the API 36 `android.jar`; the pure parts (`appKey`, `mergePackage`) are unit-tested. **Needs a device test**: work profile, Private Space lock/unlock. |
| `Actions.kt` | `system/Actions.kt` | **Partly.** Launch, app info and shortcuts now live in `AppRepository`. Still to port: notification shade, default-home request, clock fallbacks, uninstall, launch animation. |
| `ShellAccessibilityService.kt` | `system/MurmurAccessibilityService.kt` | Lock + shade only. Needs the onboarding disclosure (Play policy). |
| `SystemInfo.kt`, `DrawerState.kt` | `system/`, `ui/drawer/` | Battery/time readers; drag physics. |
| `SettingsStore.kt` | **do not port** | Replace with one immutable `Settings` object + one `update { copy() }`. New app, so no migration needed. |
| `Ui.kt`, `Tide.kt`, `Home.kt`, `Settings.kt`, `Shell.kt` | **rewrite** | New design system. |

## Known gaps to decide later

- Private Space and work-profile behaviour is unverified on a real device (it compiles; broadcasts are guarded by API level).
- Entries are keyed by profile serial number, which differs between devices, so pins/hidden state for work apps won't survive a restore onto a new phone. Personal-profile keys are portable.
- Non-Latin app labels (Arabic, Urdu, CJK) all sort under `#`. Needs a section strategy per script.
- `Calc` treats `100-2000` as a phone-number-like string, not a subtraction. Kept from Shell on purpose.
