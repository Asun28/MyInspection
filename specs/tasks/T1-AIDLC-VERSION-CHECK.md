---
id: T1-AIDLC-VERSION-CHECK
title: A daily workflow opens one issue when the AIDLC commit that cards.yml pins is older than the last full AIDLC release
status: in-review
depends_on: []
parallelizable_with: []
branch: T1-AIDLC-VERSION-CHECK
worktree: D:\wt\MyInspection\T1-AIDLC-VERSION-CHECK
allow_paths:
  - .github/workflows/aidlc-version.yml
  - specs/tasks/T1-AIDLC-VERSION-CHECK.md
dod_command: pwsh -NoProfile -File scripts/selftest.ps1 -Only 8,9,14
dod_exit: 0
review_gate: codex {verdict:pass}
requirements:
  - R1. Each day at 10:47 in Pacific/Auckland the workflow shall compare the AIDLC commit that cards.yml pins with the last full release of Asun28/AIDLC.
  - R2. WHILE the pin does not hold that release, one open issue of this repository shall name the release, the pin and the digest.
  - R3. WHEN a later release appears while the issue is open, the workflow shall replace its text and add one comment.
  - R4. WHEN the pin holds the last full release, the workflow shall close its issue.
  - R5. IF AIDLC has no full release, THEN the workflow shall write no issue. IF a read fails, THEN the run shall fail and write no issue.
  - R6. The workflow shall change no file and use no secret, with the permissions contents read and issues write.
acceptance:
  - "A1 [R1] [R6] Gates 8, 9 and 14 of scripts/selftest.ps1 pass (dod)."
  - "A2 [R2] [R3] [R4] [R5] The step runs under bash -eo pipefail with gh replaced by a script. Attempt evidence holds each case of section Test cases."
  - "A3 [R1] [R6] The trigger, the time zone, the two permissions and the 40-hex pin of the action (reviewer-verified against the diff)."
budget: 80
tdd: false
forbid:
  - "A change of cards.yml, of aidlc.config.json or of a review model"
  - "A token or a secret of another repository"
non_goals:
  - "Taking the release. A card moves the pin and copies the files that this repository wants."
  - "A comparison of REVIEW.md, the skills or the CLI on the owner's PC. The workflow reads the pin of cards.yml alone."
  - "A pre-release of AIDLC. GitHub leaves it out of the last release."
doc_sync: "none after merge"
---

# T1-AIDLC-VERSION-CHECK

## Deliverable
The owner gets one issue here within a day of a new full AIDLC release, with what changed and which bugs were fixed.

## Test cases
| AIDLC and the pin | Result |
|---|---|
| no full release | exit 0, no issue |
| the release or the comparison cannot be read | exit 1, no issue |
| the pin is older | one issue, assigned to the owner |
| the same again | nothing |
| a later release | the text replaced, one comment |
| the histories differ | the issue stays |
| the pin holds the release | the issue is closed with a comment |
| an issue of another person with the same title | left alone |
| a tag of another form | exit 1, no issue |

## Attempt evidence
Written in a cloud session. Each case of the table ran there under bash -eo pipefail with a stand-in for gh. The workflow has not run on GitHub. The selftest needs PowerShell and did not run there. No R3 is recorded.
