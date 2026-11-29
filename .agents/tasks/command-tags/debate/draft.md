# Plan: command-tags (draft for round two)

## 1. Outcome

- When the user starts a skill or slash command in Claude Code, the phone transcript shows the raw record text, for example `<command-message>council</command-message><command-name>/council</command-name><command-args>review using astra and fable</command-args>`, in the "you ›" row. The live view shows `/council review using astra and fable`.
- Decision: the daemon removes the Claude Code wrapper tags in one place, the Claude transcript parser. It does this only when a whole user message is one known wrapper.
  - A command shows as the user typed it: `/council review using astra and fable`.
  - Shell mode input shows as `! <command>`.
  - Command output, shell output and background-task notices become tool results, so they go into the fold with the other tool steps.
  - Empty output shows nothing.
  - Any other text stays exactly as it is today.
- Consequence: Android and iOS get the fix with no app change, because both show item text as the daemon sends it. The API keeps its item kinds and roles.

## 2. Current behaviour

Revision inspected: `herdr-remote` `main` at `14601985f45e63683de970d675f7b984cefda7c8`.

- **The parser.** `daemon/transcript.go:349` `claudeItems` turns one Claude Code JSONL record into items `{role, kind, text, ts}`.
  - It drops records that are not `user` or `assistant`, and records with `isMeta: true` (`transcript.go:361`). So the skill body after a command and the `<local-command-caveat>` record do not show.
  - A string `message.content` becomes one `text` item with the record's role, unchanged (`transcript.go:366-371`). This is where the tags leak.
  - A list of blocks becomes `text`, `tool_call` and `tool_result` items. Tool calls and results are cut to `resultCut` (2000, `transcript.go:21`) by `cut` (`transcript.go:317`), which adds `…` (`daemon/transcript_test.go:144`).
  - `transcripts.read` uses `claudeItems` for every Claude Code agent (`transcript.go:493`). `filePage` pages back until it has an item (`transcript.go:524-550`), so a record that gives no item is safe.
- **The apps.** Neither app rewrites item text.
  - Android: `fold` puts every non-`text` item into a run of steps (`android/app/src/main/java/dev/herdrremote/ui/AgentScreen.kt:328-337`). `TranscriptRow` labels a `user` `text` item "you ›" and a `tool_result` item "⎿" (`AgentScreen.kt:622-649`). `StepsRow` counts the steps and shows the first line of the last step when the run has no tool call (`AgentScreen.kt:565-570`).
  - iOS: `fold` is the same (`ios/Core/Sources/Core/Texts.swift:96`).
- **Tests.** `daemon/transcript_test.go:117` `TestTranscriptClaudeParses` feeds JSONL lines through the HTTP endpoint and checks role, kind and text.
- **Docs.** `docs/interfaces.md:161-167` (Claude Code transcript facts), `docs/api.md:49-53` (transcript item), `docs/architecture.md:215-222` (transcript rules), `docs/README.md:54-55` (ADR table).
- **Record shapes.** All are `type: "user"` records, not `isMeta`, with a string `message.content`. Seen in real transcripts on this Mac:

| Shape                   | Content                                                                                                     |
| ----------------------- | ----------------------------------------------------------------------------------------------------------- |
| Skill or custom command | `<command-message>council</command-message>\n<command-name>/council</command-name>\n<command-args>…</command-args>` |
| Same, no args tag       | `<command-message>docket-repos</command-message>\n<command-name>/docket-repos</command-name>`                |
| Built-in command        | `<command-name>/clear</command-name>\n            <command-message>clear</command-message>\n            <command-args></command-args>` |
| Built-in output         | `<local-command-stdout>Successfully added marketplace: brag</local-command-stdout>`, sometimes empty          |
| Shell mode input        | `<bash-input>scripts/install.sh</bash-input>`, sometimes with a leading space                               |
| Shell mode output       | `<bash-stdout>…</bash-stdout><bash-stderr>…</bash-stderr>`, either part can be empty                         |
| Background-task notice  | `<task-notification>\n<task-id>…</task-id>\n<tool-use-id>…</tool-use-id>\n<output-file>…</output-file>\n<status>completed</status>\n<summary>Background command "…" completed (exit code 0)</summary>\n</task-notification>` |

## 3. Decisions

