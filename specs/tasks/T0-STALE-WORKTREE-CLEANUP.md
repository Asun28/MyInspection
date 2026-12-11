---
id: T0-STALE-WORKTREE-CLEANUP
title: The 38 stale worktrees listed on 2026-12-11 are removed or kept by owner ruling, with every head held by a ref and every unsaved file archived and verified
status: merged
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
C:/Users/Admin/.codex/worktrees/0e68/MyInspection|remove|e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
C:/Users/Admin/.codex/worktrees/2007/MyInspection|remove|0dba2525e232a785886b526258abf452a081b3b1034534c479beacf7f7f99058
C:/Users/Admin/.codex/worktrees/69a9/MyInspection|remove|c7f62b6744920ae49ab2b12b7de0674e04351ebc7ceadd510ee6441a1dd46a96
C:/Users/Admin/.codex/worktrees/808c/MyInspection|remove|e05835636ddc97440a569538b7efb18ab9b79bee757ff21798a16af6491fe124
C:/Users/Admin/.codex/worktrees/ee94/MyInspection|remove|e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
C:/Users/Admin/.codex/worktrees/f739/MyInspection|remove|679fce5716a740993191c8ed64f71d4d050fc0816050896239842ec872e0bc80
D:/Projects/MyInspection/runtime/local-master-reconcile-audit|remove|e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
D:/Projects/MyInspection/runtime/td2-r3-verify|remove|3c3f768a3ca3efcbe27a61dcfe3da920991fcb2c3e75f56bbaa7671a32e03661
D:/wt/MyInspection/aidlc-init|remove|e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
D:/wt/MyInspection/ci-diag-39c072e2|remove|fa1ad22f4fe7c7fc6baff22d857e89cc1824ac940bbfa54fae2009248bc61dad
D:/wt/MyInspection/lane-a-control|remove|e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
D:/wt/MyInspection/lessons-cold-recall-closeout|remove|ed935bb93fcebe25a81d7d99afa5c66eb1ab67a89e4008de2e74b5ae30a5d87c
D:/wt/MyInspection/logging-remote-scope|remove|7726fdf8c9d30f646d22c3cf3c96d4e9754ef03ad0ade87254e6ea9567c5e5b5
D:/wt/MyInspection/scaffold-history/T0-R3-DIFF-INPUT-TRUST-legacy-20260909|remove|8c99400632ee67f6c6a41bc92cb09ba2d3cff3491ec8e6a2038466e74577a133
D:/wt/MyInspection/scaffold-history/T0-SELFTEST-PAGED-PERF-legacy-20260909|remove|e0650c78c93d35d6e4d906488913e071e1257f13d967be9e8c1a7e114b8e99bf
D:/wt/MyInspection/scaffold-history-20260908/T0-RECEIPT-LOSS-FAIL-CLOSED|remove|266e4b99f99dff0870a559290aa8ce06003ff92a50abeb4ee4e57d0b185f2d58
D:/wt/MyInspection/scaffold-history-20260908/T0-REVIEW-LOW-RISK|remove|241ec4fe850e7869b9fc68810ec28b6fa03a08964cd272a9fc8da7007d784cf6
D:/wt/MyInspection/scaffold-history-20260908/T0-SELFTEST-SCAFFOLD-ONLY|remove|24788f5fb0af47710dca4dbf2d7a56709642678850bd86f525c3245df03c856c
D:/wt/MyInspection/T0-CI-CARD1-MIN|remove|e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
D:/wt/MyInspection/T0-CI-HARDENING-MATRIX|remove|44b01f3a0123cbafb8911d867cc3bb19c3de87e284aef134469fff09ebd059ff
D:/wt/MyInspection/T0-CI-SPLIT-STAGING|remove|621847ff0ac604587a33f21e0face2612f86c721c16061b67fb8a8896fe13d2f
D:/wt/MyInspection/T0-RECEIPT-AUTH-RED|remove|b3762ab98f6f95c703ab1adb921f854c8cac71edcd7a2bccd50e938feb79dc71
D:/wt/MyInspection/T0-RECEIPT-LOSS-SPLIT-DESIGN|remove|a09609b7841dc97f2f0c2d4278389bff8d3d778714a8572d188288cdc37d795c
D:/wt/MyInspection/T0-RECONCILE-LESSONS-PATTERN-FIXTURE|remove|405aa76214bfb26ed6f31b8d87ea8047eb68f151a962f32b837893d795f0d086
D:/wt/MyInspection/T0-REMOTE-ROUND3-REQUESTS-EVIDENCE|remove|b77cd7ceae3edb13c317a88263625416a7f8c0cad07b5da1e5d67a51e9525cb1
D:/wt/MyInspection/T0-REMOTE-ROUND45-CONTRACT-EVIDENCE|remove|b9bf799d4905ddfb462feddd5ae4ea3b5dd4aa4dfe2802c907eac1f77ccf06c2
D:/wt/MyInspection/T0-ROUND45-DELIVERY-CLOSEOUT|remove|0da0f38a246023aacfa0e0c05f2089574276a8f6354c9edf9ed36222c0638884
D:/wt/MyInspection/T0-SHIP-REVIEW-BASE-BUNDLE|remove|45f046dcd073b5d3706c7e9d3714ad4195db90197f91674847f2a4c92c131e53
D:/wt/MyInspection/T2-GHOST-EDGE-OVERLAY|remove|773ca8a7ed4b9473920e7b7575c37ced9ddd6af32492a32d9b3d51e11721e66a
D:/wt/MyInspection/T3-PDF-MEASUREMENT-BINDING-PARKED-20261004|remove|7c85de4bbad90851f4b5834c550f1b157d7b2ee2091a4e667d92b92b2eb96e86
D:/wt/MyInspection/T3-PDF-RENDER-DEVICE|remove|76631e701a56c260bc8aa70b365f0817a7bf48d8957e8d326ca7b56702702194
D:/wt/MyInspection/T3-PDF-TEXT-METRICS-OPS|remove|5cecf3d088871fd3ad172462599bbf5a2df9c8a15be4d4951ea286cdf4337d63
D:/wt/MyInspection/T3-PDF-TYPOGRAPHY-CONTRACT|remove|e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
D:/wt/MyInspection/T4-COMPLIANCE-ENGINE-R5-DOCSYNC|remove|e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
D:/wt/MyInspection/T4-DESIGN-SYMBOL-CHROME|remove|092c169f8e1c1b3541f2ce54db2353771f029356ab58b189291d6a9201009ab5
D:/wt/MyInspection/T4-SCHEDULE|remove|05c8d097697a6ee04ee12526fec40bae4185adfb34996df2d00164b678941edb
D:/wt/MyInspection/T4-SCHEDULE-REMINDER|remove|92448d0b539a57a3a6775cf4bc34d6b59a41a1874ca3135963eb9562c1305863
D:/wt/myinspection-task-loop-fast-patch-20260910|remove|9aecb2a61cb80a9b3dba627fd93492d24c4277e82d7778632b9b9fa9447da428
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

