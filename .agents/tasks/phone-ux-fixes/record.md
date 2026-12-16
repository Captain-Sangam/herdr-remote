# Council record: phone-ux-fixes

## Roster

| Name | Kind | Model | Role | Terminal | Tab |
| --- | --- | --- | --- | --- | --- |
| phone-ux-fix-a1 | codex | gpt-6.3-astra | debater | t1zx | adopt:tb:t1zx |
| phone-ux-fix-a2 | claude | fable | debater | t1zy | adopt:tb:t1zy |
| phone-ux-fix-impl | claude | claude-opus-5-5 | implementer | t201 | (renamed phone-ux-fix-impl) |
| phone-ux-fix-r1 | codex | gpt-6.3-astra | reviewer | t20x | adopt:tb:t20x |
| phone-ux-fix-r2 | claude | fable | reviewer | t20y | adopt:tb:t20y |

Space: `sp109071480f725b0640c239c25f4455cf` (herdr-remote).

Invocation: `/council plan using astra 6.3 and fable` with this task: "the app in the transcript view when i type a message i dont see the final reply, when i send a new message then the last reply is visible, no issues on the lvie screen / No option to create new tabs or spaces / in the usage tab in the app, show it like the UI here. show much time left rather than when the reset is / Some input like multi select and text are mac only. Make them native. Open them up as a pop up if more space is needed on screen. I dont want to come running back / In transcript view even now some things i type shows up with words/characters around it. live view is good."

Interpreted as: `plan`, roster `codex with gpt-6.3-astra and claude with fable` ("astra 6.3" is the Codex model `gpt-6.3-astra`, which is in the Codex model list and is the configured default; "fable" is the Claude alias). Default two rounds.

## Implement invocation

Invocation: `/council implement using opus5.5`

