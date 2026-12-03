<div align="center">

# <img src="app/src/main/res/mipmap-xxxhdpi/ic_launcher.webp" width="36" height="36" align="absmiddle" alt="Trackify Icon" /> Trackify
### *High-Performance Offline-First Android Delivery & Courier Management*

[![CI](https://github.com/drezvolx/Trackify/actions/workflows/ci.yml/badge.svg)](https://github.com/drezvolx/Trackify/actions/workflows/ci.yml)
[![Release](https://img.shields.io/github/v/release/drezvolx/Trackify)](https://github.com/drezvolx/Trackify/releases)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](License.md)

</div>

---

## 🖤 Overview

**Trackify** is a production-grade, offline-first Android application architected for professional delivery drivers and couriers. It provides lightning-fast package logging, dynamic wage computation, precise GPS customer location mapping, and robust operational note-keeping—stored securely and locally on-device.

---

## ⚡ Core Modules & Features

| ⌂ Tab | 📄 Description | ⚙️ Highlights |
| :---: | :--- | :--- |
| **🏠 Home** | Daily command center | Live package tracking, daily pace speedometer, quick notes, and status toggle. |
| **📊 Summary** | Financial overview | Monthly statistics, calendar grid, income breakdown, and CSV export. |
| **📍 Locations** | Customer mapping | GPS fix validation, distance sorting, Google Maps routing, and photo attachment. |
| **📝 Notes** | Operational logs | Task lists, pinned urgent notes, markdown blocks, and location linking. |
| **⚙️ Settings** | Configuration | Flexible wage schemes, backup/restore JSON, and QRIS dev support. |

---

## 📐 Architecture Blueprint

Trackify follows a **Feature-First Modular Clean Architecture** coupled with native Rust math cores and Compose UI:

```text
├── 📱 :app                 → Presentation entry point, Hilt DI, Navigation host
├── 🎨 :core:designsystem   → Centralized Cupertino HIG design tokens & Iconoir solid icons
├── 📦 :core:model          → Shared domain data structures
├── 🗄️ :core:database       → Room Database v8, DAOs, and entities
├── ⚙️ :core:domain         → Pure business logic, wage calculation engines
├── 📊 :core:performance    → TPG Frame health governor & query guards
└── 🧩 :feature:*           → Independent feature modules (home, rekap, locations, notes, settings)
```

**Tech Stack**: Kotlin · Jetpack Compose · Material 3 · MVVM · Coroutines & Flow · Hilt `2.60.1` · Room · R8 · Native Rust.

---

## 📚 Documentation & Logs

All technical specifications, phase records, and governance rules are organized in dedicated files:
- [CHANGELOG.md](CHANGELOG.md) — Complete release history and phase logs.
- [docs/LOCKED_DECISIONS.md](docs/LOCKED_DECISIONS.md) — Immutable design contracts & build gates.
- [docs/FEATURE_ROADMAP.md](docs/FEATURE_ROADMAP.md) — Feature progression and milestone roadmap.
- [docs/SESSION_HANDOFF.md](docs/SESSION_HANDOFF.md) — Technical handoff notes for developers.
- [docs/credits.md](docs/credits.md) — Font (Inter) and Iconoir icon licenses.

---

## 👨‍💻 Author & Support

Developed by **Drezvolx** · [GitHub](https://github.com/drezvolx) · [Discord](https://discord.com/users/1182612195419369562). QRIS support is available in the Settings tab.

---

## 📄 License

Released under the [MIT License](License.md).