## Attempt evidence
Attempt 1, goal g-20261211084510-227cb6, worktree `D:\wt\MyInspection\T0-STALE-WORKTREE-CLEANUP`, branch base d07ac2e9.

Attempt 2, after R3 decision 1 and the owner amendment ce64dd34: 2e95a103 merges master into the branch. The merge
changes only the first forbid line of this card file. The repair adds the section R3 decision 1 and corrects point 3
of the section Points the steps did not cover.

| Item | Proof | Result |
| --- | --- | --- |
| A1 | the `dod_command` under cmd.exe from the card worktree root, with this evidence in the card file | `[DOD-PASS] 38 worktrees removed, 0 kept, every head held by a ref`, exit 0 |
| A2 | the columns Listing files and Manifest lines of the table Removals | equal in each of the 38 rows; 70,918 files in total |
| A3 | the columns C1 to C7 of the table Removals | each check passed for each of the 38 rows before its removal |
| A4 | the section Owner ruling | the owner's words `remove all`, 2026-12-11 |
| A5 | the section RED | exit 1, `[DOD-FAIL] rulings has 0 lines, expected 38` |

### RED (A5)
On d07ac2e9 the card file had SHA-256 7a5886e61befdce8ceb589a9309c519d98022469a3993b80d7ca31c63777a227 and an empty rulings block.
The `dod_command` under cmd.exe from the card worktree root exited 1 at 2026-12-11T08:48:04Z.
Its output was `[DOD-FAIL] rulings has 0 lines, expected 38`.