Interpreted as: `implement`, plan `.agents/tasks/phone-ux-fixes/plan.md` (the folder's plan; no `--plan` given), implementer `claude` with model `claude-opus-5-5` ("using opus5.5" read as the implementer, since `implement` takes no roster), no `--worktree`. The user did not answer the `--no-daemon` question; the plan's recommended default applies, written into the plan as "Decisions before implementation (2026-12-15)".

## Review invocation

Invocation: `/council review`, then the user's follow-up "Review it using Astra and Fable."

Interpreted as: `review`, roster `codex with gpt-6.3-astra and claude with fable` ("Astra" read as the same gpt-6.3-astra as the plan roster), no notes, no `--autofix` (the gate applies). Base `d27db05aa087b7e9c415e4043afb686474933e0f` (the HEAD in `implement/before.md`; `main` is the current branch, so the default base gives an empty diff). Plan: `plan.md` in this folder. Before preflight, the task folder was committed as `b327ab3` per AGENTS.md. Preflight exception: `design/directions.html` is untracked outside `.agents/`; it belongs to the user's other Codex session, is not in the diff and is not read by reviewers; it stays, and its hash is in the baseline. Diff excludes `.agents/`.

## Paths

- Task folder: `/Users/zeus/code/herdr-remote/.agents/tasks/phone-ux-fixes/`
- Scratch: `/private/var/folders/t4/c_98fx1d1z3_z4nxc5xnf3t40000gn/T/council.t2YM8dP7Xr`
- Repo `herdr-remote`: `/Users/zeus/code/herdr-remote`, branch `main`, HEAD `d27db05aa087b7e9c415e4043afb686474933e0f`
- Plan file: `/Users/zeus/code/herdr-remote/.agents/tasks/phone-ux-fixes/plan.md`
- Review diff: `$S/herdr-remote.diff.patch` (base d27db05, HEAD b327ab3, `.agents/` excluded)
- Report file: `/Users/zeus/code/herdr-remote/.agents/tasks/phone-ux-fixes/review.md`

## Stages

- 2026-12-15 03:25 plan: started. Brief written, waiting for approval.
- 2026-12-15 03:28 brief approved by the user as written ("approved"), with the defaults for items 2, 3 and 5.
- Baseline `baseline-debate.md`: HEAD d27db05, one untracked file outside `.agents/`: `design/directions.html` (not there at session start; not ours, left alone).
- Debaters started: phone-ux-fix-a1 (t1zx), phone-ux-fix-a2 (t1zy). Both idle.

## Round 1 (2026-12-14T22:00:01Z to 22:02:44Z)

- Tree check after the round: HEAD and diff hash unchanged. `design/directions.html` changed (c1c8bdc8 to 680f7537, mtime 03:31:15). Cause: the user's own Codex session t1zw ("herdr-remote / 2", task "Create six standard design versions") writes it; its screen shows `cat > design/directions.html`. Neither debater's transcript mentions the file. Not a debater write; the stage goes on. Later checks exclude this file.
- **phone-ux-fix-a1 (codex, gpt-6.3-astra), confidence 85.** Item 1: proven defect is no recovery from a stale final fetch (done then turn, events-probe.jsonl:39-40; poll stops on done; one turn fetch); wants one lifecycle loop, 1 s working then 1/2/5 s idle capped at 5 s, serialized fetches. Item 2: one `POST /v1/launch` with a space id or a recent-folder token, enum agent to fixed argv, task separate, focus false, request claims and rate limit. Item 3: app only, rename windows, countdown on minute boundaries. Item 4: one guarded key per toggle (hash covers check boxes; batching breaks SR-6); text in two guarded steps: the digit, then an explicit text submission against the text-field screen's new hash with a callerless forced paste; probe markers first; view-only on ambiguity. Item 5: anchored paste framing with matching ids, keep prefix and suffix, whole hc envelope gives a sender. Counted 453 paste records, 440 whole, 13 with text around; no length or origin rule.
- **phone-ux-fix-a2 (claude, fable), confidence 72.** Item 1: same cause, inferred; trailing reloads at +1, +2, +4 s plus one on screen start; rejects a permanent poll (60 KiB/s) and a daemon signal. Item 2: `GET /v1/recent`, `POST /v1/spaces`, `POST /v1/spaces/{id}/tabs`; agent enum, space from fresh ls, folder equal to a fresh recent entry, cleanMessage, focus false, request id, rate limit, audit. Item 3: same as a1. Item 4: one key per toggle; text as key plus `terminal.send force:true` in one request, after a fresh read shows the field marker. Bottom sheet for questions, permissions inline. Item 5: only multi-line pastes get wrapped (claim); unwrap one block, keep text around; hc to a `from` field.
- **Agreements:** item 1 cause (no reload after a too-early turn reload), app-side fix; item 2 enum agent, fixed argv, fresh-ls checks, request guard, new ADR and SR-2 change; item 3 app only; item 4 one guarded key per toggle, probe first, forced paste needs an ADR; item 5 daemon unwrap with matching ids, raw on any miss, optional `from`.
- **Disputes:** (a) item 1 endless loop with back-off vs bounded trailing reloads; (b) item 4 text in one request vs two; (c) item 2 one launch endpoint with tokens vs three endpoints with folder equality; (d) item 5 which records get wrapped.
- **Verified by the orchestrator:** events-probe.jsonl:39-40 shows done then turn. `mergeTail` returns null when an older page lands after a newer one, so overlapping fetches can drop the newest item (supports a1's serialize point). SR-6 says "One user action causes at most one key press or one message": a one-request digit plus paste is two inputs from one action, so a2's text design breaks SR-6 as written; a1's two-step design keeps it. 453 of 453 paste records have exactly one open and one close tag. Of 31 phone sends since 20 Nov, 30 arrived plain (4 of them multi-line) and 1 long multi-line send arrived wrapped, so a2's "multi-line only" rule is false and a1's "no origin rule" stands; the fix does not depend on it. `herdr-app ls` spaces have `folder`; `recent` is 20 `{name, folder}`. Material3 is a dependency (build.gradle.kts:48). Herdr's own Codex launcher runs plain `codex`, which shows terminal text only (interfaces.md:180-191).
- **Decisions so far (draft at debate/draft.md):** (a) endless loop with back-off plus a mutex, turn reload dropped; (b) two-step text; (c) three endpoints with folder equality (no token state, no union); (d) unwrap regardless of origin. New: Codex argv `["codex","--no-daemon"]`; `herdr-app do` with one JSON object; questions always in a bottom sheet.

## Round 2 (2026-12-14T22:07:30Z to 22:08:23Z)

- Tree check: HEAD d27db05 and diff hash unchanged; only `.agents/tasks/phone-ux-fixes/` and the user's `design/directions.html` untracked.
- **phone-ux-fix-a1, confidence 94.** Conceded three endpoints and folder equality. Accepts dropping the turn reload with a stale Live header model as the cost; mutex through publication is enough, serialize `loadOlder` too. `--no-daemon` correct (hc --skill) but needs an explicit exception to the brief; bare env applies only to the CLI subprocess, the core keeps its login env. Plan check: limit is runes not bytes, refuse line breaks and tabs; blank-line normalization changes typed text, use framing newlines only and test quoted pairs; overlap/resume/Live tests for step 1; step 4 must probe a real forced paste and document the dispatch race; update the fake (ignores force); `approvable` must exclude the text field (Models.kt:81-82, WatchService.kt:312); extend `rebuild` for creation; refresh the open space screen; SR-6 is line 165.
- **phone-ux-fix-a2, CONSENSUS, confidence 80.** Conceded all three challenges (no evidence for a 4 s bound; one-request text breaks SR-6; multi-line rule was a guess). Plan check: `rebuild` skips a new audit action so a retry after restart makes a second tab; tab is the Next key and cleanMessage keeps it; runes not bytes; no test for criterion 2; key the loop on `working`; doc omissions (architecture.md:71, :326; the Chat hint at AgentScreen.kt:285-290); run Rule 8 and the settle loop after the forced send; `--no-daemon` contradicts the approved brief, raise as a user question. Assumptions: trust prompt in a new folder; 60 KiB each 5 s is about 43 MB an hour.
- **Verified by the orchestrator:** SR-6 at product.md:165; `rebuild` filters to `decision` and `message` (actions.go:66); `cleanMessage` keeps `\n` and `\t`, limit by `utf8.RuneCountInString` (actions.go:583-617); `approvable = actionable && options.isEmpty()` (Models.kt:81-82) and the alert adds Approve and Deny on it (WatchService.kt:312); the fake refuses blocked sends and ignores force (fake_test.go:136-184); architecture.md:70 lists `force: false`, :326 the prompt card; testing.md:43 proves no `force: true`; header model from the transcript page (AgentScreen.kt:106, :124); the Chat hint at AgentScreen.kt:285-290.

## Final resolution

- Both agents agreed with the draft's decisions after round two. No third round: no open fact would change a decision.
- Every plan-check point was accepted and is in the plan: runes and tab refusal (decision 5), framing-newline rule and quoted-pair test (decision 11), mutex covering `loadOlder` (decision 2), loop keyed on `working` (decision 1), overlap test (step 1), real forced-paste probe and race note (step 4), fake update, Rule 8 and settle loop, doc lines (step 5), `approvable` (decision 7, step 6), Chat hint removal (step 6), `launch` in `rebuild` and restart-retry test (decision 10, step 7), open space screen refresh (step 8), SR-6 line.
- Orchestrator changes after the agents' check, stated in the plan's verification status: idle reload each 30 s in place of 5 s (a2's 43 MB/h figure); the turn-change reload stays (a1's stale Live header point, harmless with the mutex). The schedule is 1, 3, 8, 18 s then 30 s.
- Held open for the user: `codex --no-daemon` vs the approved "no extra flags" (both agents asked for it). Recommended default `--no-daemon`, non-blocking.
- Disputes resolved: (a) endless back-off loop, a2 conceded; (b) two-step text, a2 conceded on SR-6; (c) three endpoints, a1 conceded; (d) no origin rule, a2 conceded.
- 2026-12-15 03:41 plan: ended. Outcome: plan written, one non-blocking user question, text answer gated on the step 4 probe.

## Timing

| Stage or round | Start (UTC) | End (UTC) | Duration |
| --- | --- | --- | --- |
| Brief (written, then approved) | 2026-12-14T21:55Z | 2026-12-14T21:58Z (approval) | about 3 min with the user |
| Round 1 | 2026-12-14T22:00:01Z | 2026-12-14T22:02:44Z | 2 min 43 s |
| Round 2 | 2026-12-14T22:07:30Z | 2026-12-14T22:08:23Z | 53 s |
| Implementer turn | 2026-12-14T22:20:06Z | 2026-12-14T22:34:05Z | 14 min |
| Implementer second turn | 2026-12-15T08:51:19Z | 2026-12-15T09:10:54Z | 20 min |
| Implementer third turn | 2026-12-15T14:14:36Z | 2026-12-15T14:21:17Z | 7 min |
| Plan stage total | 2026-12-14T21:55Z | 2026-12-14T22:11Z | about 16 min |
- 2026-12-15 03:52 implement: started. Before state in `implement/before.md` (HEAD d27db05, index empty). The user's Codex t1zw is working in the same checkout on `design/directions.html`; the implementer is told to leave files it did not change alone.
- 2026-12-15 03:54 implementer phone-ux-fix-impl (claude, claude-opus-5-5, t201) started idle; prompt `implement/prompt.md` sent through implement.sh.
- Implementer turn: 2026-12-14T22:20:06Z to 22:34:05Z (14 min), status answered, report `implement/report.md`: STATUS blocked at step 5. Steps 1 to 4 done (e441056, f4a2afe, 89596ba, 4d0fa12) plus as-built 87eec53.
- Stop cause: Claude Code 2.1.346 changed the question and permission screens (`Ask ·` header, lowercase `esc to cancel`, "Chat about this" gone). The daemon's markers (`actions.go:213`, `:351`) match no prompt, so all phone approvals and answers are view-only today (pre-existing). A forced paste plus Enter submits a single choice also from the plain question screen; a multi-select has no text-field screen (paste fills the last option, Enter moves to Submit). No phone on adb, so no on-phone checks.
- 2026-12-15 04:10 implement: ended, `outcome: blocked at step 5` (`implement/verification.md`). Orchestrator checks: daemon tests ok (84 s), app tests rerun 32/0 and build ok, format ok, commits in scope, no attribution lines.
- 2026-12-15 user: "approved, resume the implementer" (recommendations 1 to 4: markers for 2.1.346 as step 4b, single-choice text marker, multi-select text marker, steps 7 and 8 in the same turn). Written into the plan as "Decisions before resuming (2026-12-15)", with a probe-based rule for the multi-select Next key. The phone is still not on adb.
- 2026-12-15 implement, second turn: started. Before state in `implement2/before.md`. Prompt `implement2/prompt.md` sent to phone-ux-fix-impl (same pane, t201).
- Implementer second turn: 2026-12-15T08:51:19Z to 09:10:54Z (20 min), report `implement2/report.md`: STATUS blocked at step 7. Done: 82ee64c (decisions), af6ef79 (4b), e75e27f (5), 2ac75ee (6), e9d63b5 (as-built). Step 7 code uncommitted in the tree. Finding: herdr-app runs `zsh -lic '"$@"; exec "$0" -li' zsh claude <task>`, so a task starting with `-` is a flag (tested with `--version`). Multi-select Next is still `tab`; a one-question multi-select ends with Enter on the Mac.
- Orchestrator checks on a clean `git archive` of e9d63b5: daemon tests ok (84 s), app 33 tests 0 failures and build ok, format ok (real checkout). `implement2/verification.md`: `outcome: blocked at step 7`.
- 2026-12-15 19:44 user chose option 1 for the first message (refuse a leading dash, plus `--` before the task where a probe shows the CLI accepts it). Written into the plan as "Decision on the first message (2026-12-15)".
- 2026-12-15 19:45 implement, third turn: started. Before state in `implement3/before.md`. Prompt `implement3/prompt.md` to phone-ux-fix-impl (t201).
- Implementer third turn: 2026-12-15T14:14:36Z to 14:21:17Z (7 min), report `implement3/report.md`: STATUS done. 8fd7ec4 (decision), da35f16 (step 7, ADR 0031), 5897b43 (step 8), 38488fa (as-built). Probe: both `claude --` and `codex --no-daemon --` take the task as a prompt, `--version` included. Daemon installed after da35f16. Step 9 not run (no phone on adb).
- 2026-12-15 19:55 implement: ended, `outcome: done` with the limit that no phone check ran (`implement3/verification.md`). Orchestrator checks: daemon tests ok (85 s), app 33 tests 0 failures and build ok (rerun-tasks), format ok, install after the step 7 commit, no attribution lines, task folder commits only `plan.md`.
- 2026-12-16 review: started. Baseline `baseline-review.md`. Notes, matrix (private) and checklist in `review/`. Reviewers started: phone-ux-fix-r1 idle; phone-ux-fix-r2 stopped at Claude Code's trust dialog for the scratch folder (`--add-dir`), reported to the user.

## Review round 1 (2026-12-15T18:56:29Z to 19:00:04Z)

- Tree check: HEAD b327ab3 unchanged; `design/directions.html` hash unchanged (fa647896); only my own `record.md` edit and review files under `.agents/` changed.
- **phone-ux-fix-r1 (codex, gpt-6.3-astra):** ten findings. Text-field marker too loose (whole-block hint, label prefix, no numbering check; S9); answer bound to the newest prompt, not the shown one, and AnswerField text kept across prompts (S9); identical blocks share a hash (S8); bracket labels become check boxes (S7); launch dismissal loses the result and invites a duplicate (S7); notes hidden behind the sheet (S6); schedule drift by fetch time (S5); new space list depends on the agent-set reload (S5); UTF-16 truncation (S5); old app shows Approve and Deny on the field (S4). Completeness: steps 1, 4b, 5, 6, 8 partial because of those findings; 9 missing.
- **phone-ux-fix-r2 (claude, fable):** seven findings. Multi-select field has no cursor check, so with the cursor on Submit the paste plus Enter may submit (S5); launch sheet stays live after a result, second tap starts a second agent (S3); notes hidden behind the sheet (S3); every herdr-app error is outcome_unknown (S2); CancellationException caught in refresh flashes an error (S1); old 2.1.295 field screen not recorded (S3); launch dismissal cancels the call (S2). Notes: bracket labels, old app Approve/Deny. Completeness: all delivered except step 8 partial and step 9 missing.
- **Verified by the orchestrator:** textField reads "enter to submit" from the whole block and matches "Type something" by prefix (actions.go:325-332), input is set without a valid option list (:397-402); the multi branch has no cursor check (:332); act() reads `_prompt.value` at tap time (AgentViewModel.kt:291) and AnswerField state is not keyed (AgentScreen.kt:399); PaneNote renders under the modal sheet (AgentScreen.kt:182-183); the launch runs in the sheet scope and Start is live after a result (ListScreens.kt:290, :368, :385-392); any `[x] ` label becomes a check box (actions.go:306-308); refresh catches Exception including CancellationException (AgentViewModel.kt:83). Identical-block hashing is the ADR 0021 design, unchanged.
- **Proposed:** fix list F1 (marker, requirement miss), F2 (multi cursor, plan drift), F3 (bind to shown prompt), F4 (notes in sheet), F5 (launch sheet duplicates), F6 (verified glyphs only). Known issues: r1-7, r1-8, r1-9, r1-10, r2-4, r2-5, r2-6. Dismissed: r1-3 (pre-existing design).
- Round 2 sent with these verdicts.

## Review round 2 (2026-12-15T19:02:42Z to 19:03:13Z)

- Tree check: HEAD b327ab3; `design/directions.html` unchanged.
- **phone-ux-fix-r1:** accepts F3; amends F1 (include the old unpunctuated "Type something", match the real footer), F2 (positive evidence of the cursor on a numbered option; excluding Submit misses Next), F4 (render before the loading and view-only returns), F5 (block swipe, Back, scrim; rotation still loses the result; keep state outside the sheet), F6 (also confirm multi-select structure). Raises r1-7 and r1-8 to requirement misses; r1-3 to a known issue (L1 S7, predates the change). Accepts the other known issues.
- **phone-ux-fix-r2:** amends F1 (input strict, but keep the options drop broad so a wrapped hint fails closed; test options before the drop), F3 (key the draft on the turn, not the hash, or a multi-select draft is lost at each toggle); accepts F2 (names the unprobed cursor-on-field-line state), F4 (one place only), F5 (bounded by about 25 s), F6, all known issues and the r1-3 dismissal. No new findings.
- **Resolved by the orchestrator:** F1 with both amendments. F2 as positive cursor evidence on a numbered option other than the field line. F3 draft keyed on turn and question text (turn alone keeps text across the two questions of one dialog, since the turn does not change between them). F4 with both amendments. F5 blocking dismissal and closing on success; rotation recorded as a known issue (no rotation lock in the manifest; L1 S5). F6 with the structure check. r1-8 accepted as a requirement miss (plan step 8 says reload the spaces after a success; SpacesScreen passes no onStarted) and added to the fix list. r1-7 kept as a known issue: the As built note records the reading of the schedule, so it is not silent, and the drift is the fetch time (r1's dissent recorded). r1-3 deferred as predating the change.
- Report written: `review.md` (7 findings to fix, 7 known issues, 1 deferred). Gate: waiting for the user.
- 2026-12-16 gate: the user selected "all 7" (findings 1 to 7). Pre-turn check: index empty, HEAD b327ab3 = reviewed HEAD. Fix turn `review/fix1/` sent to phone-ux-fix-impl (t201), with an install after the last commit.
- Fix turn fix1: 2026-12-15T19:06:02Z to 19:15:41Z (10 min), report `review/fix1/report.md`: all seven done. fb9d466 (1), 5ba6af6 (2), e9eef86 (3), fd66978 (4), 90093e3 (5), a8755be (6), f2098e4 (7). Install after the last commit. Commits in scope, no attribution, nothing in the task folder. Finding 7 exempts the old layout's unboxed "Chat about this".
- Fix baseline `baseline-review-fix1.md` (HEAD f2098e4). Fix check (round 3) sent to both reviewers with `$S/herdr-remote.fixes-only.patch` and `$S/herdr-remote.diff.fix1.patch`.
- Fix check, round 3 (2026-12-15T19:16:26Z to 19:17:02Z): phone-ux-fix-r2: all seven fixed, no regressions (ran the targeted question tests). phone-ux-fix-r1: 2, 3, 4, 6, 7 fixed; 1 not fixed (a single choice whose label is literally "[✔] Type something else" still gives input, since textField strips the box from the raw label); 5 regression r1-11 (UnreachableException, which is thrown only when no request was sent, disables Start as unknown; L4 S3).
- Verified by the orchestrator: textField's multi branch uses `strings.CutPrefix(o.Label, "[✔] ")` independent of `o.Checked`; `action()` throws UnreachableException only when no SentMark started (net/Api.kt:207-232), and the launch sheet sets `unknown = e !is ApiException` (ListScreens.kt:388-392). Both go to fix2.
- Orchestrator checks at f2098e4: daemon tests ok (88 s), app 34 tests 0 failures, build ok (rerun-tasks), format ok; install 00:45:05 after the f2098e4 commit (00:45:01), LaunchAgent running.
- Fix turn fix2 sent (pre-turn: index empty, HEAD f2098e4 = HEAD left by fix1): items A (finding 1 gap) and B (regression r1-11).
- Fix turn fix2: 2026-12-15T19:18:10Z to 19:20:41Z (3 min): 8ccf9d1 (A), d971ffe (B), install after the last commit.
- Fix check 2, round 4 (2026-12-15T19:21:15Z to 19:21:36Z): both reviewers: A fixed, B fixed, no regressions.
- Orchestrator checks at d971ffe: daemon tests ok (85 s), app 34 tests 0 failures, build ok, format ok; install 00:50:07 after the d971ffe commit (00:50:05). No phone on adb.
- 2026-12-16 review: ended. Report `review.md` Status filled in; "## Review (2026-12-16)" note appended to `plan.md` (uncommitted, with `review.md`, the review folder, both baselines and this record).

## Timing, review stage

| Stage or round | Start (UTC) | End (UTC) | Duration |
| --- | --- | --- | --- |
| Review round 1 | 2026-12-15T18:56:29Z | 2026-12-15T19:00:04Z | 3 min 35 s |
| Review round 2 | 2026-12-15T19:02:42Z | 2026-12-15T19:03:13Z | 31 s |
| Fix turn 1 | 2026-12-15T19:06:02Z | 2026-12-15T19:15:41Z | 9 min 39 s |
| Fix check 1 (round 3) | 2026-12-15T19:16:26Z | 2026-12-15T19:17:02Z | 36 s |
| Fix turn 2 | 2026-12-15T19:18:10Z | 2026-12-15T19:20:41Z | 2 min 31 s |
| Fix check 2 (round 4) | 2026-12-15T19:21:15Z | 2026-12-15T19:21:36Z | 21 s |
| Phone check, locked (implement4) | 2026-12-16T06:45:41Z | 2026-12-16T06:47:17Z | 1 min 36 s |
| Phone check (implement5) | 2026-12-16T06:49:10Z | 2026-12-16T07:08:56Z | 19 min 46 s |
- 2026-12-16 the user connected the phone (SM-S942B, USB). Step 9 phone check sent to phone-ux-fix-impl as `implement4/` (check only: no code, no commits; results in `implement4/phone-check.md`, screenshots in `$S/phone-shots/`).
- Phone-check turn implement4: 2026-12-16T06:45:41Z to 06:47:17Z: app built at d971ffe and installed ("Success"); the app stopped at its fingerprint prompt on the cold start, so no check ran (STATUS blocked at step 9). No probe, tab or space made. Waiting for the user to unlock the app.
- 2026-12-16 the user unlocked the app ("fingerprint is provided"). Phone check resumed as `implement5/` (same rules, results over `implement4/phone-check.md`).
- Phone-check turn implement5: 2026-12-16T06:49:10Z to 07:08:56Z (20 min): all 14 checks pass (`implement4/phone-check.md`, 25 screenshots in `$S/phone-shots/`). The orchestrator viewed 05-usage, 12-multiline, 15-multi-toggled and 19-single-field: they match the report. Clean-up: probe t211, test tab t212, test space t213 closed. Observations: check boxes not toggleable for TalkBack; new-space sheet marks all entries sharing a folder; sender label truncated; Claude Code trust saved for the scratch probe folder. `review.md` sections 7 and 8 and the plan's Review note updated (uncommitted).
