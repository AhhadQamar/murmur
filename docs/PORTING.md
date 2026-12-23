# Porting from Shell

Shell (`app.minimalshell`) is archived. Port logic, not UI. Each port gets a review and unit tests.
Shell's git log holds hard-won fixes (Android 6 compat, shortcut-host permission, keyboard inset,
uninstall permission). Read the commit history of a file before rewriting it.

| Shell file | Port as | Status / notes |
|---|---|---|
| `Calc.kt` | `search/Calc.kt` | **Done.** Faithful port plus 9 tests (precedence, right-assoc power, `%` rules, formatting, phone/date guards, deep nesting). |
| `Drawer.kt` (`buildModel`, `matchRank`) | `search/AppSearch.kt` | **Done.** `AppSearch.search()`, `.sections()`, `SearchResults.soleApp`. Blank/space-only queries are now "no query" (Shell matched every multi-word app on a lone space). |
| `SearchExtras.kt` | `search/Bangs.kt`, `search/SettingsShortcuts.kt` | **Done.** Web engines renamed `WebEngine(s)` to avoid clashing with app search. Settings actions are plain strings (verified equal to `Settings.ACTION_*` on API 34). User-defined bangs (Pro) still to do. |
| `AppRepository.kt` | `apps/AppRepository.kt` | Add work profile / Private Space (key must include the UserHandle). Diff by package instead of re-rendering every icon. |
| `Actions.kt` | `system/Actions.kt` | Launch animation, shade, default-home request, clock fallbacks. |
| `ShellAccessibilityService.kt` | `system/MurmurAccessibilityService.kt` | Lock + shade only. Needs the onboarding disclosure (Play policy). |
| `SystemInfo.kt`, `DrawerState.kt` | `system/`, `ui/drawer/` | Battery/time readers; drag physics. |
| `SettingsStore.kt` | **do not port** | Replace with one immutable `Settings` object + one `update { copy() }`. New app, so no migration needed. |
| `Ui.kt`, `Tide.kt`, `Home.kt`, `Settings.kt`, `Shell.kt` | **rewrite** | New design system. |

## Known gaps to decide later

- Non-Latin app labels (Arabic, Urdu, CJK) all sort under `#`. Needs a section strategy per script.
- `Calc` treats `100-2000` as a phone-number-like string, not a subtraction. Kept from Shell on purpose.
