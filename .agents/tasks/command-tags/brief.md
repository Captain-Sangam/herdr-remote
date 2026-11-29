# Brief: command-tags

## Name

`command-tags`

## Task

- When the user starts a skill or a slash command in Claude Code (for example `/council review using astra and fable`), the phone's transcript view shows the raw record text in the "you ›" row:
  `<command-message>council</command-message><command-name>/council</command-name><command-args>review using astra and fable</command-args>`
- The live view shows `/council review using astra and fable`, as the user typed it.
- Done: the transcript shows the command as the user typed it, on Android and on iOS, with no Claude Code tags in any row. The daemon tests cover each record shape below.

## Repos

- `/Users/zeus/code/herdr-remote`, branch `main`, HEAD `1460198`, primary. The only repo.
  - **Daemon transcript parser.** `daemon/transcript.go:349` `claudeItems` turns one Claude Code JSONL record into transcript items `{role, kind, text, ts}`. A string `message.content` becomes one `text` item with the record's role (`transcript.go:366-371`). It drops records with `isMeta: true` (`transcript.go:361`). Nothing strips tags today.
  - **Both apps read the same items.** Android: `android/app/src/main/java/dev/herdrremote/ui/AgentScreen.kt:328` `fold`, and the row at `AgentScreen.kt:622` (a `user` `text` item shows as "you ›" with light markdown). iOS: `ios/Core/Sources/Core/Texts.swift:96` `fold`. Neither app rewrites item text.
  - **Tests.** `daemon/transcript_test.go:117` `TestTranscriptClaudeParses` feeds JSONL lines and checks the items.
  - **Docs that describe this.** `docs/interfaces.md:161-167` (Claude Code transcript facts), `docs/api.md:49-53` (transcript item).

## Record shapes seen in real transcripts

All are `type: "user"` records with a string `message.content`. Seen in `~/.claude/projects/*/*.jsonl` on this Mac.

| Shape                          | Example content                                                                                                         | Today                     |
| ------------------------------ | ----------------------------------------------------------------------------------------------------------------------- | ------------------------- |
| Skill or custom command        | `<command-message>council</command-message>\n<command-name>/council</command-name>\n<command-args>review …</command-args>` | Shows raw tags            |
| Same, no args tag              | `<command-message>docket-repos</command-message>\n<command-name>/docket-repos</command-name>`                            | Shows raw tags            |
| Built-in command               | `<command-name>/clear</command-name>\n            <command-message>clear</command-message>\n            <command-args></command-args>` | Shows raw tags            |
| Built-in command output        | `<local-command-stdout>Successfully added marketplace: brag</local-command-stdout>`                                      | Shows raw tags            |
| Caveat before a local command  | `<local-command-caveat>…</local-command-caveat>`, with `isMeta: true`                                                    | Dropped already           |
| Shell mode input (`!` prefix)  | `<bash-input>scripts/install.sh</bash-input>`                                                                            | Shows raw tags            |
| Shell mode output              | `<bash-stdout>…</bash-stdout><bash-stderr>…</bash-stderr>`                                                               | Shows raw tags            |

- Notes on the shapes:
  - Args can span many lines and can hold markdown.
  - The tag order differs between skills and built-in commands.
  - The skill body that follows a skill command is an `isMeta` record and is dropped already.
  - Some `<local-command-stdout>` records are `type: "system"`. The parser skips those already.

## Binding rules

- `AGENTS.md`: run the three checks (daemon tests, app tests and build, format) before each commit. Commit on `main`. Never push without asking.
- `AGENTS.md`: a new design decision gets a new ADR in `docs/adr/`. The docs that describe the code change in the same commit.
- `AGENTS.md`: docs follow the house style (the `language` skill).
- `AGENTS.md`: reviews do not nitpick.

## Criteria

- The transcript row matches what the user typed and saw in the live view.
- One fix where all clients route through. The smallest change that covers every shape in scope.
- Nothing that the agent or the user wrote is lost. Only the wrapper goes.

## Non-goals

- Codex transcripts and terminal text.
- New item kinds or roles in the API, unless the plan shows that an existing kind cannot carry a shape.
- App UI changes beyond what the daemon output needs.
- The iOS transcript view itself (not built yet).

## Known facts

- The apps show item text as the daemon sends it. A daemon fix covers Android and iOS.
- `isMeta` records are dropped already, so the skill body and the caveat do not show.

## Questions

1. **Resolved by the user (2026-11-29): fix all shapes in scope.** Scope. The skill and slash command shapes are the report. The `<local-command-stdout>`, `<bash-input>` and `<bash-stdout>` shapes are the same leak from the same function. Recommendation: fix all of them in this task. `! cmd` for shell input, and the output as a tool step so that it folds.
2. **For the agents:** how each shape maps to `{role, kind, text}`, including an empty output (`<local-command-stdout></local-command-stdout>`).
3. **For the agents:** a parse that fits both tag orders and multi-line args, and what to do with text that only looks like a tag (for example a user message that quotes `<command-name>`).
4. **For the agents:** whether this needs a new ADR or only doc updates.

## Revised (2026-11-29, after round one)

- **Added to scope: `<task-notification>` records.** One agent flagged other leading tags in user string records. A scan of the real transcripts confirmed that `<task-notification>` is a whole-message Claude Code wrapper in 456 user records, more than the commands. It shows as a raw "you ›" row today. It is inside the approved task: the brief's Done line says no Claude Code tags in any row, and no non-goal covers it.
- **Not added: `<hc>` notes, `<hc from="…">` messages and `<pasted_content>`.** These are Herdr's and the paste wrappers, not Claude Code's. They carry real prompt text and sender facts, so how they show is a product question for the user after this task.
