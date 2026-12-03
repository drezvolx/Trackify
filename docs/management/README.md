# Trackify Project Management

This directory contains operational documentation for maintaining Trackify releases and development workflows. Product contracts and UI decisions remain in the root and documentation folders:

- [LOCKED_DECISIONS.md](../LOCKED_DECISIONS.md) — Immutable design contracts and build gates.
- [FEATURE_ROADMAP.md](../FEATURE_ROADMAP.md) — Feature phase progression and status log.
- [credits.md](../credits.md) — Developer credits, font licenses, and dependencies.

## Directory Structure

```text
docs/management/
├── README.md                         This index document
├── processes/
│   ├── phase-gate.md                 Mandatory verification checklist before phase commits
│   └── release-process.md            Version bump, tag, and GitHub Release workflow
└── templates/
    └── release-notes.md              Release notes Markdown template
```

Use the checklists in `processes/` whenever modifying code. Do not alter contracts in `LOCKED_DECISIONS.md` without recording explicit user approvals.
