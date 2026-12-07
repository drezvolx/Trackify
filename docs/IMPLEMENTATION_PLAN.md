# Implementation Plan (Trackify)

This document is the single implementation plan for the Trackify UI redesign work.

## Goals

- Deliver a full UI/UX refresh that feels fresh, cohesive, and "whole app" across all screens.
- Make layouts more proportional on compact and wide devices.
- Make edge-to-edge spacing proportional and safe.
- Keep existing features/logic reliable while improving UI consistency.

## Global Constraints

- **Do not touch the navbar**: no changes to `FrostedBottomBar`, `WideBar`, `TrackifyNavigation`, tab items/icons/labels, tap/reselect/scroll-to-top behavior, or frosted bar visuals/animation.
- Do not touch business/data logic unless explicitly approved: ViewModel contracts, Room/DAO/repository/entity behavior, backup/restore format, wage/package math, GPS/photo/note core flows.
- No new features and no feature removal; functions may move between screens only with a clear reason and nothing lost.
- Input behavior unchanged: numeric/text inputs remain keyboard with auto-submit (no steppers/sliders/new Save buttons added as replacements).
- `LocalPinnedBottomPadding` remains the screen content-padding contract.
- `README.md` (app overview) remains unchanged.
- All `.md` files use English; chat communication uses Indonesian.

## Visual Direction (Locked)

- **Style:** iOS-inspired, minimalist, modern, calm, and cohesive across all screens.
- **Text density:** reduce non-essential descriptions/helper text; keep essential labels, status, accessibility, and destructive confirmations clear.
- **Typography:** keep **Inter only** (no font changes). Clear hierarchy with strong primary numbers/headlines and readable secondary text.
- **Color:** use existing color tokens only. No new color tokens.
- **Layout quality:** consistent 4/8dp spacing rhythm, clean alignment, balanced proportions, no decorative clutter/AI-slop.
- **Edge-to-edge/glass:** status/sticky header/bottom edge use backdrop blur/tint consistent with the navbar style; content must not be hidden by navbar.

## Screen Status

### Home (implemented)
- Sticky title-only header (`Trackify`) with blur; edge-to-edge top inset handling.
- Hero: dashboard + package input (keyboard auto-submit) + work/off status toggle/dialog.
- Quick stats, quick access, nearest location card, compact templates + income simulator, 7-day chart, period split cards.
- Simulator fixed: per-package mode uses package count x rate + bonus; flat mode handled when applicable.
- No logic/feature removal; navbar unchanged.

### Rekap (implemented)
- Sticky title-only header (`Rekap`) with blur.
- Top controls: segmented `Ringkasan`/`Grafik`, month nav merged with calendar.
- `Ringkasan`/`Pendapatan` merged (kept Period 1/2 cards), compact target + progress.
- "Hari ini" section removed from Rekap (log edit still via calendar tap).
- Riwayat list simplified (grouped rows) and chart redesigned (total/1-15-end labels/avg/peak).
- Average calculation uses summary working-day totals (original logic restored).

### Locations (implemented)
- Sticky title-only header (`Lokasi`) with blur.
- Top: search + add action; GPS live status block removed from UI (GPS logic kept).
- Hero carousel (`HorizontalCenteredHeroCarousel`, auto-scroll) showing saved/nearest locations.
- "Semua lokasi" redesigned as compact media rows (thumbnail, name, distance/address, favorite, navigate).
- Detail/edit/share/favorite/navigation flows preserved.

### Notes (implemented)
- Sticky title-only header (`Catatan`) with blur.
- Top actions: search + select/add.
- Template/filter/sort controls kept, restyled as cleaner sections.
- Notes list restyled as grouped iOS-style list with dividers; selection mode/bulk actions preserved.
- Note edit/share/pin/checklist/progress/photo/location flows preserved.

### Settings (implemented)
- Sticky header with back action (functional) and blur.
- Overview redesigned to grouped iOS/Mochy-style sections (profile card, UMUM/DATA/LAINNYA).
- Data subpage grouped; reset separated into danger section.
- Subpages (Tarif/Pengingat/Profil/Data/Bantuan/Dukungan) polished with section labels.
- Bottom blur added; broken `glassRoot(LocalGlassState.current)` usage removed.

## Approved Behavior Changes (User-requested)

- **Wage mode:** per-package only (standalone). Flat-daily mode removed from Settings UI; app forces per-package.
- **Wage period:** monthly only. Payday-date UI removed.
- **Split calculation kept:** Period 1 = day 1-15, Period 2 = day 16-end of month.
- **Bonus kept.**
- Data fields kept for compatibility (no schema/backup format changes).

## Consistency/Quality Pass

- [x] Per-screen `GlassState` + `glassRoot` + top/bottom blur on all main screens.
- [x] `LocalPinnedBottomPadding` used for bottom content padding.
- [x] Edge-to-edge top inset handling aligned (status bar blur behind header).
- [x] Top content padding normalized across screens.
- [x] Header/title color normalized to `onSurface`.
- [x] Build passes (`:app:assembleDebug`).
- [ ] Manual smoke test on device for all core flows (recommended after final changes).
- [ ] Update this doc further if additional screens/logic are changed.

## Verification

- Build:
  - `.\gradlew.bat :app:assembleDebug --console=plain`
- Device smoke test (TECNO LH7n):
  - Edge-to-edge top/bottom safe areas (with and without navbar).
  - Home/Rekap/Locations/Notes/Settings layout proportion and readability.
  - Core flows: log, edit, GPS/location, note/photo, settings data actions, backup/restore/export/reset.
