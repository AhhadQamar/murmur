# Design: "Signal"

Canvas with all boards: https://claude.ai/artifact/WG9NRT3ADctAqKbJLYMArB

Murmur is a quiet launcher. The mark is a lowercase **m** made of two arches (also read as
sound waves) with a signal dot. Ripple rings radiate from the bottom-right, where the thumb is.

## Tokens (`ui/theme/Palette.kt`)

| Token | Hex | Use |
|---|---|---|
| ink | `#0A0B0A` | app background |
| surface | `#111411` | cards, search pill |
| raised | `#181C19` | tiles, icon wells |
| line | `#232A25` | hairlines, rings (decorative only) |
| text | `#E6EDE8` | primary text |
| muted | `#8E9A93` | secondary text |
| signal | `#7CF0C0` | the one accent |

Type: DM Mono 400/500 (OFL, see `OFL-DMMono.txt`). Clock 76, title 22, body 16, caption 12.

## Rules

1. Nothing under **12sp**. Text colours must pass WCAG AA on every surface; `PaletteContrastTest` enforces it.
2. One accent colour at a time. The default is signal (mint); the user can pick from four more. Every choice is on a closed list and `AccentsTest` checks each one reaches 4.5:1 contrast on every surface. Everything else is neutral.
3. Left/right-handed layout (a mirrored dock arc) is a normal setting, not an afterthought.
4. Touch targets are at least 44dp.

## Decisions

- Default drawer: **Grid** (icon grid, search pill at the bottom).
- Alternate drawers, chosen in settings: **Index** (alphabetical text list with a scrub rail) and
  **Tide** (right-aligned list, largest nearest the thumb).
- The "type wall" drawer was rejected.
- The canvas's Settings board still shows a "Pro" card and a pearl colour. Murmur is free software with no paid tier, so ignore both.
- The onboarding accessibility disclosure copy must match what the service really does. Re-check
  it against the code before every release.

## Backup

Settings live in `datastore/` and are included in Android's backup and device transfer (see `res/xml/*rules.xml`).

## Drawer and search behaviour

- **Open:** swipe up on home, or tap "swipe up for all apps". **Close:** Back, the Home button, or swipe down on the
  drawer's header. Launching anything closes it, so coming back shows home, not a half-finished search.
- **Search sits at the bottom**, where the thumb is. Results appear in this order, and Enter does the first one:
  calculation (copies the answer), bang (`y cats` searches YouTube), apps, settings screens, then web search.
- **Press and hold** an app, anywhere it appears, for its menu: shortcuts (Android 7.1+), open, app info, pin,
  hide, uninstall. A scrolling list would swallow the swipe-up, so the home screen's lists never scroll.

## The dock

- Pinned apps sit on a quarter-circle arc around the bottom corner under the thumb (the bottom-right, or
  bottom-left in the mirrored layout), at least 44dp each with a 4dp gap. The radius is 128dp and widens when six slots
  would otherwise make neighbours touch.
- Pins fill consecutive slots, centred on the arc, the first pin at the bottom end. Fewer pins than slots leave the
  arc's ends empty rather than bunching up.
- Mirroring is not a second layout: positions are measured from the edge the dock is anchored to, so anchoring to
  the other edge flips it. The "swipe up for apps" hint moves to the opposite side so the two never meet.
- Tap opens, press and hold opens the menu, exactly as everywhere else.

## Settings

Only settings that do something are shown. Mood and drawer style exist in the stored data but have no control until
the thing they control (day/wallpaper colours, the Index and Tide drawers) exists. The hidden-apps list lives here
so that hiding an app can always be undone, even with "hide hidden apps from search" on.
