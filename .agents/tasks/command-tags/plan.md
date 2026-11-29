# Plan: command-tags

## 1. Outcome

- When the user starts a skill or slash command in Claude Code, the phone transcript shows the raw record text in the "you ›" row. For example: `<command-message>council</command-message><command-name>/council</command-name><command-args>review using astra and fable</command-args>`. The live view shows `/council review using astra and fable`.
- Decision: the daemon removes the Claude Code wrapper tags in one place, the Claude transcript parser. It does this only when a whole user message is one known wrapper.
  - A command shows as the user typed it: `/council review using astra and fable`.
  - Shell mode input (`!` in Claude Code) shows as `! <command>`.
  - Command output, shell output and background-task notices become tool results. They go into the fold with the other tool steps.
  - Empty output shows nothing.
  - Any other text stays exactly as it is today.
- Consequence: Android and iOS get the fix with no app change, because both show item text as the daemon sends it. The API keeps its item kinds and roles. A new ADR (0028) records the rule.

## 2. Current behaviour

Revision inspected: `herdr-remote` `main` at `14601985f45e63683de970d675f7b984cefda7c8`.

- **The parser.** `daemon/transcript.go:349` `claudeItems` turns one Claude Code JSONL record into items `{role, kind, text, ts}`.
  - It drops records that are not `user` or `assistant`, and records with `isMeta: true` (`transcript.go:361`). So the skill body after a command and the `<local-command-caveat>` record do not show.
  - A string `message.content` becomes one `text` item with the record's role, unchanged (`transcript.go:366-371`). This is where the tags leak.
  - A list of blocks becomes `text`, `tool_call` and `tool_result` items (`transcript.go:372-396`). Tool calls and results go through `cut` (`transcript.go:317`) with `resultCut` (2000, `transcript.go:21`). `cut` keeps at most 2000 bytes on a rune boundary, then adds `…` (`daemon/transcript_test.go:142`).
  - `transcripts.read` uses `claudeItems` for every Claude Code agent (`transcript.go:493`). `filePage` pages back until it has an item (`transcript.go:524-550`), so a record that gives no item is safe.
- **The apps.** Neither app rewrites item text.
  - Android: `fold` puts every non-`text` item into a run of steps (`android/app/src/main/java/dev/herdrremote/ui/AgentScreen.kt:328-337`). `TranscriptRow` labels a `user` `text` item "you ›" and a `tool_result` item "⎿" (`AgentScreen.kt:622-649`). `StepsRow` counts the steps and shows the first line of the last step when the run has no tool call (`AgentScreen.kt:565-570`).
  - iOS: `fold` is the same (`ios/Core/Sources/Core/Texts.swift:96`).
- **Tests.** `daemon/transcript_test.go:117` `TestTranscriptClaudeParses` feeds JSONL lines through the HTTP endpoint and checks role, kind and text. `claudeUser` builds a user string record (`transcript_test.go:66`).
- **Docs.** `docs/interfaces.md:161-167` (Claude Code transcript facts), `docs/api.md:49-53` (transcript item), `docs/architecture.md:215-222` (transcript rules), `docs/README.md:54-55` (ADR table, ends at 0027).

### Record shapes

All are `type: "user"` records, not `isMeta`, with a string `message.content`. They were counted in the real transcripts on this Mac (tag shapes only).