| #   | Decision | Why | Strongest rejected alternative |
| --- | -------- | --- | ------------------------------ |
| 1   | Fix in the daemon, in the string branch of `claudeItems`, for `user` records only, through one pure helper. | Every client reads the daemon's items (`transcript.go:493`; `AgentScreen.kt:328`; `Texts.swift:96`). One fix covers Android and iOS. | Strip tags in each app: two fixes, and a third client would leak again. |
| 2   | Recognize a wrapper only when it is the whole message (after trimming surrounding whitespace). Anything else stays unchanged. | A miss leaves visible raw tags, which is today's behaviour. A false match would hide what the user wrote. This fails toward showing too much, never toward losing text. | Strip tags anywhere in the text: a user message that quotes `<command-name>` would lose words. |
| 3   | Map each shape to an existing kind: commands and shell input to `user` `text`, every output and notice to `user` `tool_result`. | The row for `user` `text` is "you ›" (`AgentScreen.kt:629`), which matches what the user typed. A `tool_result` folds with the steps (`AgentScreen.kt:331-335`), as the Claude Code terminal shows output under the command. No API change. | A new kind or role for command output: needs app changes in two apps for no visible gain. |
| 4   | Cut output text with `cut(…, resultCut)`, as every other tool result. | `docs/api.md:51` and `docs/architecture.md:219` say tool results are cut to 2000 characters. Shell output can be large. "Nothing lost" in the brief protects the user's and agent's words from the tag removal, not tool output from the existing cut. | Keep output uncut: it would be the only uncut tool result and needs an exception in the API contract. |
| 5   | Shell stdout and stderr become one item: the non-empty parts, joined with a newline. | One record stays zero or one item. The Claude Code terminal shows the two streams together. | One item per stream: two "⎿" rows with no label to tell them apart. |
| 6   | A command's text is the `command-name` value, then a space and the `command-args` value when it is not empty. Args keep their inside text and lose only surrounding whitespace. `command-message` is ignored. | Both tag orders and the optional args tag fit. The exact spacing the user typed is not in the record; one space is what the live view shows. | Rebuild from `command-message`: it has no `/` and differs for plugin skills (`brag:brag`). |
| 7   | A background-task notice shows its `<summary>` text as a `tool_result`. A notice with no summary stays unchanged. | It is the most common wrapper in real transcripts (456 records against about 60 commands). The summary is the line the Claude Code terminal shows. | Leave notices raw: the "you ›" row claims the user wrote a harness message. |
| 8   | A new ADR (0028) records decisions 2, 3 and 7. The docs that describe the parser change in the same commit. | `AGENTS.md` asks for an ADR for each design decision. Folding command and shell output is a display rule that ADR 0026 does not cover. | Docs only: the fold and fail-open rules would have no record of why. |

## 4. Scope and acceptance criteria

Delivered: the daemon parser change, its tests, ADR 0028 and the doc updates.

Excluded:

- Codex transcripts and terminal text.
- App changes.
- Herdr's own wrappers in user messages (`<hc>…</hc>` notes, `<hc from="…">` messages from other agents) and `<pasted_content>`. They carry real prompt text and sender facts. How they show is a separate question.
- Tags inside list-content (block) records and in assistant messages.

Acceptance criteria:

1. A skill or custom command record gives one `user` `text` item `/name args`, for example `/council review using astra and fable`.
2. A command with no args tag, or with an empty args tag, gives `/name` with no trailing space.
3. A built-in command (other tag order, indented) gives the same result as 1 and 2.
4. Multi-line args keep their inside lines, markdown, `<`, `>` and `&` as written.
5. A non-empty `<local-command-stdout>` gives one `user` `tool_result` item with the inside text, cut to 2000 characters.
6. `<bash-input>` gives one `user` `text` item `! <command>`, with the command trimmed.
7. `<bash-stdout>` with `<bash-stderr>` gives one `user` `tool_result` item: the non-empty parts joined with a newline, cut to 2000 characters.
8. A `<task-notification>` with a `<summary>` gives one `user` `tool_result` item with the summary text.
9. An output or notice that is empty, or only whitespace, gives no item.
10. A message that only quotes a tag, has text before or after a wrapper, or has a broken wrapper, gives today's item unchanged.
11. Assistant strings and block-content records are unchanged. `isMeta` records are still dropped. Every item keeps the record's timestamp.
12. The three checks pass: daemon tests, app tests and build, format.

## 5. Implementation plan

### Step 1: the helper and its call

- **Change.** In `daemon/transcript.go`, add one pure function that takes the string content and returns `(kind, text string, ok bool)`. `ok` is true when the whole trimmed string is one known wrapper. Call it in the string branch of `claudeItems` (`transcript.go:366-371`) only when `r.Type == "user"`. On `ok`, return no item when `text` is empty, else one item with role `user`, the returned kind and the record `ts`. On not `ok`, keep today's code path. Package-level regexps or `strings` cuts are the implementer's choice.
- **Implements.** Decisions 1 to 7.
- **Invariant.** Not recognized means today's item, unchanged: the failure is visible raw tags, never lost text. A recognized empty output never falls through to the raw path. One record gives zero or one item. `isMeta` and type filtering stay as they are (`transcript.go:361`).
- **Verified today.** The string branch returns the content unchanged for both roles (`transcript.go:366-371`). `cut` exists (`transcript.go:317`) and `resultCut` is 2000 (`transcript.go:21`).
- **Depends on.** Nothing.
- **Check.** Step 2's tests.

Parse rules for the helper:

