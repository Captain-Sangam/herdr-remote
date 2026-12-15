outcome: blocked at step 5

# Verification: phone-ux-fixes implement

Checked by the orchestrator on 2026-12-15, at HEAD `87eec53` (base `d27db05`).

## What was checked

1. `git status --porcelain`: only untracked files. The task folder files (brief, record, debate, implement, baseline) and `design/directions.html`, which belongs to the user's other Codex session. No uncommitted change from a step.
2. `git log d27db05..HEAD`: five commits, conventional messages, no attribution lines.
   - `e441056` fix(app): step 1
   - `f4a2afe` feat(transcript): step 2
   - `89596ba` feat(app): step 3
   - `4d0fa12` docs(interfaces): step 4 probe facts
   - `87eec53` docs: as-built note
   - Files per commit are inside each step's scope. From the task folder, only `plan.md`.
3. Checks run by the orchestrator:
   - `cd daemon && go test ./...`: `ok herdr-remote/daemon 84.123s`.
   - `./gradlew testDebugUnitTest --rerun` (no cache): build successful, 32 tests, 0 failures, including `TranscriptLoaderTest` and `UsageStateTest`. `assembleDebug`: successful.
   - `scripts/format.sh --check`: exit 0.
4. As built note: present at the end of `plan.md`. It covers steps 1 to 4, the assumptions, the deviation (no phone checks) and what is left.
5. Step checks: the unit and daemon tests ran (above). The phone checks of steps 1 to 3 did not run: `adb devices` lists no device. The daemon was installed and runs (`launchctl` state running). The app is built and not installed.

## The stop at step 4, verified

- `hasMarkers` needs `Esc to cancel` with a capital E (`daemon/actions.go:213`), and the question check needs `Esc to cancel` or `Submit answers` and options under a tab header (`daemon/actions.go:351`, `questionBlock`). The probe facts in `docs/interfaces.md` show `esc to cancel` in lowercase and an `Ask · …` header in Claude Code 2.1.346. So, per the code, no Claude Code prompt is actionable from the phone today. This predates the task.
- The probe found that a forced paste and Enter also submits a single-choice answer from the plain question screen, and that a multi-select shows no text-field screen. The plan's section 8 names the first as a stop condition.
- Not verified by the orchestrator: the probe screens themselves (no second probe was run).

## Discrepancies

None between the report and the evidence.

## Steps left

5, 6 and 9 need new decisions (markers, text-answer rule). 7 and 8 are independent of questions and were not started because of the stop rule. 9 also needs the phone on `adb`.
