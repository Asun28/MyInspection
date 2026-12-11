---
id: T0-STALE-WORKTREE-CLEANUP
title: The 38 stale worktrees listed on 2026-12-11 are removed or kept by owner ruling, with every head held by a ref and every unsaved file archived and verified
status: todo
depends_on: []
parallelizable_with: []
allow_paths:
  - specs/tasks/T0-STALE-WORKTREE-CLEANUP.md
requirements:
  - R1. The baseline block of this card shall stay equal to its registered text.
  - R2. The rulings block shall hold one line that says keep or remove for each worktree of the baseline block, in the same order.
  - R3. IF a ruling line says remove, THEN its worktree shall be absent from git worktree list and from disk.
  - R4. The baseline head of every baseline worktree shall be reachable from a local branch, a remote branch or a tag.
  - R5. IF a ruling line says remove, THEN it shall carry the SHA-256 of the manifest in the numbered folder of its worktree.
  - R6. Each file that a manifest lists shall be in the files folder beside the manifest with the listed size and SHA-256.
  - R7. The manifest of a removed worktree shall list every unsaved file that the worktree held at its removal.
  - R8. The run shall remove a worktree only after each check of the section Checks before a removal has passed for it.
  - R9. The run shall take each ruling from the owner's words in the session.
forbid:
  - Removing or moving a worktree of this repository outside the baseline block, or changing a file in one, except this card's own worktree
  - Deleting or renaming a branch, a tag or a remote ref; git gc, git prune, git stash, git reset, git clean and git checkout -f anywhere
  - git worktree remove --force before check C7 has passed for that worktree; a second --force; git worktree unlock
  - Treating exit code 0, missing output, UNKNOWN or a timeout of scripts/live-work.ps1 as proof that a worktree is idle
  - A ruling the owner did not give in the session; a missing ruling stops the card
  - Pushing a baseline branch to origin
  - A change by hand under .aidlc/, a change under scripts/, .claude/, .github/ or android/, a change to CLAUDE.md, or any change to the AIDLC repository
non_goals:
  - "The three goals that are not DONE (g-20260925112601-012c7e, g-20261014091214-314b46, g-20261117003816-2171ee) and the unreleased lease files under .aidlc/leases; the aidlc CLI owns that state (AIDLC issue 358)"
  - "The folder D:/wt/MyInspection/c-wt-archive-20261117; _local/handoff-c-wt-archive.md states when to delete it"
  - "Deleting the archive root or any kept branch; the owner decides that later"
  - "The four kept branches named after cards that are still todo (T0-R3-DIFF-INPUT-TRUST, T2-GHOST-EDGE-OVERLAY, T3-PDF-RENDER-DEVICE, T3-PDF-TEXT-METRICS-OPS); the lane that starts such a card decides about its old branch"
acceptance:
  - "A1 [R1][R2][R3][R4][R5][R6] The DoD prints [DOD-PASS] with the number of removed and kept worktrees (dod)."
  - "A2 [R7] Attempt evidence holds, for each removed worktree, the file count of the expanded listing taken before the removal and the equal line count of its manifest (reviewer-verified against the diff)."
  - "A3 [R8] Attempt evidence holds one line for each removed worktree with the observed value of checks C1 to C7 (reviewer-verified against the diff)."
  - "A4 [R9] Attempt evidence quotes the owner's words and their date for the 38 rulings (reviewer-verified against the diff)."
  - "A5 RED first - on base the DoD exits 1 with [DOD-FAIL] rulings has 0 lines, expected 38; the exit code and the line are in Attempt evidence."
