# Trackify — Project Documentation

**Trackify** is an offline-first Android application designed for delivery drivers and couriers to log daily package counts, track delivery pace, compute net earnings, manage customer GPS locations, and organize operational field notes.

> **Important:** Immutable design decisions—especially regarding bottom navigation and UI architecture—are locked in [`docs/LOCKED_DECISIONS.md`](docs/LOCKED_DECISIONS.md). Please review that document before modifying UI, architecture, or build scripts.

---

## 1. Technology Stack Overview

| Domain | Specification |
|---|---|
| Language | Kotlin `2.2.10` |
| UI Framework | Jetpack Compose + Material 3 |
| Architecture | MVVM, `StateFlow`, Coroutines |
| Dependency Injection | Hilt `2.60.1` + KSP `2.3.13` |
| Persistence | Room `2.7.1`, Database v8 |
| Modules | `:app`, `:core:designsystem`, `:core:model`, `:core:database`, `:core:domain`, `:core:data`, `:core:performance`, `:feature:*` |
| Location | `LocationManager` / `DeviceLocationSource` |
| Notifications | AlarmManager + `DailyReminderReceiver` / `BootReminderReceiver` |
| Formatting | `toRupiah()` in `core:domain`, locale `id-ID` |

---

## 2. Navigation & Core Features

Main navigation uses 4 tabs (`TrackifyTab`), hosted via `FrostedBottomBar` in `MainActivity.kt`.

```
HOME → SUMMARY → LOCATIONS → NOTES
```

Locked bottom bar details are documented in [`docs/LOCKED_DECISIONS.md`](docs/LOCKED_DECISIONS.md).

Screen headers utilize a single `ScreenTitle` component from `ui/theme/TrackifyTheme.kt` displaying title text only without subtext.

| Screen | Title |
|---|---|
| Home | `Trackify` |
| Summary | `Summary` |
| Locations | `Locations` |
| Notes | `Notes` |
| Settings | `Settings` |

App theme automatically matches device system theme (dark/light). Manual theme toggles are removed. App orientation is locked to portrait.

Cards use `TrackifyCard` token: rounded `20.dp`, `scheme.surface`, `1.dp outlineVariant` border, `16.dp` padding, `SemiBold` title.

### A. Home
- Today's operational status: Working / Off day toggle, packages carried, packages delivered.
- Quick count adjustments (`+1`, `+5`, `+10`, `-1`) and reset controls.
- Earnings summary and target progress visualization.
- Navigation shortcuts to Summary, Locations, Notes, and Settings.

### B. Summary
- Monthly statistics: active days, total delivered, net income.
- Daily history grid & table with rate, bonus, expense, and net income breakdown.
- Edit daily logs & date navigation via `DatePicker`.
- Previous day package carryover logic.
- CSV export capability.
- Monthly target adjustment sheet.

### C. Locations
- Save customer GPS coordinates, name, and landmark notes.
- Sort locations by distance when location permissions are granted.
- Live GPS via native `LocationManager`/`DeviceLocationSource`.
- One-click Google Maps navigation and location text/photo sharing.
- Quick actions: Increment delivered packages & create linked note.

### D. Notes
- Operational courier notes with completion status.
- Pin notes, link to customer locations, quick search.
- Pre-made templates: **Package Deposit** and **Delivery Issue**.

### E. Settings
- Default wage rate, bonus, target amount, daily reminder scheduler.
- Full JSON backup and restore (logs, locations, notes, settings).
- Complete data reset with confirmation dialog.
- Monthly CSV export trigger.

---

## 3. Module Architecture

```text
├── 📱 :app                 → Presentation entry point, Hilt DI, Navigation host
├── 🎨 :core:designsystem   → Centralized Cupertino HIG design tokens & Iconoir solid icons
├── 📦 :core:model          → Shared domain data structures
├── 🗄️ :core:database       → Room Database (current schema v11), DAOs, and entities
├── ⚙️ :core:domain         → Pure business logic, wage calculation engines
├── 📊 :core:performance    → TPG Frame health governor & query guards
└── 🧩 :feature:*           → Independent feature modules (home, rekap, locations, notes, settings)
```

Hilt Setup:
- `TrackifyApp` → `@HiltAndroidApp`
- `MainActivity` → `@AndroidEntryPoint`
- `TrackifyViewModel` → `@HiltViewModel`

---

## 4. Database Schema (v8)

Database `trackify_offline_db`, **version 8**, WAL mode, and active migrations up to `MIGRATION_7_8`.

### 4.1 `daily_logs`
- `date` (PK, `YYYY-MM-DD`)
- `isWorkingDay`
- `packagesCarried`
- `packagesDelivered`
- `ratePerPackage`
- `bonus`
- `expense`
- `notes`

### 4.2 `saved_locations`
- `id` (PK, auto-generate)
- `customerName`
- `landmarkNote`
- `latitude`, `longitude`
- `photoPath`

### 4.3 `courier_notes`
- `id` (PK, auto-generate)
- `title`, `content`
- `isPinned`
- `updatedAt`
- `linkedLocationId`
- `isResolved`

### 4.4 `note_photos`
- `id` (PK, auto-generate)
- `noteId` (FK -> courier_notes)
- `photoPath`

`DailyLog.sanitized()` guarantees:
- `packagesDelivered` never exceeds `packagesCarried`
- Non-working days reset packages and earnings to zero.

---

## 5. Verification & Testing

Run unit tests and build checks:

```powershell
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest --console=plain
```

Expected output: `BUILD SUCCESSFUL`, all unit tests passing (`54+ passed`).