### Owner ruling (A4)
The owner gave the ruling in the Claude Code session that ran this card, session id 00e90d90-01c3-4583-bc48-9e2670b73a6e.
The session had asked for one of two replies: `remove all`, or `remove all, keep row 06`.
The owner's words at 2026-12-11T08:41:03Z (2026-12-11 21:41 NZDT) were: `remove all`
That is a remove ruling for each of the 38 baseline rows, row 06 included.

### Removals (A2, A3)
The run removed row 01 alone at 2026-12-11T09:02:52Z. It removed rows 02 to 38 in baseline order from 09:03:24Z to 09:15:14Z.
- Listing files: the file count of the expanded listing taken before the archive. A second listing, taken after the
  archive and before the removal, was equal to it in paths, sizes and modification times for each row.
- C1: `git -C <path> rev-parse HEAD` against the baseline head, before the archive and again before the removal.
- C2: the commits in the HEAD reflog file and under `refs/worktree` and `refs/bisect`, then how many of them no branch or
  tag holds. The held set is `git rev-list --branches --remotes --tags`, 3,844 commits. 37 HEAD reflog files were empty.
- C3: the counts from `git --no-optional-locks -C <path> status --porcelain=v1`.
- C5: the newest modification time among the listing files and `HEAD`, `index` and `logs/HEAD` of the git directory.
- C6: `scripts/live-work.ps1 -BudgetSec 300` at 09:02:52Z probed every worktree. It printed no UNKNOWN line, no
  `[LIVE-WORK]` line for a baseline row, and `[LIVE-WORK-STALE] count=29`.
- C7: the manifest lines whose archived file, read back from the archive root, has the listed size and SHA-256.
- Removal: `git -C D:/Projects/MyInspection -c core.longpaths=true worktree remove <path>`, with `--force` once for each of
  the 11 rows that held modified or untracked files.

