# Trackify — Locked Decisions

> **Status:** Effective **2026-12-03**.
> **Nature:** Contract / source of truth. This file locks decisions already approved by the user.
> **Main rule:** If code and this document disagree, **do not guess**. Stop, report, and ask for an explicit
> decision before changing anything. This document is written in English; source code and comments are English;
> UI text is localized (English default + Indonesian `values-in`).

---

## 0. Golden rules (do not break)

1. **Cash on delivery is forbidden** in active source, entities, migrations, summaries, UI, templates, and new docs.
2. **Status bar must stay clean**: content must not merge with the notification bar.
3. **Hilt stays `2.60.1`.** No downgrade.
4. **Build + full test suite must stay green** before a change counts as done. Currently **51 tests**.
5. Every big change is **committed first**, then this doc is updated if a decision legitimately changes.
6. The workspace **is a git repo**. Rollback uses `main` history; no local archive folders.
7. **Single color source**: `res/values/colors.xml`. No colors outside the theme; Kotlin reads via `TrackifyColors.kt`.
8. **Font is Inter only.** No Geist, no other typeface. Solid **Filled Lucide** icons; no `Icons.*`, no `sharp`.
9. **App theme follows the device automatically**; no manual theme menu.
10. **Portrait orientation.** No auto-rotation.
11. **UI language follows device locale** (Indonesian `values-in`, English default). Source code + comments are English.
12. **Screen titles** use `ScreenTitle` from `ui/theme/TrackifyTheme.kt`; title only, no subtext.
13. **No version/tag/release, DB schema, or backup bump** without an explicit user decision. `versionCode=4`,
    `versionName="1.2.0"`, DB v8.
14. **Source code and README are in English.**

---

## 1. Bottom navigation (redesign, approved)

- File: `app/src/main/java/com/blankpages/trackify/MainActivity.kt`.
- Composable: **`FrostedBottomBar`** (replaces the old `ReferenceNotchedBottomBar`; the notch/orbit is removed).
- Enum tab: `app/src/main/java/com/blankpages/trackify/navigation/TrackifyNavigation.kt` → `TrackifyTab`.
- Called **only** from `Scaffold.bottomBar`; stays in `:app`.
- Tab order final: `HOME, REKAP, LOKASI, CATATAN` (labels localized via `@StringRes labelRes` + `R.string.tab_*`;
  enum names stay language-neutral; `TrackifyTab.of` falls back to `HOME`).
- Tab label resources: `tab_home`, `tab_summary`, `tab_locations`, `tab_notes`.

### Visual contract (frosted glass, edge-to-edge)

- **Edge-to-edge** floating capsule, `64.dp`, horizontal `16.dp`, bottom `navigationBarsPadding`, thin hairline,
  soft shadow, selected pill, spring selection. Reference: Mochy-Music pattern; light frosted glass, **no heavy
  backdrop blur**. Screen title `32sp` Bold, letterSpacing `-1.0sp`.
- `barHeight = 64.dp`, `pillWidth = 52.dp`, `pillHeight = 44.dp`, icon `22.dp`, no text label under icons.
- Tokens: `trackify_glass_dark/light`, `trackify_glass_line_dark/light`, `trackify_glass_highlight_dark/light`,
  `trackify_glass_selected_dark/light`, `trackify_shadow` (translucent monochrome). Exposed via
  `TrackifyColors.GlassDark/GlassLight/GlassLine*/GlassHighlight*/GlassSelected*/Shadow`.
- Icons: selected `onSurface`, idle `onSurfaceVariant`, animated tint. `Role.Tab`. `indication = null`.
- `Scaffold.containerColor = scheme.background`, `contentWindowInsets = WindowInsets.statusBars`,
  `enableEdgeToEdge()`, single `Scaffold` wrapping all screens including Settings, bottom bar shown when `!inSettings`.
  No `WindowInsets(0)`, no full `.padding(padding)`. Bottom padding `96.dp` per screen; padding handled per screen.

---

## 2. App icon