- **Command:** the trimmed string starts with `<command-name>` or `<command-message>`. It holds exactly one `<command-name>…</command-name>` whose value starts with `/`, at most one `<command-message>…</command-message>` and at most one `<command-args>…</command-args>`. Once those spans are removed, only whitespace is left. Args may span lines; take the text between the first `<command-args>` and the last `</command-args>`, so args that quote a tag survive. No entity decoding.
- **Built-in output:** the trimmed string is `<local-command-stdout>…</local-command-stdout>`.
- **Shell input:** the trimmed string is `<bash-input>…</bash-input>`.
- **Shell output:** the trimmed string is `<bash-stdout>…</bash-stdout>`, optional whitespace, `<bash-stderr>…</bash-stderr>`.
- **Notice:** the trimmed string is `<task-notification>…</task-notification>` and holds `<summary>…</summary>`. Without a summary, not recognized.
- **Output text:** remove surrounding blank lines but keep the first line's indentation. Empty when only whitespace is left.

### Step 2: tests

- **Change.** In `daemon/transcript_test.go`, add a table-driven test (proposed name `TestTranscriptClaudeWrappers`) that calls `claudeItems` on one record per row and checks role, kind and text. Rows: each acceptance criterion from 1 to 11, with real shapes from section 2. Include: both tag orders; no args tag; empty args tag; multi-line args with markdown and a quoted `</command-name>`; a `/brag:brag` plugin skill; non-empty and empty `local-command-stdout`; `bash-input` with a leading space; stdout only, stderr only, both, both empty; output over 2000 characters ends with `…`; a notice with and without a summary; prose that quotes `<command-name>`; text before a wrapper; a broken wrapper with no closing tag; an assistant string that is a wrapper; a record with `isMeta: true`.
- **Implements.** Acceptance criteria 1 to 11.
- **Invariant.** The existing `TestTranscriptClaudeParses` still passes unchanged.
- **Verified today.** `TestTranscriptClaudeParses` is at `transcript_test.go:117`; `claudeUser` builds a user string record (`transcript_test.go:66`).
- **Depends on.** Step 1.
- **Check.** `cd daemon && go test -run TestTranscriptClaude ./...`, then `cd daemon && go test ./...`.

### Step 3: ADR and docs

- **Change.**
  - Proposed `docs/adr/0028-command-tags.md`: context (the raw tags, the shapes), decision (whole-message match, the mapping table, notices, fail open, output cut as other tool results), alternatives (decisions 2, 3, 4, 7 rejected options), consequences.
  - `docs/README.md`: add the ADR 0028 row after line 55.
  - `docs/interfaces.md:161-167`: add the wrapper shapes as Claude Code facts: the two tag orders, the optional args tag, the output and shell tags, the notice, and that the caveat and skill body are `isMeta`.
  - `docs/api.md:49-53`: one line under the transcript item: a Claude command shows as typed, shell input as `! <command>`, and their output and background-task notices as `tool_result`.
  - `docs/architecture.md:215-222`: one line in the transcript rules that wrapper-only user records are rewritten, with a link to ADR 0028.
- **Implements.** Decision 8.
- **Invariant.** The docs describe the code as built. House style (the `language` skill).
- **Verified today.** The ADR table ends at 0027 (`docs/README.md:55`).
- **Depends on.** Steps 1 and 2.
- **Check.** `scripts/format.sh --check`.

## 6. Testing strategy

| Criteria | Check |
| -------- | ----- |
| 1 to 11  | Proposed `TestTranscriptClaudeWrappers` and the existing `TestTranscriptClaudeParses`: `cd daemon && go test -run TestTranscriptClaude ./...` |
| 12       | `cd daemon && go test ./...` (about 80 s); `cd android && JAVA_HOME=/opt/homebrew/opt/openjdk@17 ANDROID_HOME=/opt/homebrew/share/android-commandlinetools ./gradlew testDebugUnitTest assembleDebug`; `scripts/format.sh --check` |

No service is needed. The phone check (install the daemon, open a `/council` transcript) is a manual step after the change; it restarts the daemon, so it is the user's call.

## 7. Constraints and open questions

- Settled: daemon only; existing kinds and roles; whole-message match; output cut at 2000.
- Implementation discretion: regexps or `strings` functions; helper and test names; how to strip surrounding blank lines.
- Assumption (non-blocking): a user message that is exactly one complete wrapper and nothing else is rewritten. Only the wrapper goes.
- Open (non-blocking, for the user after this task): how `<hc>` notes, `<hc from="…">` messages and `<pasted_content>` should show.
- All steps are ready.

## 8. For the implementer

- Re-verify that `main` is still at the revision in section 2, and that `transcript.go:349-397` still matches.
- Work in order: step 1 with step 2's tests in one commit, then step 3. Each step ends with its check and a commit on `main`. Never push.
- Run the three checks before each commit (`AGENTS.md`).
- Record as-built notes in a dated "As built" section at the end of this plan.
- Stop and report if a shape in section 2 does not match the real records, or if the change needs an app or API change. Routine details (names, regexp form) are yours.

## 9. Verification status

- Inspected: `herdr-remote` at `1460198`. Every file reference above was checked against the code. Record shapes were checked against real transcripts in `~/.claude/projects` (tag shapes only).
- This draft is checked by the agents in round two.
