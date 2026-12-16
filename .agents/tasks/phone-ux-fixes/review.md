# Review: phone-ux-fixes

## 1. Reviewed

- Repo `herdr-remote`, branch `main`. Base `d27db05` (the code before implementation), HEAD `b327ab3` (code HEAD `38488fa`; `b327ab3` only adds the council folder). The council folder `.agents/` is left out of the diff.
- Plan: `.agents/tasks/phone-ux-fixes/plan.md`, with its dated decision sections and three As built notes.

## 2. Completeness

- Delivered: steps 1 to 8. The reload loop and its lock, the paste and agent-message unwrap, the usage names and countdown, the probe facts, the matching of the Claude Code 2.1.346 screens, check boxes and the guarded text answer, the question sheet, and new tabs and spaces with the leading-dash refusal and `--`.
- Missing: step 9, the phone check. No phone was on `adb` in any turn. Criteria 1 and 3 to 9 hold in the code but were never checked on a device.
- Partial in detail: step 8 says "reload the spaces after a success", and the spaces screen does not (finding 2).

## 3. Findings to fix

Requirement misses first, then by score (likelihood × severity). The fix threshold is 12.

1. **The text-field check is looser than the plan's rule.** Requirement miss. In scope.
   - Where: `daemon/actions.go:325-332`, `:397-402`.
   - Evidence: the plan says the key hint must say `enter to submit`. The code looks for it anywhere in the block, matches the option label by the prefix "Type something", and sets `input` even when no valid option list was parsed. So a question whose own text holds "enter to submit", or a field where the Mac user typed text that starts with "Type something", can count as an empty field.
   - Scores: likelihood 2 (unusual wording or typed text), severity 5 (a paste on a screen that the rule did not check; the phone still holds that screen's hash).
   - Fix: set `input` only when the key hint line has `enter to submit`, the label is exactly a known placeholder ("Type something else", or the old "Type something" and "Type something."), and the option list parsed with no gap. Test the option list before the options are dropped. Keep the drop of option keys broad: drop them when `enter to submit` appears anywhere after the last option, so a wrapped hint fails toward no keys.
2. **A new space does not reload the spaces list on success.** Requirement miss. In scope.
   - Where: `android/.../ui/ListScreens.kt:154-166`, `:289`.
   - Evidence: plan step 8 says "After a success, reload the spaces". The spaces screen passes no `onStarted`, so the list changes only when the agent set changes. If that one fetch fails, the new space does not show.
   - Scores: likelihood 2, severity 3.
   - Fix: reload the spaces list after a `started` result, as the space screen already does.
3. **Warnings after an answer are hidden behind the question sheet.** In scope.
   - Where: `android/.../ui/AgentScreen.kt:182-183`.
   - Evidence: a note such as "Someone used the Mac at the same moment" renders in the screen under the modal sheet. The user sees nothing and may tap again.
   - Scores: likelihood 4 (any Mac input during an answer), severity 4.
   - Fix: while a question is open, render the note inside the sheet, above the loading and view-only returns, and in one place only.
4. **A multi-select text answer can paste with the cursor on Submit.** Plan drift. In scope, with a plan amendment.
   - Where: `daemon/actions.go:332`.
   - Evidence: the multi-select rule checks only that the "Type something" box is ticked. After the phone taps Next in a one-question multi-select, the cursor is on Submit, the box is still ticked, and the text box stays. The paste then presses Enter on Submit. The plan's rule rests on a probe where the cursor was on an option, and Enter only moved it to Submit.
   - Scores: likelihood 3 (two natural taps), severity 5 (a dialog may end with an answer the user did not review).
   - Fix: also require the cursor (`❯`) on a numbered option that is not the "Type something" line. A wrapped or unknown layout fails toward no text box.
5. **The launch sheet can start a second agent.** In scope.
   - Where: `android/.../ui/ListScreens.kt:290`, `:368`, `:385-392`.
   - Evidence: the request runs in the sheet's scope, so a dismissal during the call cancels it while the daemon still makes the tab, and the phone shows no result. After any result the sheet stays open and Start is live, and the unknown-outcome text talks about a transcript. A second tap makes a second agent, possibly with the same first message.
   - Scores: likelihood 3, severity 5 (two agents on the same task in the same folder).
   - Fix: no dismissal (swipe, Back or scrim) while busy; close the sheet on `started`; after `outcome_unknown` keep Start off and say to check Herdr on the Mac before starting again.
6. **An answer goes with the newest prompt, not the one the user saw.** In scope.
   - Where: `android/.../ui/AgentViewModel.kt:291`, `android/.../ui/AgentScreen.kt:399`.
   - Evidence: `act()` reads the prompt at tap time. If the prompt changed after the screen drew, the key or text goes with a hash the user never saw. The typed answer also stays in the text box when a two-question dialog moves to its next question (the turn does not change between questions).
   - Scores: likelihood 2, severity 6 (an answer to the wrong question).
   - Fix: pass the turn and hash of the drawn prompt into every approve, deny, answer and text call. Keep the typed draft per turn and question text, so it survives check box taps but not a new question.
7. **Any bracketed label becomes a check box.** In scope.
   - Where: `daemon/actions.go:306-316`.
   - Evidence: a single-choice label such as `[API] Migrate` shows as an unticked box with a Next key. A tap selects it at once and ends the dialog. The bracket rule predates this change, but the check box UI that makes it misleading is new.
   - Scores: likelihood 3, severity 4.
   - Fix: a box only for the glyphs `[ ]` and `[✔]`, and a multi-select only when every option has one.

## 4. Known issues, accepted

8. A reload that is cancelled when work starts or ends, or when the screen stops, shows a red error note until the next reload. `refresh` catches the cancellation (`ui/AgentViewModel.kt:83`). Likelihood 5, severity 2. A one-line rethrow fixes it.
9. The old app, still on the phone, shows Approve and Deny on a text-field screen. The daemon refuses them (`daemon/actions.go:539`). It ends when the new app is installed. Likelihood 3, severity 2.
10. Every `herdr-app` error is reported as `outcome_unknown`, also a fast failure such as Herdr not running (`daemon/launch.go:168-171`). Likelihood 3, severity 2.
11. A phone rotation during a launch loses its result, because the app has no rotation lock and the call runs in the sheet. Likelihood 1, severity 5.
12. The text-field screen of the old Claude Code 2.1.295 was never recorded. That version is no longer installed. Likelihood 1, severity 3.
13. The reload times shift by each fetch's duration: the waits are 1, 2, 5 and 10 s after each fetch, not reloads at exactly 1, 3, 8 and 18 s. A last record written more than about 8 s after the turn shows after the 10 s target. The As built note records this reading. Likelihood 1, severity 2.
14. The phone cuts a long text at 4000 UTF-16 units while typing, where the daemon counts 4000 code points. It shows in the field. Likelihood 1, severity 2.

## 5. Dismissed or deferred

- Two different questions whose dialogs look the same give the same block and hash. This is the block design of ADR 0021, unchanged here. The hash also covers the turn and the status message, and the consumed marker blocks a repeat (`daemon/actions.go:339-346`, `:575`). Deferred as an issue that predates this change (likelihood 1, severity 7).

## 6. Plan amendments

- Text answer, single choice: the marker is `enter to submit` in the key hint line, and the label is exactly a known placeholder ("Type something else", "Type something", "Type something."), with a parsed option list.
- Text answer, multi-select: also the cursor on a numbered option that is not the "Type something" line. The plan's premise ("Enter moves the cursor to Submit, nothing is submitted") holds only then.
- Check boxes: only the glyphs `[ ]` and `[✔]`, and only when every option has one.
- Every answer carries the turn and hash of the prompt the user saw.
- The launch sheet cannot be dismissed while busy, and closes on success.

## 7. Still open before release

- Done on 2026-12-16: the new app is installed and step 9 passed on the device (section 8).
- A Codex tab in a folder that Codex does not trust stops at Codex's trust dialog on the Mac. Not checked on the device (the new tab and space checks used Claude Code).

## 8. Status

The user selected findings 1 to 7. All seven are applied and confirmed. Final HEAD `d971ffe`.

- **Commits, one per finding:**
  - 1: `fb9d466` fix(daemon): set input only on an exact text-field screen
  - 2: `5ba6af6` fix(app): reload the spaces list after a new space starts
  - 3: `e9eef86` fix(app): show notes inside an open question sheet
  - 4: `fd66978` fix(daemon): need the cursor on an option for a multi-select text field
  - 5: `90093e3` fix(app): keep the launch sheet from starting a second agent
  - 6: `a8755be` fix(app): send the turn and hash of the prompt the user saw
  - 7: `f2098e4` fix(daemon): only box glyphs make a multi-select
- **Second fix turn**, after the first fix check:
  - `8ccf9d1` fix(daemon): count a multi-select field only from a parsed ticked box. Finding 1 still had a gap: a single choice whose label is literally `[✔] Type something else` gave a text field, because the check read the box from the raw label.
  - `d971ffe` fix(app): keep Start on when the Mac is not reachable. Finding 5's fix had treated "no endpoint reachable", where nothing was sent, as an unknown outcome and turned Start off.
- **Reviewers:** the first fix check confirmed 2, 3, 4, 6 and 7, and found the two gaps above. The second fix check confirmed both. No regressions are open.
- **Tests and lint**, run by the orchestrator at `d971ffe`:
  - `cd daemon && go test ./...`: `ok herdr-remote/daemon 85.107s`.
  - `./gradlew testDebugUnitTest assembleDebug --rerun-tasks`: build successful, 34 tests, 0 failures.
  - `scripts/format.sh --check`: exit 0.
- **Install:** the daemon was installed after `d971ffe` (binary 00:50:07, commit 00:50:05) and runs. The app is built and not installed. No phone is on `adb`.
- **Closing check**, criterion by criterion, at `d971ffe`:
  1. The last reply shows after a turn with no send: delivered in code. The reload times drift by the fetch time (known issue 13). Not checked on a device.
  2. One reload at a time, no older page wins: delivered, with a test.
  3. Paste wrapper: delivered, with tests.
  4. `<hc from>` as "X › body": delivered, with tests.
  5. Usage names and countdown: delivered, with tests.
  6. Check boxes that match the Mac, one key per tap: delivered in code (with finding 7). Not checked on a device.
  7. The text answer, its refusals, and no Approve or Deny on the field: delivered with the amended markers (findings 1 and 4, and the second fix turn), with tests. The old app still shows Approve and Deny there until the new app is installed (known issue 9). Not checked on a device.
  8. Questions in a sheet that scrolls and opens again: delivered in code (with finding 3). Not checked on a device.
  9. A tab and a space from the phone: delivered in code (with findings 2 and 5 and the second fix turn). The implementer's Mac check started both agents through the daemon. Not checked on a device.
  10. The refusals, including the leading dash, and only the two argument lists: delivered, with tests.
  11. One tab for a retried request, also after a restart: delivered, with a test.
- **Phone check (step 9), 2026-12-16:** the app at `d971ffe` was installed on the SM-S942B and unlocked by the user. All 14 device checks passed (`implement4/phone-check.md`, screenshots in the council scratch folder): a phone approval on the 2.1.346 screens (after the Mac-in-use guard waited for 10 s of idle), criteria 1, 3, 4, 5, 6 (multi-select and single choice), 7 (text answer in a single choice and a multi-select, no Approve or Deny on the field), 8, and 9 (new tab, new space, leading-dash refusal). The orchestrator looked at the usage, multi-line, multi-select and text-field screenshots. All probe agents, the test tab and the test space were closed.
- **Seen on the phone, not fixed:** the check boxes have no checked state for TalkBack (the row is clickable, not toggleable); in the new-space sheet, every recent entry that shares the chosen folder shows as selected (only the folder is sent); the sender label is cut short ("t201 pho…").
- **Left to the user:** known issues 8 to 14 are recorded and not fixed.