| Row | Listing files | Manifest lines | C1 head | C2 commits, not held | C3 unmerged, both | C4 | C5 newest change (UTC) | C6 | C7 matched | Removal |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 01 | 0 | 0 | equal | 0, 0 | 0, 0 | not locked | 2026-11-05T07:26:36Z | no line | 0 of 0 | plain, exit 0 |
| 02 | 3644 | 3644 | equal | 0, 0 | 0, 0 | not locked | 2026-11-05T07:26:36Z | no line | 3644 of 3644 | plain, exit 0 |
| 03 | 43 | 43 | equal | 0, 0 | 0, 0 | not locked | 2026-11-05T07:26:36Z | no line | 43 of 43 | plain, exit 0 |
| 04 | 2241 | 2241 | equal | 0, 0 | 0, 0 | not locked | 2026-11-05T07:26:36Z | no line | 2241 of 2241 | plain, exit 0 |
| 05 | 0 | 0 | equal | 0, 0 | 0, 0 | not locked | 2026-11-05T07:26:36Z | no line | 0 of 0 | plain, exit 0 |
| 06 | 59120 | 59120 | equal | 0, 0 | 0, 0 | not locked | 2026-11-05T07:26:36Z | no line | 59120 of 59120 | plain, exit 0 |
| 07 | 0 | 0 | equal | 0, 0 | 0, 0 | not locked | 2026-11-05T07:26:36Z | no line | 0 of 0 | plain, exit 0 |
| 08 | 2 | 2 | equal | 0, 0 | 0, 0 | not locked | 2026-11-05T07:26:36Z | no line | 2 of 2 | with --force, exit 0 |
| 09 | 0 | 0 | equal | 2, 0 | 0, 0 | not locked | 2026-11-05T07:27:25Z | no line | 0 of 0 | plain, exit 0 |
| 10 | 2 | 2 | equal | 0, 0 | 0, 0 | not locked | 2026-11-05T07:26:36Z | no line | 2 of 2 | with --force, exit 0 |
| 11 | 0 | 0 | equal | 0, 0 | 0, 0 | not locked | 2026-11-05T07:26:36Z | no line | 0 of 0 | plain, exit 0 |
| 12 | 1 | 1 | equal | 0, 0 | 0, 0 | not locked | 2026-11-05T07:26:36Z | no line | 1 of 1 | plain, exit 0 |
| 13 | 7 | 7 | equal | 0, 0 | 0, 0 | not locked | 2026-11-05T07:26:36Z | no line | 7 of 7 | with --force, exit 0 |
| 14 | 837 | 837 | equal | 0, 0 | 0, 0 | not locked | 2026-11-05T07:26:36Z | no line | 837 of 837 | with --force, exit 0 |
| 15 | 13 | 13 | equal | 0, 0 | 0, 0 | not locked | 2026-11-05T07:26:36Z | no line | 13 of 13 | with --force, exit 0 |
| 16 | 5 | 5 | equal | 0, 0 | 0, 0 | not locked | 2026-11-05T07:26:36Z | no line | 5 of 5 | plain, exit 0 |
| 17 | 24 | 24 | equal | 0, 0 | 0, 0 | not locked | 2026-11-05T07:26:36Z | no line | 24 of 24 | plain, exit 0 |
| 18 | 3 | 3 | equal | 0, 0 | 0, 0 | not locked | 2026-11-05T07:26:36Z | no line | 3 of 3 | with --force, exit 0 |
| 19 | 0 | 0 | equal | 0, 0 | 0, 0 | not locked | 2026-11-05T07:26:36Z | no line | 0 of 0 | plain, exit 0 |
| 20 | 3 | 3 | equal | 0, 0 | 0, 0 | not locked | 2026-11-05T07:26:36Z | no line | 3 of 3 | plain, exit 0 |
| 21 | 4 | 4 | equal | 0, 0 | 0, 0 | not locked | 2026-11-05T07:26:36Z | no line | 4 of 4 | with --force, exit 0 |
| 22 | 3 | 3 | equal | 0, 0 | 0, 0 | not locked | 2026-11-05T07:26:36Z | no line | 3 of 3 | with --force, exit 0 |
| 23 | 3490 | 3490 | equal | 0, 0 | 0, 0 | not locked | 2026-11-05T07:26:36Z | no line | 3490 of 3490 | plain, exit 0 |
| 24 | 4 | 4 | equal | 0, 0 | 0, 0 | not locked | 2026-11-05T07:26:36Z | no line | 4 of 4 | plain, exit 0 |
| 25 | 782 | 782 | equal | 0, 0 | 0, 0 | not locked | 2026-11-05T07:26:36Z | no line | 782 of 782 | plain, exit 0 |
| 26 | 2 | 2 | equal | 0, 0 | 0, 0 | not locked | 2026-11-05T07:26:36Z | no line | 2 of 2 | plain, exit 0 |
| 27 | 239 | 239 | equal | 0, 0 | 0, 0 | not locked | 2026-11-05T07:26:36Z | no line | 239 of 239 | plain, exit 0 |
| 28 | 132 | 132 | equal | 0, 0 | 0, 0 | not locked | 2026-11-05T07:26:36Z | no line | 132 of 132 | plain, exit 0 |
| 29 | 5 | 5 | equal | 0, 0 | 0, 0 | not locked | 2026-11-05T07:26:36Z | no line | 5 of 5 | with --force, exit 0 |
| 30 | 10 | 10 | equal | 0, 0 | 0, 0 | not locked | 2026-11-05T07:26:36Z | no line | 10 of 10 | with --force, exit 0 |
| 31 | 87 | 87 | equal | 0, 0 | 0, 0 | not locked | 2026-11-05T07:26:36Z | no line | 87 of 87 | plain, exit 0 |
| 32 | 200 | 200 | equal | 0, 0 | 0, 0 | not locked | 2026-11-05T07:26:36Z | no line | 200 of 200 | plain, exit 0 |
| 33 | 0 | 0 | equal | 0, 0 | 0, 0 | not locked | 2026-11-05T07:26:36Z | no line | 0 of 0 | plain, exit 0 |
| 34 | 0 | 0 | equal | 0, 0 | 0, 0 | not locked | 2026-11-05T07:26:36Z | no line | 0 of 0 | plain, exit 0 |
| 35 | 3 | 3 | equal | 0, 0 | 0, 0 | not locked | 2026-11-05T07:26:36Z | no line | 3 of 3 | plain, exit 0 |
| 36 | 3 | 3 | equal | 0, 0 | 0, 0 | not locked | 2026-11-05T07:26:36Z | no line | 3 of 3 | plain, exit 0 |
| 37 | 3 | 3 | equal | 0, 0 | 0, 0 | not locked | 2026-11-05T07:26:36Z | no line | 3 of 3 | plain, exit 0 |
| 38 | 6 | 6 | equal | 0, 0 | 0, 0 | not locked | 2026-11-05T07:26:36Z | no line | 6 of 6 | with --force, exit 0 |

