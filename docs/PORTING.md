# Porting from Shell

Shell (`app.minimalshell`) is archived. Port logic, not UI. Each port gets a review and unit tests.
Shell's git log holds hard-won fixes (Android 6 compat, shortcut-host permission, keyboard inset,
uninstall permission). Read the commit history of a file before rewriting it.

| Shell file | Port as | Notes |
|---|---|---|
| `Calc.kt` | `search/Calc.kt` | Pure function. Add tests first (precedence, parens, `%`, divide by zero). |
| `Drawer.kt` (`buildModel`, `matchRank`) | `search/SearchEngine.kt` | Extract out of the composable so it is testable. |
| `SearchExtras.kt` | `search/` | Settings shortcuts, bangs. Make bangs user-definable (Pro). |
| `AppRepository.kt` | `apps/AppRepository.kt` | Add work profile / Private Space (key must include the UserHandle). Diff by package instead of re-rendering every icon. |
| `Actions.kt` | `system/Actions.kt` | Launch animation, shade, default-home request, clock fallbacks. |
| `ShellAccessibilityService.kt` | `system/MurmurAccessibilityService.kt` | Lock + shade only. Needs the onboarding disclosure (Play policy). |
| `SystemInfo.kt`, `DrawerState.kt` | `system/`, `ui/drawer/` | Battery/time readers; drag physics. |
| `SettingsStore.kt` | **do not port** | Replace with one immutable `Settings` object + one `update { copy() }`. New app, so no migration needed. |
| `Ui.kt`, `Tide.kt`, `Home.kt`, `Settings.kt`, `Shell.kt` | **rewrite** | New design system. |