| Shape                   | Content                                                                                                                              | Records |
| ----------------------- | ------------------------------------------------------------------------------------------------------------------------------------ | ------- |
| Skill or custom command | `<command-message>council</command-message>\n<command-name>/council</command-name>\n<command-args>…</command-args>`                  | 114     |
| Same, no args tag       | `<command-message>docket-repos</command-message>\n<command-name>/docket-repos</command-name>`                                        | 1       |
| Built-in command        | `<command-name>/clear</command-name>\n            <command-message>clear</command-message>\n            <command-args></command-args>` | (in 114) |
| Built-in output         | `<local-command-stdout>…</local-command-stdout>`, sometimes empty                                                                    | 42      |
| Shell mode input        | `<bash-input>scripts/install.sh</bash-input>`, sometimes with a leading space                                                        | 16      |
| Shell mode output       | `<bash-stdout>…</bash-stdout><bash-stderr>…</bash-stderr>`. Both tags are always there; either can be empty                         | 16      |
| Task notice             | `<task-notification>` with `task-id`, `tool-use-id`, `output-file`, `status`, `summary`                                              | 369     |
| Task notice with result | The same, then `note`, `result` (a subagent's report) and `usage`                                                                    | 44      |
| Monitor notice          | `<task-notification>` with `task-id`, `summary`, `event` (the monitor's output), then sometimes untagged harness text before the close | 44      |

- Every command record has both `command-name` and `command-message`. The name starts with `/`. A plugin skill has a name such as `/brag:brag`.
- Args can span many lines and can hold markdown, and a `/council` task can quote these same tags.

## 3. Decisions

| #   | Decision | Why | Strongest rejected alternative |
| --- | -------- | --- | ------------------------------ |
| 1   | Fix in the daemon, in the string branch of `claudeItems`, for `user` records only, through one pure helper. | Every client reads the daemon's items (`transcript.go:493`; `AgentScreen.kt:328`; `Texts.swift:96`). One fix covers Android and iOS. | Strip tags in each app: two fixes, and a third client would leak again. |
| 2   | Recognize a wrapper only when it is the whole message, after trimming surrounding whitespace. Anything else stays unchanged. | A miss leaves visible raw tags, which is today's behaviour. A false match would hide what the user wrote. This fails toward showing too much, never toward losing text. | Strip tags anywhere in the text: a user message that quotes `<command-name>` would lose words. |
| 3   | Map each shape to an existing kind: commands and shell input to `user` `text`; every output and notice to `user` `tool_result`. | The row for `user` `text` is "you ›" (`AgentScreen.kt:629`), which matches what the user typed. A `tool_result` folds with the steps (`AgentScreen.kt:331-335`), as the Claude Code terminal shows output under the command. No API change. | A new kind or role for command output: app changes in two apps for no visible gain. |
| 4   | Cut output and notice text with `cut(…, resultCut)`, as every other tool result. | `docs/api.md:51` and `docs/architecture.md:219` make the cut the contract for every tool result. Shell output and subagent reports can be large. The brief's "nothing lost" protects words from the tag removal, not tool output from the existing cut. | Keep output uncut: it would be the only uncut tool result and needs an exception in the API contract. |
| 5   | Shell stdout and stderr become one item: the non-empty parts, joined with a newline, then cut once. | A wrapper record stays zero or one item. The Claude Code terminal shows the two streams together. `contentText` already joins text parts with a newline (`transcript.go:437`). | One item per stream: two "⎿" rows with no label to tell them apart. |
| 6   | A command's text is the `command-name` value, then a space and the `command-args` value when that is not empty. Args lose only surrounding whitespace. `command-message` is required for recognition but not shown. | Both tag orders and the optional args tag fit. The record does not keep the user's exact spacing; one space is what the live view shows. Requiring both tags stops a lone quoted `<command-name>` from matching. | Rebuild from `command-message`: it has no `/`, and for plugin skills it differs from the name. |
| 7   | A task notice shows its `<summary>` text, then the inside text of its `<result>` or `<event>` on the next line when that is not empty. Its other children (`task-id`, `tool-use-id`, `output-file`, `status`, `note`, `usage`) and untagged text inside it are harness text and go. A notice with no `<summary>` stays unchanged. | Task notices are the most common wrapper (457 records against 115 commands). The summary is the line the Claude Code terminal shows. A `<result>` or `<event>` holds what a subagent or monitor wrote, so it must stay. | Summary only: drops subagent reports and monitor output. Leave notices raw: the "you ›" row claims that the user wrote a harness message. |
| 8   | A new ADR (0028) records decisions 2, 3, 4 and 7. The code, tests, ADR and docs go in one commit. | `AGENTS.md` asks for an ADR for each design decision, and for the docs that describe the code in the same commit. ADR 0026 covers folds and markdown only (`docs/adr/0026-show-agent-text.md:14-19`). | Docs only: the fold and fail-open rules would have no record of why. |

## 4. Scope and acceptance criteria

Delivered: the daemon parser change, its tests, ADR 0028 and the doc updates.

Excluded:

- Codex transcripts and terminal text.
- App changes.
- Herdr's own wrappers in user messages (`<hc>…</hc>` notes, `<hc from="…">` messages from other agents) and `<pasted_content>`. They carry real prompt text and sender facts. How they show is a separate question for the user.
- Tags inside list-content (block) records and in assistant messages.

Acceptance criteria:

1. A skill or custom command record gives one `user` `text` item `/name args`, for example `/council review using astra and fable`.
2. A command with no args tag, or with an empty args tag, gives `/name` with no trailing space.
3. A built-in command (`command-name` first, indented) gives the same result as 1 and 2.
4. Multi-line args keep their inside lines, markdown, `<`, `>` and `&` as written. Args that quote a full `<command-name>…</command-name>` pair are still recognized.
5. A non-empty `<local-command-stdout>` gives one `user` `tool_result` item with the inside text, cut to 2000 bytes.
6. `<bash-input>` gives one `user` `text` item `! <command>`, with the command trimmed.
7. `<bash-stdout>` then `<bash-stderr>` gives one `user` `tool_result` item: the non-empty parts joined with a newline, cut to 2000 bytes.
8. A `<task-notification>` with a `<summary>` gives one `user` `tool_result` item: the summary, then the `<result>` or `<event>` text on the next line when it is not empty, cut to 2000 bytes.
9. An output, or a notice whose summary and body are both empty or only whitespace, gives no item.
10. A message that only quotes a tag, has text before or after a wrapper, has a broken wrapper (a missing closing tag), or is a lone `<command-name>…</command-name>`, gives today's item unchanged.
11. Assistant strings and block-content records are unchanged. `isMeta` records are still dropped. Every item keeps the record's timestamp.
12. The three checks pass: daemon tests, app tests and build, format.

## 5. Implementation plan

Steps 1 to 3 go into one commit (decision 8). Run each step's check as you go and commit once, after step 3.

### Step 1: the helper and its call

- **Change.** In `daemon/transcript.go`, add one pure function that takes the string content and returns `(kind, text string, ok bool)`. `ok` is true when the whole trimmed string is one known wrapper. Call it in the string branch of `claudeItems` (`transcript.go:366-371`) only when `r.Type == "user"`.
  - On `ok` with empty `text`: return no item.
  - On `ok`: return one item with role `user`, the returned kind and the record `ts`.
  - On not `ok`: keep today's code path.
  - Package-level regexps or `strings` functions are the implementer's choice.
- **Parse rules.**
  - **Command:** the trimmed string starts with `<command-name>` or `<command-message>`.
    - First take the args span: the text from the first `<command-args>` to the last `</command-args>`. Remove the span from the string before the other checks, so args that quote tags do not count.
    - What is left must hold exactly one `<command-name>…</command-name>` whose value starts with `/`, and exactly one `<command-message>…</command-message>`. Once those are removed, only whitespace is left.
    - No entity decoding.
  - **Built-in output:** the trimmed string is `<local-command-stdout>…</local-command-stdout>`.
  - **Shell input:** the trimmed string is `<bash-input>…</bash-input>`.
  - **Shell output:** the trimmed string is `<bash-stdout>…</bash-stdout>`, optional whitespace, `<bash-stderr>…</bash-stderr>`. Both tags are required.
  - **Task notice:** the trimmed string starts with `<task-notification>` and ends with `</task-notification>`, and holds a `<summary>…</summary>`.
    - Take the first `<summary>` to the first `</summary>` after it.
    - The body is the text from the first `<result>` to the last `</result>`, or the first `<event>` to the last `</event>`, whichever is there.
    - Text is the trimmed summary, then a newline and the body, when the body is not empty.
    - Without a summary, not recognized.
  - **Output text:** remove surrounding blank lines but keep the first line's indentation. Empty when only whitespace is left. Cut with `cut(…, resultCut)`.
- **Implements.** Decisions 1 to 7.
- **Invariant.** Not recognized means today's item, unchanged. The failure is visible raw tags, never lost text. A recognized empty output never falls through to the raw path. A wrapper record gives zero or one item. `isMeta` and type filtering stay as they are (`transcript.go:361`).
- **Verified today.** The string branch returns the content unchanged for both roles (`transcript.go:366-371`). `cut` exists (`transcript.go:317`), and `resultCut` is 2000 (`transcript.go:21`).
- **Depends on.** Nothing.
- **Check.** Step 2's tests.

### Step 2: tests

- **Change.** In `daemon/transcript_test.go`, add a table-driven test (proposed name `TestTranscriptClaudeWrappers`). It calls `claudeItems` on one record for each row and checks role, kind and text. At least one row also checks that the item's `ts` equals the record's timestamp. Rows:
  - Command: `command-message` first with args; `command-name` first, indented, with empty args; no args tag; multi-line args with markdown, `&` and a quoted `<command-name>/x</command-name>` pair; a `/brag:brag` plugin skill.
  - Not recognized: a lone `<command-name>/x</command-name>`; prose that quotes `<command-name>`; text before a wrapper; text after a wrapper; a wrapper with no closing tag; two `<command-name>` tags outside the args.
  - Output: non-empty and empty `local-command-stdout`; output over 2000 bytes ends with `…`.
  - Shell: `bash-input` with a leading space; stdout only (empty stderr); stderr only (empty stdout); both; both empty.
  - Task notice: summary only; summary with `note`, `result` and `usage`; summary with `event` and untagged text after it; empty summary and no body (no item); no summary (unchanged).
  - Unchanged: an assistant string that is a wrapper; a record with `isMeta: true` (no item); a block-content user record whose text block is a wrapper.
- **Implements.** Acceptance criteria 1 to 11.
- **Invariant.** The existing `TestTranscriptClaudeParses` passes unchanged.
- **Verified today.** `TestTranscriptClaudeParses` is at `transcript_test.go:117`. `claudeUser` is at `transcript_test.go:66`.
- **Depends on.** Step 1.
- **Check.** `cd daemon && go test -run TestTranscriptClaude ./...`, then `cd daemon && go test ./...`.

### Step 3: ADR and docs

- **Change.**
  - Proposed `docs/adr/0028-command-tags.md`, in the form of the other ADRs: context (the raw tags and the shapes), decision (whole-message match, the mapping table, task notices, fail open, the 2000-byte cut), alternatives (the rejected options of decisions 2, 3, 4 and 7), consequences.
  - `docs/README.md`: add the ADR 0028 row after line 55.
  - `docs/interfaces.md:161-167`: add the wrapper shapes as Claude Code facts: the two tag orders, the optional args tag, the output and shell tags, the task notice variants, and that the caveat and skill body are `isMeta`.
  - `docs/api.md:49-53`: one line under the transcript item. A Claude command shows as typed, shell input as `! <command>`, and their output and task notices as `tool_result`.
  - `docs/architecture.md:215-222`: one line in the transcript rules: a user record that is only a Claude Code wrapper is rewritten, with a link to ADR 0028.
- **Implements.** Decision 8.
- **Invariant.** The docs describe the code as built, in the house style (the `language` skill).
- **Verified today.** The ADR table ends at 0027 (`docs/README.md:55`).
- **Depends on.** Steps 1 and 2.
- **Check.** `scripts/format.sh --check`, then the three checks and one commit.

## 6. Testing strategy

| Criteria | Check |
| -------- | ----- |
| 1 to 11  | Proposed `TestTranscriptClaudeWrappers` and the existing `TestTranscriptClaudeParses`: `cd daemon && go test -run TestTranscriptClaude ./...` |
| 12       | `cd daemon && go test ./...` (about 80 s); `cd android && JAVA_HOME=/opt/homebrew/opt/openjdk@17 ANDROID_HOME=/opt/homebrew/share/android-commandlinetools ./gradlew testDebugUnitTest assembleDebug`; `scripts/format.sh --check` |

- No service is needed.
- The phone check (install the daemon with `scripts/install.sh`, open a transcript with a `/council` row) restarts the daemon. It is a manual step for the user after the change.

## 7. Constraints and open questions

- Settled: daemon only; existing kinds and roles; whole-message match; output cut at 2000 bytes; one commit.
- Implementation discretion: regexps or `strings` functions; helper and test names; how to strip surrounding blank lines.
- Assumption (non-blocking): a user message that is exactly one complete wrapper and nothing else is rewritten. Only the wrapper goes.
- Open (non-blocking, for the user after this task): how `<hc>` notes, `<hc from="…">` messages and `<pasted_content>` should show.
- All steps are ready.

## 8. For the implementer

- Re-verify that `main` is still at the revision in section 2, and that `transcript.go:349-397` still matches.
- Work in order: steps 1, 2, 3. Run each step's check as you go. Commit once after step 3, on `main`, with the code, tests, ADR and docs. Never push.
- Run the three checks before the commit (`AGENTS.md`). The pre-commit hook formats staged files and refuses a file that also has unstaged changes.
- Record as-built notes in a dated "As built" section at the end of this plan, in a second commit.
- Stop and report if a shape in section 2 does not match the code's input, or if the change needs an app or API change. Routine details (names, regexp form) are yours.

## 9. Verification status

- Inspected: `herdr-remote` at `1460198`. Every file reference above was checked against the code. Record shapes and counts were checked against the real transcripts in `~/.claude/projects` (tag shapes only).
- The agents checked the draft. This final plan adds what that check found: the task notice variants with `<result>` and `<event>`, the args-first parse order, the required `command-message`, the timestamp check and the single commit. Both agents proposed the notice change in the same form. The final text was not sent back to them for a second check.

## As built (2026-11-29)

- **Step 1:** done in `8696eb0`. `claudeWrapper` in `daemon/transcript.go`, called in the string branch of `claudeItems` for `user` records only. Helpers: `cutTag`, `takeTag`, `span`, `trimBlank`.
- **Step 2:** done in `8696eb0`. `TestTranscriptClaudeWrappers` in `daemon/transcript_test.go`, 27 rows. Every row checks role, kind, text and `ts`. `go test -run TestTranscriptClaude ./...` passes.
- **Step 3:** done in `8696eb0`. `docs/adr/0028-command-tags.md`, and one row or line each in `docs/README.md`, `docs/interfaces.md`, `docs/api.md` and `docs/architecture.md`.
- **Checks:** `go test ./...` passes (84 s). The Android tests and build pass. `scripts/format.sh --check` passes.
- **Real data:** a throwaway probe (not committed) ran `claudeWrapper` on every non-`isMeta` user string record in `~/.claude/projects` that starts with a known tag. All matched: 115 commands, 16 shell inputs, 16 shell outputs, 42 stdout, 458 task notices. None gave an empty item.

### Assumptions

- `strings` functions, no regexps.
- Whole-tag shapes (`bash-input`, `local-command-stdout`, the shell output pair) end at the first closing tag. A second closing tag inside the text makes the message not recognized, so it shows raw.
- In a task notice, `<event>` is read only when the notice has no `<result>`. A `<result>` or `<event>` with no closing tag makes the notice not recognized, so the body is never lost.
- For the notice and shell joins, each part loses its blank lines first, then the joined text loses them once more. This drops the newline when one part is empty.

### Notes

- An empty `<bash-input></bash-input>` would show `! `. No real record has this shape, so the code does not handle it.
- The phone check (install the daemon, open a transcript with a `/council` row) is still a manual step for the user.

## Review (2026-11-29)

- **Plan amendments:**
  - Step 1, task notice: the message holds exactly one `<task-notification>` and one `</task-notification>` outside the body, and the body does not close a notice before it opens one. The body search starts after the first `</summary>` and takes whichever of `<result>` or `<event>` opens first.
  - Step 1, command: the name value and the message value hold no `<`.
- **Known issues accepted:** output that holds only non-ASCII whitespace gives an empty-looking step (likelihood 1, severity 1). Residue: two result notices with user text between, where the first result quotes a whole notice, still match as one (likelihood 1, severity 2; fix with a depth counter over the body's notice tags).
- **Closing check at `cb33497`:** criteria 1 to 8, 11 and 12 delivered; criterion 9 delivered with the whitespace known issue; criterion 10 delivered with the residue above.

## Review 2 (2026-11-29)

- **Plan amendment:** step 1, command: when `<command-args>` is present, only whitespace may follow the last `</command-args>` (`017a29a`).
- **Known issues accepted:**
  - A summary that quotes `</summary>` is cut short at the first close (likelihood 2, severity 3; harness text only).
  - Command and shell rows go through the app's light markdown, so `**` pairs and backticks are lost (likelihood 2, severity 2; behaviour from before, the fix is in the app).
- **Closing check at `017a29a`:** criteria 1 to 7, 11 and 12 delivered; criterion 8 with the summary issue; criterion 9 with the whitespace issue; criterion 10 with the residue from the first review.