After the removals:
- At 09:15:43Z, `git worktree list` printed two entries: the main checkout and the worktree of this card.
- None of the 38 baseline paths exists on disk.
- The archive root holds 38 numbered folders: 70,918 archived files (3,224 MB), 38 manifests and one `links.txt`.

### Points the steps did not cover
1. Files that `git status` does not print. It prints no path that has a `.git` component. Row 06 held 24 such files under
   `_local/round3-policy-evidence-index-projection-bb1f9/inputs/source-package/projection-git/.git/`. The run built each
   listing from the command of step 1. It then added every file on disk that was not a tracked path, not build output
   and not yet listed. Row 06 gave 59,096 files from the command and 24 from the disk walk. The sum, 59,120, is the
   count of the section Facts. The disk walk added no file in the other 37 rows.
2. Junctions. Row 02 held five junctions named `junction-root`. Each pointed to the folder `producer` beside it, inside
   the worktree. `git status` lists the files through each junction, so the archive holds them as plain copies. The file
   `02/links.txt` under the archive root records the five links. git 2.56.1.windows.1 does not delete a junction: for
   row 02, `git worktree remove` exited 0 and left the five junctions and 13 empty folders on disk. The run then deleted
   those five links and 13 folders. No regular file was left. Deleting a junction does not touch its target. No other
   baseline worktree held a link of any kind.
3. Scratch experiments. Before the first baseline removal, the run removed three worktrees of two throwaway
   repositories that it had made in the scratch folder of the session. The rehearsal of the run script archived 51 of
   51 files, removed two worktrees and kept both branches. An earlier experiment removed one worktree. The first
   forbid line of 324418d4 had no exception for them. The section R3 decision 1 gives the paths, the impact and the
   owner's adjudication.

### R3 decision 1 and the owner's adjudication (F1)
R3 decision 1 on 324418d4 blocked with one finding, F1, class removal-outside-baseline.
F1 says that the rehearsal removed worktrees outside the baseline block, which the forbid list did not allow.
F1 holds for the forbid list of 324418d4: its first line had no exception for a test worktree.

The removals outside the baseline block, all on 2026-12-11 and all before the first baseline removal:
- 08:58:33Z, experiment `rmtest`. `git init` made the repository `rmtest\repo`. The run added one worktree,
  `rmtest\wt1`, and removed it with `git worktree remove`. By 08:59:58Z it had deleted the two junctions and three
  empty folders that git left.
- 09:00:30Z to 09:00:44Z, rehearsal `rehearsal`. `git init` made the repository `rehearsal\repo`. The run added the
  worktrees `rehearsal\wtA` and `rehearsal\wtB` and removed both with the run script.
- Both folders are under `C:\Users\Admin\AppData\Local\Temp\claude\s\076792945177\scratchpad`, the scratch folder
  of the session.

Impact:
- The run made both repositories and the three worktrees itself, at most two minutes before it removed them. They
  held only files that the run wrote.
