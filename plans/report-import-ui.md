---
slug: report-import-ui
title: The plan reference of T3-REPORT-IMPORT-UI, with its two design sections and its prerequisite cards
spec: context/DESIGN.md
size: T0
status: draft
created: 2026-12-23T00:00:00Z
---

# Report import UI

T3-REPORT-IMPORT-UI follows [Primary inspection journey](../context/DESIGN.md#primary-inspection-journey) and [Report import state, confirmation, and recovery contract](../context/DESIGN.md#report-import-state-confirmation-and-recovery-contract).

The editable draft uses the commit workflow in [report-import-commit.md](report-import-commit.md), including T3-IMPORT-PANORAMA-EXIF-TIME.

## State on 85ad394c

The import reads, maps and commits a report in `:core`, and `:app` holds the commit wiring (`ReportImportCommits`). No screen or service calls it.
T3-REPORT-IMPORT-UI is far above the owner limit of 120 changed lines and is split before it starts. Order, after the room photo card named above:

1. A service that creates a tenancy. An import refuses an inspection without one, and no service or screen creates one.
2. The import service in `AppServices`: the commit, and its recovery in the startup tasks of `AppComposition`. The draft goes through the one `DraftDiscard` (open item 8 of [capture-2.md](capture-2.md)).
3. The screens: choose a file, confirm what is missing, commit. Each refusal of the commit needs its text.
