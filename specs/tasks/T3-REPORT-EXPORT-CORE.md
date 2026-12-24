---
id: T3-REPORT-EXPORT-CORE
title: Verified dual-format export workflow with semantic parity receipts
depends_on: [T3-REPORT-INTERCHANGE-SCHEMA, T3-REPORT-HTML-RENDERER, T3-REPORT-HTML-PRESENTATION, T3-PDF-DEVICE-ACCEPTANCE, T5-MEDIA-ARCHIVE-CONTRACT, T3-REPORT-TIME-NZ, T3-REPORT-WORDING, T3-REPORT-PDF-WRITE, T3-REPORT-FINALIZED-READ, T3-REPORT-RECEIPT-REPEAT, T3-REPORT-CONTENT-ENGLISH]
parallelizable_with: []
status: todo
branch: T3-REPORT-EXPORT-CORE
worktree: C:\wt\T3-REPORT-EXPORT-CORE
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/report/exporting/
  - android/core/src/test/kotlin/nz/myinspection/core/report/exporting/
  - android/app/src/main/kotlin/nz/myinspection/app/export/core/
  - android/app/src/test/kotlin/nz/myinspection/app/export/core/
forbid:
  - Receipt before close and reopen verification, renderer-specific semantic projection, delivery claims, network, cloud accounts, or deletion of the last verified artifact on failure
  - HTML quality masquerading as PDF quality or HTML receipts unlocking PDF-only media archive eligibility
non_goals:
  - Compose, navigation, system chooser presentation, DOCX import, cloud upload, or in-app viewing
plan_ref: plans/report-export-core.md
acceptance:
  - "A1 one audience and privacy projection is reused for PDF and HTML, and both verified artifacts carry the same semantic fingerprint and native integrity labels"
  - "A2 each artifact writes to private temporary storage, closes, reopens, verifies exact bytes, size, SHA-256, and fingerprint, then atomically publishes and writes its format-aware receipt"
  - "A3 PDF selects one of four qualities while HTML always records NONE; receipt identity permits both formats and both audiences to coexist"
  - "A4 retry is idempotent for an exact tuple, stale temporary files are recoverable, and a failed sibling export preserves every prior verified artifact and receipt"
  - "A5 redaction sentinels absent from ReportContent are absent from both reopened files and neither success state claims delivery or backup"
  - "A6 [R1] 受众/内容/照片集合切换后旧确认不能授权新导出；保持现有任一受众可显式纳入的合同。"
  - "A7 [R2] 双格式真实重开文件验证内容一致与排除哨兵缺失，不仅比较内存模型。"
  - "A8 导出核心只在 close/reopen、bytes/size/SHA-256/type/semantic fingerprint 与 format-aware receipt 全部核验后创建不可伪造的 typed VerifiedReportArtifact；UI、路径、File、MIME、hash 或 Boolean 均不能构造或替代它。"
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q --rerun-tasks --no-build-cache :core:test --tests "nz.myinspection.core.report.exporting.*" && cmd /c android\gradlew.bat -p android --offline --no-daemon -q :app:testDebugUnitTest
dod_exit: 0
dod_assert: real temporary-file and SQLite fixtures prove parity, atomic publication, byte verification, format identity, idempotent retry, and last-good preservation
requirements:
  - R1. WHEN the user explicitly includes private photos, the system shall bind confirmation to the audience, content version and exact photo set and require fresh confirmation when any binding changes.
  - R2. WHEN generating PDF and HTML, the system shall pass both renderers the same ReportContent from one audience and privacy projection.
  - "R3 当本机下游需要分享已验证报告时，导出核心应只交付由自身关闭、重开、字节/size/SHA-256/type/fingerprint 核验及格式回执后创建的 typed VerifiedReportArtifact；调用方不得用 raw File/path/MIME/hash/Boolean 伪造。"
review_gate: codex {verdict:pass}
hygiene: close, reopen, hash, receipt, retry, and preservation branches each kill a named mutation
doc_sync: DATABASE-DESIGN + SECURITY + ADR-0007 + TASK-BOARD
---

# T3-REPORT-EXPORT-CORE

## 2026-12-24 split into the cards of the plan

Do not start this card in this form: it needs several times the owner limit of 120 changed lines. `plans/report-export-core.md` splits it, and shows where each requirement goes.
After the nine cards of the plan are merged, this file is rewritten as the export service (later card 1 of the plan). A lane claims it only after that.

## Deliverable

Coordinate both renderers behind one verified artifact protocol. Completion means the app reopened and checked the artifact; it never means another app received, stored, or backed it up.

## 2026-09-06 接口补充

复用现有 ReportOptions/ReportContent，在 exporting 边界创建不可由 UI 任意构造的确认值；并由同一边界唯一创建 typed `VerifiedReportArtifact`，其内部相对位置、format、size、SHA-256 和 semantic fingerprint 只能来自成功的 close/reopen 核验与格式回执。下游 ShareStaging 仅消费该值；不就地改变已归档投影合同。签名草案与安全边界见 `specs/android-module-boundaries.md`。

## 2026-09-17 PDF 验收依赖修订
用户批准将完整真实80照四档验收移至 T3-PDF-DEVICE-ACCEPTANCE；本卡须在该卡通过后开始。重开核验与回执中的 semanticFingerprint 对应程序身份/同一filtered ReportContent；PDF页脚 native data_hash 对应原巡检数据哈希，不将两者比较为相等。此处保留原A1/A2/A7全部真实文件及回执验证，不把DEVICE或真机卡通过视为本卡验收。
