---
slug: app-boundary-assembly
title: Split of T1-APP-BOUNDARY-ASSEMBLY into twelve loop cards
spec: specs/android-module-boundaries.md
size: T1
status: approved
created: 2026-12-08T21:31:58Z
---

# Plan: Split of T1-APP-BOUNDARY-ASSEMBLY into twelve loop cards (from specs/android-module-boundaries.md)

## 1. Goal and boundaries
Goal: deliver the production assembly root and the inspection command boundary of `T1-APP-BOUNDARY-ASSEMBLY` as twelve cards.
Each card changes at most 150 lines and runs through the aidlc loop.
The design source is `specs/android-module-boundaries.md`; the cards hold the requirements, acceptance and DoD.
In scope: assembly root, draft recheck, save and finalize commands, command boundary test, packaged template assets, template bootstrap and drift guard, Android composition, device probe.
Cut: the startup recovery tasks themselves (T5-BACKUP-IO, T5-LOCAL-DATA-ERASURE) and any new start-inspection command.
Success: every old acceptance clause is owned by exactly one new card, and all twelve cards merge.

## 2. Minimal acceptable loop
T1-APP-ASSEMBLY-ROOT, T1-APP-DRAFT-RECHECK and T1-APP-SAVE-ROOM-USECASE give one room save through the assembly on an in-memory database.

## 3. Tech stack
none this version

## 4. Directory structure
none this version

## 4.5 Module design
- `:core` `nz.myinspection.core.application`: assembly root, recheck, commands, asset read and template bootstrap; no android import.
- `:app`: Android composition root and the debug device probe.

## 5. Data model and state machine
none this version

## 6. Contracts and core interfaces
The interfaces are in `specs/android-module-boundaries.md`, section "接口定义与约束".
No card changes a `.sq` or `.sqm` file. TD10 keeps one database connection.

## Files that change
- plans/app-boundary-assembly.md (new)
- specs/tasks/T1-APP-TEMPLATE-ASSETS.md
- specs/tasks/T1-APP-ASSEMBLY-ROOT.md
- specs/tasks/T1-APP-DRAFT-RECHECK.md
- specs/tasks/T1-APP-PACKAGED-ASSET-READ.md
- specs/tasks/T1-APP-SAVE-ROOM-USECASE.md
- specs/tasks/T1-APP-FINALIZE-USECASE.md
- specs/tasks/T1-APP-COMMAND-SHARED-TX.md
- specs/tasks/T1-APP-COMMAND-SURFACE.md
- specs/tasks/T1-APP-TEMPLATE-BOOTSTRAP.md
- specs/tasks/T1-APP-TEMPLATE-DRIFT-GUARD.md
- specs/tasks/T1-APP-COMPOSITION-ANDROID.md
- specs/tasks/T1-APP-ASSET-DEVICE-PROBE.md

## Order of work
The numbered order is a suggested schedule; depends_on in section 7 is binding.
1. T1-APP-TEMPLATE-ASSETS after T0-APP-TEST-SOURCE-INPUTS. The registration commit of the eleven cards already marked the old card superseded and moved the four downstream depends_on entries.
2. T1-APP-ASSEMBLY-ROOT, T1-APP-DRAFT-RECHECK and T1-APP-PACKAGED-ASSET-READ, in parallel.
3. T1-APP-SAVE-ROOM-USECASE and T1-APP-FINALIZE-USECASE in parallel, then T1-APP-COMMAND-SHARED-TX and T1-APP-COMMAND-SURFACE in parallel.
4. T1-APP-TEMPLATE-BOOTSTRAP, then T1-APP-TEMPLATE-DRIFT-GUARD.
5. T1-APP-COMPOSITION-ANDROID, then T1-APP-ASSET-DEVICE-PROBE.

## 7. Task split (dependencies and parallel windows)

