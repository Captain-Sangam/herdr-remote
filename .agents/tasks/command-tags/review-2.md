# Review 2: command-tags

## 1. Reviewed

- Repo `herdr-remote`, branch `main`. Base `14601985` (the commit before the change), HEAD `6847a4a`. The diff leaves out `.agents/`.
- Plan: `.agents/tasks/command-tags/plan.md`, with its As built and Review sections.
- This is a fresh critique of the whole change, with new reviewers.

## 2. Completeness

- Delivered: steps 1 to 3, and acceptance criteria 1 to 9, 11 and 12.
  - Criterion 8 has known issue 2 (a summary that quotes `</summary>`).
  - Criterion 9 has the accepted non-ASCII whitespace issue from the first review.
- Partial, criterion 10: a message that is not one wrapper still matches when `<command-args>` sits inside the command message, and the user's words are lost (finding 1).
- A real-data check ran the parser over every non-`isMeta` user string record on this Mac. All 654 records that start with a known wrapper tag match: 464 task notices, 116 commands, 42 built-in outputs, 16 shell inputs and 16 shell outputs. None gives an empty item. 8 results are over 2000 bytes and are cut, as decision 4 says.
- Changes that no plan step explains: none. The review fixes are in the plan's Review section.

## 3. Findings to fix

### 1. Args nested inside the command message hide the user's words

- **Where:** `daemon/transcript.go:414-419` (`claudeWrapper`, the command case).
- **Problem:** the args span is removed before the message value is read. So a `<command-args>` pair inside the message value is gone before the "no `<` in the message" check runs.
- **Evidence:** `<command-message>Explain <command-args>a</command-args> please</command-message><command-name>/help</command-name>` gives the `user` `text` item `/help a`. The words "Explain" and "please" are lost.
- **Scores:** likelihood 1 (a user must start a message with a raw `<command-message>` tag that wraps an args pair; none of 116 real commands has this), severity 5 (user text silently replaced by a command).
- **Label:** requirement miss. Decision 2 and the step 1 invariant say a message that is not one wrapper shows raw and loses no text. The plan's Review section adds that the message value holds no `<`; this input gets past that rule. A requirement miss is fixed whatever its score.
- **Fix:** when `<command-args>` is present, it must be the last element: only whitespace may follow the last `</command-args>`. Every real command record puts the args last, in both tag orders. Args that quote tags still work, because the span still runs from the first open to the last close.
  - Rejected: read the name and message from the string before the args are removed. Args that quote a full `<command-message>…</command-message>` pair would then fail the "exactly one" count, and real `/council` args can quote these tags.
- **Test:** a new row in `TestTranscriptClaudeWrappers`: the input above stays unchanged.
- **Scope:** in scope.

## 4. Known issues, accepted

2. **A summary that quotes `</summary>` is cut short.** `<task-notification><summary>Background command "grep '</summary>' x" completed</summary></task-notification>` gives `Background command "grep '`. The summary ends at the first `</summary>` (`daemon/transcript.go:427-428`), as the plan's parse rule says. Only harness text is lost, never user text. It needs a background command whose description holds a literal `</summary>`, which is possible in this repo; none of 464 real notices has one. Likelihood 2, severity 3. Fix if wanted: not recognized when a second `</summary>` remains outside the body.
3. **Command and shell rows go through the app's markdown.** `<bash-input>ls **/*.go **/*.kt</bash-input>` becomes `! ls **/*.go **/*.kt`. The row's light markdown (`android/app/src/main/java/dev/herdrremote/ui/AgentScreen.kt:646`, ADR 0026) then makes the text between the `**` marks bold and drops the marks. Backticks go the same way. The raw text had the same markdown before this change, so it is not a regression. The fix is in the app (show `user` text that starts with `/` or `! ` as written), which this task excludes. Likelihood 2, severity 2. Follow-up.

## 5. Dismissed or deferred

- **`<local-command-stderr>` is not handled.** No real record on this Mac starts with this tag. The plan's shapes come from real records. If Claude Code writes it, it shows raw, as before.
- **ADR 0028 says "2000 characters", but the cut counts bytes.** The ADR uses the same wording as the API doc (`docs/api.md:51`). The code cuts every tool result the same way (`daemon/transcript.go:317`). No behaviour differs.

## 6. Plan amendments

- Step 1, command: when `<command-args>` is present, only whitespace may follow the last `</command-args>`.

## 7. Still open before release

- The phone check: install the daemon with `scripts/install.sh` (it restarts the daemon), then open a transcript that has a `/council` row. It needs the user and the phone.

## 8. Status

- **Applied (the user selected finding 1), on `main`, not pushed:** `017a29a fix(daemon): require command args to be the last tag`. It changes only `daemon/transcript.go` and `daemon/transcript_test.go` (new row "args in message").
- **Reviewers confirmed:** finding 1 fixed. A bypass that appends a second args pair also shows raw, with no words hidden. The guard rejects none of the 117 real command records.
- **Checks at `017a29a`, run by the orchestrator:** `cd daemon && go test -count=1 ./...` ok (84.0 s); `scripts/format.sh --check` exit 0. The Android build passed at `6847a4a` (BUILD SUCCESSFUL); the fix touches only `daemon/`.
- **Closing check against the plan, at `017a29a`:** criteria 1 to 7, 11 and 12 delivered. Criterion 8 delivered, with known issue 2. Criterion 9 delivered, with the non-ASCII whitespace issue from the first review. Criterion 10 delivered, with the residue from the first review (two result notices where the first quotes a whole notice).
- **Left to the user:** the phone check (section 7); known issues 2 and 3 if wanted (3 is an app change).