dod_command: node -e "const fs=require('fs'),cp=require('child_process'),cr=require('crypto');const C='specs/tasks/T0-STALE-WORKTREE-CLEANUP.md',H='f1f5112e0885587e857e48e0e11065a52cafbec64d974ec1e57c600395563b57',A='D:/wt/MyInspection/worktree-archive-20261211';const N=String.fromCharCode(10),R=String.fromCharCode(13),S=String.fromCharCode(92);const f=m=>{console.log('[DOD-FAIL] '+m);process.exit(1)};const g=a=>{try{return cp.execFileSync('git',a,{encoding:'utf8',maxBuffer:1<<26,stdio:['ignore','pipe','ignore']})}catch(e){f('git '+a.join(' ')+' failed')}};const sha=b=>cr.createHash('sha256').update(b).digest('hex');const k=p=>p.split(S).join('/').toLowerCase();const lines=t=>t.split(R).join('').split(N);const L=lines(fs.readFileSync(C,'utf8'));const blk=n=>{const a=L.indexOf('~~~text '+n);const b=L.indexOf('~~~',a+1);if(a<0||b<0)f('block '+n+' is missing or not closed');return L.slice(a+1,b)};const B=blk('baseline'),U=blk('rulings');if(B.length!==38||sha(B.join(N))!==H)f('the baseline block differs from its registered text');if(U.length!==38)f('rulings has '+U.length+' lines, expected 38');const live=new Set(lines(g(['worktree','list','--porcelain'])).filter(l=>l.startsWith('worktree ')).map(l=>k(l.slice(9))));if(!live.size)f('git worktree list printed no worktree');let rm=0;B.forEach((b,i)=>{const p=b.split('|')[0],h=b.split('|')[1],u=U[i].split('|');if(u[0]!==p)f('rulings line '+(i+1)+' does not name '+p);if(!g(['for-each-ref','--count=1','--contains',h,'refs/heads','refs/remotes','refs/tags']).trim())f('no branch or tag holds the head of '+p);if(u[1]==='keep'&&u.length===2)return;if(u[1]!=='remove'||u.length!==3)f('the ruling of '+p+' is neither keep nor remove with a manifest hash');const D=A+'/'+('0'+(i+1)).slice(-2),M=D+'/manifest.txt';if(!fs.existsSync(M)||sha(fs.readFileSync(M))!==u[2])f('the manifest of '+p+' is missing or differs from its ruling line');for(const l of lines(fs.readFileSync(M,'utf8'))){if(!l)continue;const a=l.indexOf('|'),c=l.indexOf('|',a+1),F=D+'/files/'+l.slice(c+1);if(a<0||c<0||!fs.existsSync(F))f('archive file missing for '+p+' - '+l.slice(c+1));const d=fs.readFileSync(F);if(String(d.length)!==l.slice(a+1,c)||sha(d)!==l.slice(0,a))f('archive file differs from the manifest of '+p+' - '+l.slice(c+1))}if(live.has(k(p))||fs.existsSync(p))f(p+' is ruled remove and still exists');rm++});console.log('[DOD-PASS] '+rm+' worktrees removed, '+(38-rm)+' kept, every head held by a ref')"
dod_exit: 0
dod_assert: The node check finds the baseline block equal to its registered text by SHA-256 and one keep or remove line for each of its 38 worktrees. It finds every baseline head held by a branch or a tag. For each remove line it finds the manifest equal to the SHA-256 of the line, every listed file archived with the listed size and SHA-256, and the worktree absent from git worktree list and from disk. A git command that fails makes it fail. It prints [DOD-PASS]. On base it exits 1 with [DOD-FAIL] rulings has 0 lines, expected 38.
review_gate: codex {verdict:pass}
budget: 50
tdd: true
hygiene: R4 by hand, one mutant at a time, each must make the DoD exit 1; the section Mutants lists the nine mutants and where each one runs. Restore the copy before the next mutant.
doc_sync: None after merge. The aidlc loop does not run post-merge.ps1 r5 or update docs/TASK-BOARD.md.
---

# T0-STALE-WORKTREE-CLEANUP

## Deliverable
The repository has 38 worktrees besides the main checkout.
The owner rules keep or remove for each one.
The run removes the ones ruled remove and loses no commit and no unsaved file.
The only tracked change is this card: its rulings block and its evidence.

## Why
The newest head commit among the 38 is from 2026-11-05. The others are from August to October 2026.
`scripts/live-work.ps1` ran out of its time budget on 23 of them at session start on 2026-12-10.
Four of them hold branches named after cards that are still todo.