- Adaptive icon: `mipmap-anydpi/ic_launcher*.xml`; foreground `drawable/ic_launcher_foreground.xml`; background
  `drawable/ic_launcher_background.xml`; monochrome reuses foreground.
- Glyph replicated from `trackify_alt_B.svg` (App Icon asset): scale 1024→108, `stroke-width` 76→**8.016**,
  round cap/join, white stroke, white circle; **solid black** background; colors from `colors.xml` tokens.
- No version/tag/release changes.

---

## 3. Theme & typography

- **Inter only** (`inter_regular/medium/semibold/bold/extrabold`); `.inter()` helper; removed `geist_*`.
- Typography scale (approx): display 56sp, body 15/14/12.5sp, `ScreenTitle` 32sp Bold `-1.0sp`, tabular figures.
- **One color source** `colors.xml`; monochrome 14-token neutral palette (8-digit `AARRGGBB`, spread ≤6, tokenized
  alpha). Glass/shadow tokens are translucent monochrome. Kotlin reads via `TrackifyColors`. No hardcoded color;
  no hex outside `colors.xml`.
- Contract grep: no `sharp`, no `Icons.[A-Z]`. CI theme guard forbids `Color(0x`, `Color.White/Black/...`,
  `colorResource(` outside `TrackifyColors.kt`, and hex outside `colors.xml`.
- **Solid Filled Lucide** icons; `PathFillType.EvenOdd`; single path; `fill=currentColor`; legacy aliases kept;
  filledlucide.dev (ISC community derivative, not official Lucide).

---

## 4. Feature contracts

- **Wage:** `WageMode` (`PER_PACKAGE`, `FLAT_DAILY`), `WagePeriod` (`DAILY`, `WEEKLY`, `MONTHLY`). UI labels via
  localized `wagePeriodLabel` / `wageModeLabel`; `WageCalculator.labelOf` is **not** used in UI. `targetForPeriod`.
- **Notes:** `CourierNote`, `NoteBlock` (`HEADING`,`BULLET`,`TASK`,`PARAGRAPH`), `NoteBlocks`, localized templates;
  up to `MAX_PHOTOS_PER_NOTE` (5); pin/resolved; linked location. Note header icon **Pilih/Batal** + long-press;
  no text "Pilih/Batal" header buttons.
- **Locations:** `SavedLocation`, GPS live, accuracy/age, map URL parse + short-link resolve, photo persist,
  share (`LocationShareText`, localized labels), `LocationSharing`, customer fallback localized.
- **Spreadsheet:** monthly summary, period breakdown, chart, today editor, calendar, history, CSV export, target;
  `onExportCsv` returns `DataTaskResult`; copy report.
- **Data operations:** `DataTaskResult`; ViewModel emits results, UI shows localized toasts; backup/restore JSON;
  CSV; reset. No domain Indonesian strings in UI.
- **Home:** `ScreenTitle("Trackify")`, minimal; updates via GitHub releases; not auto-install; `wagePeriodLabel`.
- **Settings:** `ScreenTitle`, localized; wage scheme; reminder; CSV/backup/restore/reset; support QRIS; credits;
  all callbacks typed; `DailyReminderScheduler`.
- **Localization:** `strings.xml` (English) + `values-in` (Indonesian); `@StringRes`; no hardcoded UI strings;
  `LocalConfiguration` locale for date/number formatting; currency IDR `id-ID`.

---

## 5. Domain error strings

- Engine/backup error strings in source are English. Domain output (CSV header, shared location, monthly report)
  follows existing schema; UI localization does not alter data contracts. Schema/format unchanged (DB v8, backup
  schema, `LocationShareText` layout preserved; labels passed in by UI).

---

## 6. Process

- No bump `versionCode`/`versionName`, tag, release, DB migration, or backup schema without explicit decision.
- ktlint 1.8.0; contract grep; theme guard; `:app:assembleDebug :app:testDebugUnitTest`.
- Logcat on TECNO LH7n unreliable; rely on unit tests + static gates.
