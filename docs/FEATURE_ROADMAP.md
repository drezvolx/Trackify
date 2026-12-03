# Trackify — Feature Roadmap & Progression Log

> Status: **Dec 4, 2026**. This document complements `LOCKED_DECISIONS.md`.
> All proposed changes must adhere to locked decisions regarding bottom navigation, `ScreenTitle` headers, automatic theming, portrait orientation, card/dialog tokens, and module structure.

---

## 1. Core Findings & Initial Fixes

| # | Finding | File / Location | Rationale |
|---|---|---|---|
| 1 | GPS fixes accepted without accuracy & age checks | `core/data/.../location/DeviceLocationSource.kt` | Ensured accuracy `<= 200m` and age `<= 60s`. |
| 2 | Location deletion left orphaned `linkedLocationId` in notes | `TrackifyRepository.deleteLocation` | Cleaned up linked location references in notes. |
| 3 | `+1 Pkt` reported toast success even when count was unchanged | `LocationsScreen` + `TrackifyViewModel` | Sanitized delivered count and updated toast feedback. |
| 4 | Screen filter/tab/dialog state lost on tab switch | Feature screens | Replaced transient state with `rememberSaveable`. |
| 5 | Unconfirmed log and location deletion | `SpreadsheetScreen`, `LocationsScreen` | Added `TrackifyDialog` confirmation dialogs. |

---

## 2. Feature Progression

### A. Home Screen
- Daily status card: Working/Off status, packages carried, packages delivered.
- Quick adjustments (`+1`, `+5`, `+10`, `-1`) and daily target progress ring.
- Real 7-day delivery bar chart with day selection.
- Yesterday carryover badge and daily pace speedometer.
- Direct navigation shortcuts to Summary, Locations, Notes, and Settings.

### B. Summary (Rekap) Screen
- Monthly statistics grid: active work days, packages delivered, net earnings.
- Daily history table with rate, bonus, expense, and net income breakdown.
- Log editor with initial date selection via `DatePicker`.
- Decimal input support for rate, bonus, and expense fields.
- CSV export capability and monthly target bottom sheet.

### C. Locations Screen
- Save/edit/delete customer GPS locations with landmark notes and photo attachments.
- Distance-based sorting using live native GPS (`LocationManager`).
- Google Maps routing link parser (handles short links and standard coordinates).
- Direct text and photo sharing via `FileProvider`.

### D. Notes Screen
- Create/edit/delete courier operational notes with completion toggles.
- Pin notes to top, search by title, content, or linked customer name.
- Preset templates: **Package Deposit** and **Delivery Issue**.
- Notion-like block editor (headings, bullet points, interactive checkboxes, paragraph text).
- Multi-photo attachment support (up to 5 photos per note via `note_photos` table).

### E. Settings Screen
- Default wage rate, bonus, target amount, and daily reminder time picker.
- Full JSON data backup & restore with pre-restore confirmation.
- One-tap data reset with strict confirmation guard.
- Credits, GitHub/Discord support links, and in-app update checker.

---

## 3. Phase Completion Summary

| Phase | Description | Status |
|---|---|---|
| 1 | Valid GPS accuracy, location unlinking, delete confirmations | Completed |
| 2 | `rememberSaveable` integration across all tabs | Completed |
| 3 | Home shortcuts, Rekap DatePicker, Notes templates, Settings restore confirmation | Completed |
| 4 | Interactive bar chart, location search, bulk actions, CSV month selector | Completed |
| 5 | Home action confirmations, note sorting (`Priority`, `Newest`, `Oldest`, `Title A–Z`) | Completed |
| 6 | Location photo attachments (Camera + Gallery), DB v7 | Completed |
| 7 | Maps URL parser & short link resolver | Completed |
| 8 | Notion-like block editor for notes (headings, bullets, checklists) | Completed |
| 9 | Direct numeric keyboard package input for Carried & Delivered | Completed |
| 10 | Performance Governor & low-end device profiling (`DevicePerformance`) | Completed |
| 11 | Flexible wage calculation engine & configurable pay periods (`WageCalculator`) | Completed |
| 12 | User-configurable daily reminder time picker | Completed |
| 13 | Pure location sharing (4-line clean share text + photo attachments) | Completed |
| 14 | Optional Notion templates & multi-photo notes, DB v8 | Completed |
| 15 | Monochrome gradient themes: Royal Charcoal & Pure Charcoal | Completed |
| 16 | Typography hierarchy polish with Inter font tokenization | Completed |
| 17 | Standardized button outlines and consistent spacing grid (4/8/12/16/24 dp) | Completed |
| 18 | In-app update checker, credits documentation, and professional README | Completed |
| 19 | 14-token neutral monochrome color palette & visual polish | Completed |
| 20 | Interactive task checkboxes, word counter, geofence math, and Rust crate extensions | Completed |