| Card | Priority | Output | depends_on | Parallel window | Freeze point |
|---|---|---|---|---|---|
| T1-APP-TEMPLATE-ASSETS | MUST | debug APK packages whitelisted templates; byte check | T0-APP-TEST-SOURCE-INPUTS | - | - |
| T1-APP-ASSEMBLY-ROOT | MUST | ApplicationAssembly, startup recovery gate, retire | - | W1 | yes |
| T1-APP-DRAFT-RECHECK | MUST | transaction-scoped draft ownership recheck | - | W1 | yes |
| T1-APP-PACKAGED-ASSET-READ | MUST | asset source port and named read failures | - | W1 | yes |
| T1-APP-SAVE-ROOM-USECASE | MUST | room save command in one transaction | T1-APP-ASSEMBLY-ROOT, T1-APP-DRAFT-RECHECK | W2 | - |
| T1-APP-FINALIZE-USECASE | MUST | finalize command after recheck in one transaction | T1-APP-ASSEMBLY-ROOT, T1-APP-DRAFT-RECHECK | W2 | - |
| T1-APP-COMMAND-SHARED-TX | MUST | shared database, recheck inside the write transaction, rejections without writes | T1-APP-SAVE-ROOM-USECASE, T1-APP-FINALIZE-USECASE | W3 | - |
| T1-APP-COMMAND-SURFACE | MUST | reflection walk of the narrow command surface | T1-APP-SAVE-ROOM-USECASE, T1-APP-FINALIZE-USECASE | W3 | - |
| T1-APP-TEMPLATE-BOOTSTRAP | MUST | one-time template install, blocked catalog | T1-APP-ASSEMBLY-ROOT, T1-APP-PACKAGED-ASSET-READ | - | - |
| T1-APP-TEMPLATE-DRIFT-GUARD | MUST | content hash mismatch refused and rolled back | T1-APP-TEMPLATE-BOOTSTRAP | - | - |
| T1-APP-COMPOSITION-ANDROID | MUST | Android composition root with narrow commands | T1-APP-COMMAND-SHARED-TX, T1-APP-COMMAND-SURFACE, T1-APP-TEMPLATE-DRIFT-GUARD | - | - |
| T1-APP-ASSET-DEVICE-PROBE | MUST | device probe on SM-A346E through AssetManager | T1-APP-COMPOSITION-ANDROID, T1-APP-TEMPLATE-ASSETS | - | - |

Acceptance mapping from the old card (old item, clause -> new card item):
- A1 shared database -> T1-APP-COMMAND-SHARED-TX A1; no database, SQL or root in the UI interface -> T1-APP-COMMAND-SURFACE A1.
- A2 normal save -> T1-APP-SAVE-ROOM-USECASE A1; write rejected after completion -> A2; save rollback -> A3; existing core behaviour tests kept -> A5.
- A2 cross-property reference -> T1-APP-DRAFT-RECHECK A1.
- A2 normal completion -> T1-APP-FINALIZE-USECASE A1; finalize rollback -> A2.
- A3 APK assets hash-checked against data/templates -> T1-APP-TEMPLATE-ASSETS A1.
- A3 production AssetManager load, Routine v2 on an empty database, v1 readable, phrases available -> T1-APP-ASSET-DEVICE-PROBE A1.
- A3 missing or wrong-version asset blocks the use case -> T1-APP-TEMPLATE-BOOTSTRAP A3.
- A3 startup recovery not complete blocks the use cases -> T1-APP-ASSEMBLY-ROOT A2; reassembly after recovery -> A3.

## Risks
- SAVE and FINALIZE have under ten lines of budget headroom; imports and evidence count against the diff.
- T1-APP-TEMPLATE-ASSETS edits the same Gradle file as T0-APP-TEST-SOURCE-INPUTS; it waits for that card.

## Proof
- Each card runs its declared DoD and records its specified RED evidence.
- T1-APP-ASSET-DEVICE-PROBE records device evidence from the SM-A346E.

## 10. After merge
none this version (development-only target)