## Facts read on 04299a84 (2026-12-11)
- `git worktree list --porcelain` lists 39 worktrees: the main checkout and the 38 of the baseline block. No entry is locked.
- Every baseline head is held by a branch or a tag. `git for-each-ref --count=1 --contains <head> refs/heads refs/remotes refs/tags` prints a ref for each.
- Every commit in the HEAD reflog of every baseline worktree is held by a branch or a tag.
- No baseline worktree has an unmerged path or a path with both a staged and an unstaged change.
- `git worktree remove` keeps the branch of the worktree. It deletes the directory with its ignored files.
- 11 worktrees hold modified or untracked files (third baseline field, from `git status --porcelain=v1 --untracked-files=normal`).
- 26 worktrees hold ignored entries that are not build output (fourth baseline field, from `git status --porcelain=v1 --ignored=traditional`). The entries are `.review/`, `_local/`, `task_plan.md`, `findings.md` and `progress.md`.
- 30 worktrees hold unsaved files of either kind. A plain removal would delete them.
- Rows 02, 04, 06, 14 and 23 hold nested git repositories under `_local/` or `.review/`. `git status` prints one entry for each, whatever its file count. `.review/registration-stage/` of row 23 holds 686 files.
- The ignored files that are not build output count 70,764 files and 3,214 MB over the 38 worktrees. Row 06 holds 59,120 of them and 2,953 MB.
- The other ignored entries are `android/.gradle/`, `android/.kotlin/`, `android/build/`, `android/core/build/` and `android/app/build/`.
- `scripts/live-work.ps1` does not scan ignored files. It prints UNKNOWN when a probe fails and still exits 0.
- Rows 01 to 06 are under `C:/Users/Admin/.codex/worktrees`, the worktree folder of the Codex app.
- No baseline branch has an open pull request. Two have a merged one: PR 464 (row 09) and PR 272 (row 18).

## Terms
- Build output: ignored files under `android/.gradle/`, `android/.kotlin/`, `android/build/`, `android/core/build/` and `android/app/build/`. Gradle writes them again on the next build.
- Unsaved files of a worktree: its modified tracked files, its untracked files, and its ignored files that are not build output.
- Expanded listing: the unsaved files with every directory entry of `git status` replaced by all files under it. Hidden files and the files of nested `.git` folders count.
- Archive root: `D:/wt/MyInspection/worktree-archive-20261211`. It is outside the repository and outside every worktree.
- Numbered folder: the two-digit row number of the worktree in the baseline block, `01` to `38`, under the archive root.
- Manifest: the file `manifest.txt` in the numbered folder. Each line is `SHA-256|size in bytes|relative path` of one file of the expanded listing, in UTF-8 with LF line ends, sorted by path.
- Files folder: the folder `files` in the numbered folder. It holds each listed file under its relative path.

## Baseline
Each line is `path|head|modified and untracked count|ignored entry count`. The DoD pins this block by SHA-256.
The two counts record the state on 2026-12-11. The DoD does not read them.