- Neither repository shares an object or a ref with this repository. Neither is inside this repository or inside a
  worktree of it.
- The preflights of 08:51:46Z and 09:00:59Z each found all 38 baseline worktrees in `git worktree list` and on disk.
  The experiments ran between them.
- The run made no removal outside the baseline block after 09:00:44Z.

Owner adjudication. The session put F1 to the owner with three replies: accept and amend, accept and keep the card
text, or do not accept.
The owner's choice at 2026-12-11T10:18:38Z was: `Accept and amend (Recommended)`
The text of that choice was: `You accept the test. I change the forbid line to read 'a worktree of this repository outside the baseline block', as Codex asked, then send the card to its second and last review.`

Amendment. Commit ce64dd34 on master changes the first forbid line to `Removing or moving a worktree of this
repository outside the baseline block, ...`. `aidlc card amend` recorded it as revision 1 at 2026-12-11T10:20:40Z.
Commit 2e95a103 merges it into this branch.

### Mutants (hygiene)
The mutants ran at 2026-12-11T08:48:35Z, before the first removal, because mutant 6 needs a baseline worktree on disk.
The run changed only the rulings block, this section and the PR summary, so the DoD text is the text the mutants ran.
The unchanged copy with 38 keep lines exited 0 with `[DOD-PASS] 0 worktrees removed, 38 kept, every head held by a ref`.

| Mutant | Exit | Output |
| --- | --- | --- |
| 1 baseline character changed | 1 | `[DOD-FAIL] the baseline block differs from its registered text` |
| 2 one rulings line deleted | 1 | `[DOD-FAIL] rulings has 37 lines, expected 38` |
| 3 two rulings lines swapped | 1 | `[DOD-FAIL] rulings line 1 does not name C:/Users/Admin/.codex/worktrees/0e68/MyInspection` |
| 4 unknown ruling word | 1 | `[DOD-FAIL] the ruling of D:/Projects/MyInspection/runtime/local-master-reconcile-audit is neither keep nor remove with a manifest hash` |
| 5 `GIT_DIR` set to an empty folder | 1 | `[DOD-FAIL] git worktree list --porcelain failed` |
| 6 remove ruling, archive good, worktree on disk | 1 | `[DOD-FAIL] D:/Projects/MyInspection/runtime/local-master-reconcile-audit is ruled remove and still exists` |
| 7 manifest character changed | 1 | `[DOD-FAIL] the manifest of D:/Projects/MyInspection/runtime/local-master-reconcile-audit is missing or differs from its ruling line` |
| 8 archived file byte changed | 1 | `[DOD-FAIL] archive file differs from the manifest of D:/Projects/MyInspection/runtime/local-master-reconcile-audit - a.txt` |
| 9 archived file deleted | 1 | `[DOD-FAIL] archive file missing for D:/Projects/MyInspection/runtime/local-master-reconcile-audit - sub/b.txt` |

## PR summary
### What
The owner ruled remove for each of the 38 stale worktrees. This card records the 38 rulings and the evidence of the run.

### Why / Intent
The worktrees dated from August to November 2026. They slowed the live-work probe. Four held branches named after cards that are still todo.

### How / Behaviour
The run checked each worktree, archived its unsaved files with a manifest, verified the copies, then removed it. Branches stay. The archive holds 70,918 files (3,224 MB) under `D:/wt/MyInspection/worktree-archive-20261211`. The DoD checks the baseline, the rulings, the heads, the manifests and the archived files.

### System impact
The only tracked change is this card. The removals changed local worktree state on the owner's machine.

### Security
No secrets and no code. Archived `_local/` and `.review/` files stay on the local disk under the archive root.

### Tests and review
The DoD node check and nine mutants. R3 decision 1 blocked on a rehearsal that removed three throwaway worktrees. The owner accepted the rehearsal and amended the forbid line.

### Risk
A removal deletes ignored files. The checks, the verified archive and the owner ruling cover that risk. The section Points the steps did not cover names three cases the run met.

### Ownership
The aidlc loop owns this card. The repository owner gives the rulings.

### Docs
None.
