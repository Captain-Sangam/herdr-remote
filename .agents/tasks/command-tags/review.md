# Review: command-tags

## 1. Reviewed

- Repo `herdr-remote`, branch `main`. Base `14601985` (HEAD before implementation), HEAD `7483c89`.
- Plan: `.agents/tasks/command-tags/plan.md`, with its As built note.

## 2. Completeness

- Delivered: steps 1 to 3 (the helper and its call, 27 test rows that each check role, kind, text and timestamp, ADR 0028 and the four doc lines). Acceptance criteria 1 to 7, 11 and 12.
- Partial, criterion 8: a task notice picks its body by a search over the whole message, so a quoted tag inside the summary or the body changes what shows (finding 3).
- Partial, criterion 10: two inputs that are not one wrapper still match and lose text (findings 1 and 2).
- Delivered with a known issue, criterion 9: output that holds only non-ASCII whitespace gives an empty-looking step (known issue 4).
- Changes that no plan step explains: none.

## 3. Findings to fix

All three are requirement misses. The plan chose how the parser fails: a message that is not exactly one wrapper shows its raw text, and no text is lost (decision 2, the step 1 invariant). Decision 7 also says a notice's `<result>` or `<event>` text must stay. Each finding below breaks one of those rules, so it is fixed whatever its score.

### 1. Two task notices in one message count as one wrapper

- **Where:** `daemon/transcript.go:424`.
- **Problem:** the notice check is only "starts with `<task-notification>` and ends with `</task-notification>`".
- **Evidence:** `<task-notification><summary>A</summary></task-notification>Please explain these.<task-notification><summary>B</summary></task-notification>` gives one item, `A`. The user's question and notice B are lost.
- **Scores:** likelihood 1 (all real notices are one per record; it needs a user to paste two notices with text between and nothing around them), severity 5 (user text silently lost).
- **Fix:** after the body span is removed (see finding 3), the rest must hold exactly one `<task-notification>` and one `</task-notification>`. Otherwise not recognized. Removing the body first keeps a subagent report that quotes the tag from failing the check.
- **Scope:** in scope.

### 2. A command name nested inside the command message matches

- **Where:** `daemon/transcript.go:414-417`.
- **Problem:** `takeTag` removes the name pair wherever it is, including inside the message value.
- **Evidence:** `<command-message>Explain <command-name>/help</command-name> please</command-message>` gives `/help`. The words "Explain" and "please" are lost.
- **Scores:** likelihood 1 (a user must start a message with a raw `<command-message>` tag that wraps a name pair), severity 4 (user text replaced by a command).
- **Fix:** not recognized when the name value or the message value holds `<`. Real values are plain names such as `council` and `brag:brag`.
- **Scope:** in scope.

### 3. A task notice picks its body by a search over the whole message

- **Where:** `daemon/transcript.go:427-429`.
- **Problem:** `<result>` is searched in the whole notice, including the summary and the event text, and `<event>` is read only when no `<result>` appears anywhere.
- **Evidence:**
  - `…<summary>Monitor event: log</summary><event>a <result>x</result> b</event></task-notification>` gives `Monitor event: log\nx`. The event text "a" and "b" is lost.
  - A summary that quotes `<result>`, for example a background command `grep "<result>" transcript.go`, makes the notice show raw. This repo now holds that literal in its code, tests and docs.
- **Scores:** likelihood 2 (needs monitor output or a command description with a literal `<result>`; none of 88 real result and event notices has one), severity 4 (monitor output silently cut short).
- **Fix:** search for the body only after the first `</summary>`. Take whichever of `<result>` or `<event>` opens first, and the span from it to the last matching close.
- **Scope:** in scope.

## 4. Known issues, accepted

4. **Non-ASCII whitespace output.** `<local-command-stdout>` that holds only a non-breaking space gives an empty-looking `tool_result`, because `trimBlank` trims ASCII whitespace only and the call site checks for an exact empty string (`daemon/transcript.go:369`, `trimBlank`). Likelihood 1, severity 1. No text is lost.

## 5. Dismissed or deferred

- **`<local-command-stderr>` is not handled.** No real transcript record starts with this tag (0 records). The plan's shapes come from real records. If Claude Code starts to write it, it shows raw, as before.

## 6. Plan amendments

- Step 1, task notice: the message must hold exactly one `<task-notification>` outside the body. The body search starts after the first `</summary>` and takes whichever of `<result>` or `<event>` opens first.
- Step 1, command: the name value and the message value hold no `<`.

## 7. Still open before release

- The phone check: install the daemon with `scripts/install.sh` (it restarts the daemon), then open a transcript that has a `/council` row. It needs the user and the phone.

## 8. Status

- **Applied (autofix), on `main`, not pushed:**
  - Finding 3: `ba75fbf fix(daemon): read a task notice's body after its summary`.
  - Finding 1: `cae7ed9 fix(daemon): match one task notice per message`, then `cb33497 fix(daemon): refuse a notice body that crosses a notice boundary` after the first fix check found that two notices that both carry `<result>` still matched.
  - Finding 2: `9cf26da fix(daemon): refuse a command name nested in its message`.
- **Reviewers confirmed:** findings 2 and 3 fixed. Finding 1: one reviewer confirmed it fixed; the other found the residual shape below.
- **Residue (not looped, per the two-fix-turn limit):** a message that holds two result notices with user text between them, where the first result also quotes a whole `<task-notification>…</task-notification>`, still matches as one notice. The user text then shows inside the folded body, and a first result over 2000 bytes cuts it off. It needs three unseen conditions at once (no real record has two notices, and none of 88 real result or event notices quotes a notice). Likelihood 1, severity 2. Fix if wanted: scan the body's notice tags with a depth counter and refuse a close tag at depth zero.
- **Checks at `cb33497`, run by the orchestrator:** `cd daemon && go test ./...` ok (83.7 s); `scripts/format.sh --check` exit 0; `go test -run TestTranscriptClaude -v` both tests pass. The Android build passed at `7483c89` (BUILD SUCCESSFUL); the fixes touch only `daemon/`.
- **Closing check against the plan, at `cb33497`:**
  1. Skill command as `/name args`: delivered (row "command").
  2. No args tag or empty args as `/name`: delivered ("no args tag", "built-in command", "plugin skill").
  3. Built-in command order and indentation: delivered ("built-in command").
  4. Multi-line args kept; quoted name pair still recognized: delivered ("multi-line args").
  5. Built-in output as `tool_result`, cut: delivered ("stdout", "long stdout").
  6. Shell input as `! <command>`: delivered ("shell input").
  7. Shell output joined, cut: delivered ("stdout only", "stderr only", "both streams").
  8. Task notice as summary then result or event, cut: delivered ("notice", "notice with result", "notice with event", "event that quotes result", "summary that quotes result", "result that quotes a notice").
  9. Empty output or notice gives no item: delivered ("empty stdout", "both empty", "empty notice"), with known issue 4 for non-ASCII whitespace.
  10. Not-a-wrapper inputs unchanged: delivered ("lone command-name", "quoted tag", "text before", "text after", "no closing tag", "two names", "name in message", "two notices", "body across two notices", "notice without summary"), with the residue above.
  11. Assistant strings, block content, `isMeta`, timestamps: delivered ("assistant string", "block content", "meta"; every row checks `ts`).
  12. The three checks: delivered.
- **Left to the user:** the phone check (section 7), and whether `<hc>` notes, `<hc from="…">` messages and `<pasted_content>` should also be cleaned (outside this task).