~~~text baseline
C:/Users/Admin/.codex/worktrees/0e68/MyInspection|01c7cc25b3ccdb6f0c9bdc4acd36f1603ed53b2d|0|0
C:/Users/Admin/.codex/worktrees/2007/MyInspection|73307c5f91e45588aee0b06e06366e2a616ceea6|0|1
C:/Users/Admin/.codex/worktrees/69a9/MyInspection|3e67ba716fe9b5c16ff37df8c7e0af6f3d80d845|0|1
C:/Users/Admin/.codex/worktrees/808c/MyInspection|4f3d527f44343d739f1c7d831235375965c6287c|0|1
C:/Users/Admin/.codex/worktrees/ee94/MyInspection|01c7cc25b3ccdb6f0c9bdc4acd36f1603ed53b2d|0|0
C:/Users/Admin/.codex/worktrees/f739/MyInspection|3e67ba716fe9b5c16ff37df8c7e0af6f3d80d845|0|4
D:/Projects/MyInspection/runtime/local-master-reconcile-audit|e12ae7885684a71926d717098092eabfb601d48a|0|0
D:/Projects/MyInspection/runtime/td2-r3-verify|17984f0d9d4f5ebb17216b434e0786b7fec7cbe0|2|0
D:/wt/MyInspection/aidlc-init|b8fd8cf9f1a519ab1bba6a1d1765f3479de0b3dc|0|0
D:/wt/MyInspection/ci-diag-39c072e2|39c072e2c8bff313ecbfbf6ed80b8caa7599ae8a|2|0
D:/wt/MyInspection/lane-a-control|2937b7f5343ea12d910fd44e6aa9d466f8fa4e22|0|0
D:/wt/MyInspection/lessons-cold-recall-closeout|a47d07fa9d1b10d1ef5bf1a72093abfc249e8b2c|0|1
D:/wt/MyInspection/logging-remote-scope|0a4d1fe41a1232ace1fc18bec65d6d135eb20e6a|3|1
D:/wt/MyInspection/scaffold-history/T0-R3-DIFF-INPUT-TRUST-legacy-20260909|ceb2685e9e3ada76a503377584d512c0c6d2af4d|3|4
D:/wt/MyInspection/scaffold-history/T0-SELFTEST-PAGED-PERF-legacy-20260909|d9da183d0225aade383f7d581fb00c463667685a|2|5
D:/wt/MyInspection/scaffold-history-20260908/T0-RECEIPT-LOSS-FAIL-CLOSED|c53ec489f7bb4b89dbe81ec7273deb037bd2e65d|0|1
D:/wt/MyInspection/scaffold-history-20260908/T0-REVIEW-LOW-RISK|aabb6ce8c6df10940492dc71ffb4b659da2a6781|0|2
D:/wt/MyInspection/scaffold-history-20260908/T0-SELFTEST-SCAFFOLD-ONLY|487960eaf956873b495612d6f10dcfc0db4a1041|3|0
D:/wt/MyInspection/T0-CI-CARD1-MIN|740d6e7be33c3cf08e4ec9af5ee4c73ae7841258|0|0
D:/wt/MyInspection/T0-CI-HARDENING-MATRIX|2ce7aa0fe84066ad61fc2168fd6e9df7d9981e1a|0|1
D:/wt/MyInspection/T0-CI-SPLIT-STAGING|961c4681618c9298598061ed0db751b27347eb9d|4|0
D:/wt/MyInspection/T0-RECEIPT-AUTH-RED|ceb2685e9e3ada76a503377584d512c0c6d2af4d|1|1
D:/wt/MyInspection/T0-RECEIPT-LOSS-SPLIT-DESIGN|4495fae854777eb4592d0b5223a9981de13f0ac4|0|1
D:/wt/MyInspection/T0-RECONCILE-LESSONS-PATTERN-FIXTURE|94dfbe58ee4c70e13581ae3eab957ad7f1e7f87c|0|4
D:/wt/MyInspection/T0-REMOTE-ROUND3-REQUESTS-EVIDENCE|e0ec8ca5b1e15eed4fc26a3e1ca6e3b9ec5dc16f|0|2
D:/wt/MyInspection/T0-REMOTE-ROUND45-CONTRACT-EVIDENCE|17dcb96c33ca66f8c71ff293ff2e3a213b8a0dc5|0|1
D:/wt/MyInspection/T0-ROUND45-DELIVERY-CLOSEOUT|c97567d6ac96fe6c5bd0e192f8ecde505f299a8c|0|2
D:/wt/MyInspection/T0-SHIP-REVIEW-BASE-BUNDLE|90a8eaca6863fdc93987081a1b4626c9f2ecbe7c|0|1
D:/wt/MyInspection/T2-GHOST-EDGE-OVERLAY|396d5bcc1916df54be0708ad28e3649f21efbc2a|2|1
D:/wt/MyInspection/T3-PDF-MEASUREMENT-BINDING-PARKED-20261004|3e67ba716fe9b5c16ff37df8c7e0af6f3d80d845|7|3
D:/wt/MyInspection/T3-PDF-RENDER-DEVICE|01c7cc25b3ccdb6f0c9bdc4acd36f1603ed53b2d|0|4
D:/wt/MyInspection/T3-PDF-TEXT-METRICS-OPS|f794daf93d0ad10232a2a56e7bdc3500e29e7cc4|0|1
D:/wt/MyInspection/T3-PDF-TYPOGRAPHY-CONTRACT|792cb4cd3427b9806fda4083b2a335cb72538608|0|0
D:/wt/MyInspection/T4-COMPLIANCE-ENGINE-R5-DOCSYNC|10400ba46c4bd6a3386f97ea6fc559adc3748aa9|0|0
D:/wt/MyInspection/T4-DESIGN-SYMBOL-CHROME|4baacc61f396d15e14e76fd96d97172f0a60cefe|0|1
D:/wt/MyInspection/T4-SCHEDULE|9a74125b00cf46e63ee2932c9bc8ee555c168253|0|1
D:/wt/MyInspection/T4-SCHEDULE-REMINDER|a0ed8da4ed2f374a48ddeef9de146f9be2696d7d|0|1
D:/wt/myinspection-task-loop-fast-patch-20260910|2221a41895f86d2fcb2c8d79dbeb920ac7532e43|5|1
~~~

