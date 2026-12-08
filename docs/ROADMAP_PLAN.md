# Trackify Roadmap Plan

Planning document for upcoming versions. This is a roadmap plan, not a locked contract.
Do not implement items silently; confirm scope before execution.

## Current Baseline

- Latest release line: `v1.3.1`
- Next planned patch: `v1.3.2` (not pushed)
- Constraints:
  - No navbar visual/behavior changes.
  - Preserve existing data/logic contracts.
  - No destructive DB migration on upgrade.
  - Keep changes safe for existing user data.

## v1.3.2 - Stability, Safe Release, Header Polish

**Goal:** Fix risks, improve release/update reliability, and apply small UX polish.

### Scope
- [ ] Bump version to `1.3.2` (`versionCode` + `versionName`).
- [ ] Sticky header: hide title when scrolling down (screens with sticky header).
- [ ] Home: when scrolling down, hide title; keep Settings visible; keep Update/Bell visible when an update is available.
- [ ] Updater: prefer release APK asset, clearer download status (pending/failed/success), and "Install again" action when APK is already downloaded.
- [ ] Backup/restore: strict JSON validation and clear error messages for invalid/corrupted backup files.
- [ ] Auto-backup: detailed last status (success/failure reason + timestamp).
- [ ] DB safety: Room migration tests (old schemas -> v11).
- [ ] Tests: `ReleaseInfoParser`, backup encode/decode/corrupt JSON cases.
- [ ] Release: consistent official signing via GitHub Actions secrets.

### Exit Criteria
- CI green.
- Upgrade install over existing data works.
- Backup export/restore verified.
- Update download/install flow verified.

## v1.3.3 - Daily Productivity

**Goal:** Make daily logging and review faster.

### Scope
- [ ] Tap history item to edit the related date log.
- [ ] History filters (this week / this month / wage period / working days only).
- [ ] Undo snackbar for delete actions (notes/locations/logs).
- [ ] CSV export by period (1-15 / 16-end / month).
- [ ] Backup health indicator (last backup age warning).

## v1.4.0 - Insights and Reporting

**Goal:** Provide clearer earnings/progress insights.

### Scope
- [ ] Remaining daily average target for active period.
- [ ] 7-day trend chart.
- [ ] WhatsApp report templates (summary/detail/period).
- [ ] Manage quick note templates (reorder/edit/delete).
- [ ] Performance: lazy-load heavy Home sections after first frame + Macrobenchmark/Perfetto profiling.

## v1.4.1 - Quality and Accessibility

**Goal:** Improve usability details and input quality.

### Scope
- [ ] Accessibility: TalkBack labels for icon-only actions, tap target checks, contrast checks.
- [ ] Smart input validation warnings (e.g., delivered > carried, missing target/rate).
- [ ] Typo-tolerant search for notes/locations.
- [ ] Location photo preview improvements (fullscreen/zoom/replace/delete clarity).

## v1.4.2 - Data Management

**Goal:** Stronger local data control.

### Scope
- [ ] Backup preview before restore (logs/locations/notes/date counts).
- [ ] Restore mode: merge or replace (with clear confirmation).
- [ ] Backup file management (list, size/date, delete old auto-backups).
- [ ] Selective export (logs only / locations only / notes only).

## v1.5.0 - Fast Workflow and Diagnostics

**Goal:** Speed up daily actions and troubleshooting.

### Scope
- [ ] App shortcuts (Add package / Open Notes / Open Locations).
- [ ] Optional home widget (today progress + period/target).
- [ ] Local diagnostics export (debug/error log) without online analytics.
- [ ] Performance mode (reduce blur/animation on low-end devices).
- [ ] Startup performance follow-up based on profiling results.

## v2.0.0 - Major Milestone

**Goal:** Mature long-term version with stronger data workflow and optional sync, while keeping offline-first core.

### 1. Architecture and Foundation
- [ ] Clearer feature modularization (`app`, `core/*`, feature modules).
- [ ] Room schema export + migration tests in CI.
- [ ] Local crash/error diagnostics and export.
- [ ] Startup/scroll benchmark gates in CI.

### 2. Data and Sync (Optional)
- [ ] Backup format v2 (metadata, strict validation, backward compatible).
- [ ] Smart restore (merge/replace + diff preview).
- [ ] Optional cloud sync (manual-first, e.g. Google Drive) without mandatory login.
- [ ] Multi-device handoff via file/QR.

### 3. Courier Workflow Features
- [ ] Multi work profiles (different logistics/rates/targets).
- [ ] Shift mode (start/end shift, duration, packages per hour).
- [ ] Route/day checklist and delivery status notes (simple scope).
- [ ] Detailed expense categories (fuel/parking/food/etc.).

### 4. Analytics and Targets
- [ ] Flexible targets (daily/weekly/period/custom).
- [ ] Earnings projection for current period.
- [ ] Period comparison (current vs previous, best/worst days).
- [ ] Calendar heatmap for busy/slow days.

### 5. Data and Import/Export
- [ ] CSV import with validation preview.
- [ ] Backup wizard (history, validate, merge/replace).
- [ ] Advanced report templates.
- [ ] Global search (logs/notes/locations).

### 6. UX and Platform
- [ ] Design system v2 (still monochrome), smoother transitions.
- [ ] Onboarding/setup v2 for new device/migration.
- [ ] Full accessibility + reduced effects mode.
- [ ] Tablet/foldable adaptive layout.
- [ ] Home dashboard customization.

### 7. Release and Distribution
- [ ] Stable official signing pipeline and automated changelog/assets.
- [ ] GitHub primary distribution; Play Store optional (review permission/policy impact).
- [ ] Quality gate: unit + migration + UI smoke + benchmark before release.

## v2.0 Go/No-Go

- No data loss on upgrade/migration.
- Backup/restore verified on real devices.
- Startup/scroll performance not worse than v1.5.x.
- Core flows stable: daily log, wage/rekap, locations, notes, backup/restore.