## Proposed rulings
The proposal is remove for all 38. The owner confirms it or names the rows to keep.
A remove ruling states three things: no session still writes to the worktree, its build output may be deleted, and its unsaved files go to the archive root.
The archive of all 38 takes about 3,214 MB. Row 06 takes 2,953 MB of it.
- Every baseline head stays on a branch or a tag, so a removal loses no commit.
- Rows 29, 31 and 32 are the worktrees of the todo cards T2-GHOST-EDGE-OVERLAY, T3-PDF-RENDER-DEVICE and T3-PDF-TEXT-METRICS-OPS. Rows 29 and 32 hold commits that are not on master.
- Row 30 is parked PDF work with seven modified or untracked files.

## Rulings
The run writes one line per baseline row, in baseline order: `path|keep` or `path|remove|<SHA-256 of its manifest>`.

~~~text rulings
~~~

## Checks before a removal
Each check must pass for the worktree before the run removes it.
A check that fails or cannot run stops the card for that worktree. The owner then rules keep or resolves the cause.
- C1. `git -C <path> rev-parse HEAD` prints the baseline head.
- C2. A branch or a tag holds every commit of the worktree's HEAD reflog and of its refs under `refs/worktree` and `refs/bisect`.
- C3. `git --no-optional-locks -C <path> status --porcelain=v1` shows no unmerged path and no path with both a staged and an unstaged change.
- C4. `git worktree list --porcelain` shows no `locked` line for the worktree.
- C5. The newest modification time among the files of the expanded listing and the files `HEAD`, `index` and `logs/HEAD` of the worktree's git directory is older than 48 hours.
- C6. `scripts/live-work.ps1` names no change newer than 48 hours in the worktree. Its exit code 0, a missing line, UNKNOWN and a timeout prove nothing; C5 is the proof.
- C7. The manifest line count equals the file count of the expanded listing, and each manifest line matches its archived file by size and SHA-256.

## Steps for one worktree ruled remove
1. Build the expanded listing. Run `git --no-optional-locks -C <path> status --porcelain=v1 -z --ignored=traditional --untracked-files=all`. Drop build output and deleted files. Replace each directory entry by all files under it. A listing that fails stops the card for that worktree.
2. Run checks C1 to C6.
3. Write the manifest from the files of the expanded listing. Copy each listed file to the files folder under its relative path.
4. Run check C7 against the archived copies.
5. Run `git worktree remove <path>`. Add `--force` once only when the worktree holds modified or untracked files.
6. Check that `git worktree list` and the disk no longer show the path, and that a branch or a tag still holds the baseline head.
7. Write the rulings line with the SHA-256 of the manifest.

## Mutants (hygiene)
All mutants run in a scratch folder that holds a copy of the card at `specs/tasks/`, with `GIT_DIR` set to this repository.
First the unchanged copy with 38 keep lines must print `[DOD-PASS]`. Then each mutant must make the DoD exit 1 with the named check.
1. Change one character of a baseline line: the SHA-256 check fails.
2. Delete one rulings line: the count check fails.
3. Swap two rulings lines: the order check fails.
4. Write an unknown word in place of keep: the ruling check fails.
5. Set `GIT_DIR` to an empty folder: the DoD fails on the git command.

Mutants 6 to 9 use the DoD text with a scratch archive root in place of the archive root.
The scratch archive holds a crafted manifest and files folder for one row. That row is ruled remove with the manifest hash.
6. Leave the crafted archive unchanged: the worktree still exists, so the absence check fails.
7. Change one character of the manifest: the manifest hash check fails.
8. Change one byte of an archived file: the file check fails.
9. Delete one archived file: the file check fails.

## Size estimate
The rulings block adds 38 lines. The budget of 50 leaves 12 lines for corrections.
The PR summary and Attempt evidence do not count against the budget.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: `[DOD-PASS] <n> worktrees removed, <m> kept, every head held by a ref`

## PR summary
### What
The stale worktrees of the repository are removed or kept by owner ruling. This card records the ruling for each of the 38.

### Why / Intent
The worktrees date from August to November 2026. They slow the live-work probe and hold branches named after cards that are still todo.

### How / Behaviour
The run checks each worktree, archives its unsaved files with a manifest, verifies the copies, then removes it. Branches stay. The DoD checks the baseline, the rulings, the heads, the manifests and the archived files.

### System impact
The only tracked change is this card. The removals change local worktree state on the owner's machine.

### Security
No secrets and no code. Archived `_local/` and `.review/` files stay on the local disk under the archive root.

### Tests and review
The DoD node check and nine mutants. R3 reviews the candidate.

### Risk
A removal deletes ignored files. The checks, the verified archive and the owner ruling cover that risk.

### Ownership
The aidlc loop owns this card. The repository owner gives the rulings.

### Docs
None.
