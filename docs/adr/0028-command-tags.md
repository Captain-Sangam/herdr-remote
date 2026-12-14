# ADR 0028: Claude Code commands show as typed

- **Status:** Accepted, 2026-11-29. Amended by [ADR 0029](0029-paste-and-agent-messages.md): paste wrappers and `<hc from>` messages show clean.
- **Decision:** 28. It is not in the decision table of the technical design.

## Context

- Claude Code writes some user messages as wrapper tags. The transcript showed them as raw text in the "you ›" row, for example `<command-message>council</command-message><command-name>/council</command-name><command-args>review</command-args>`.
- The wrappers are string `message.content` in `user` records:
  - a command: `command-message`, `command-name` and an optional `command-args`, in either order
  - built-in command output: `local-command-stdout`
  - shell mode input and output: `bash-input`, then `bash-stdout` and `bash-stderr`
  - a task notice: `task-notification`, with a `summary` and sometimes a `result` (a subagent's report) or an `event` (a monitor's output)
- Task notices are the most common wrapper.

## Decision

- The daemon rewrites a user message only when the whole message, after trimming, is one known wrapper. It does this in the Claude transcript parser. Any other text stays unchanged.

  | Wrapper         | Item                                           |
  | --------------- | ---------------------------------------------- |
  | Command         | `user` `text`: `/name args`                    |
  | Shell input     | `user` `text`: `! <command>`                   |
  | Built-in output | `user` `tool_result`: the inside text          |
  | Shell output    | `user` `tool_result`: stdout, then stderr      |
  | Task notice     | `user` `tool_result`: the summary, then a body |

- A command needs both `command-name` and `command-message`, and the name starts with `/`. The parser reads the args first, so args that quote the same tags do not count.
- A task notice shows its `summary`, then its `result` or `event` text on the next line. Its other parts are harness text and go. A notice with no `summary` stays unchanged.
- The parser cuts output and notice text to 2000 characters, the same as other tool results.
- Empty output, and a notice with an empty summary and body, show nothing.
- A message that does not match fails open: it shows its raw tags, as before. A match never hides text that the user wrote.

## Alternatives

| Alternative                            | Why it lost                                                                       |
| -------------------------------------- | --------------------------------------------------------------------------------- |
| Remove the tags anywhere in the text   | A user message that quotes a tag would lose words.                                |
| A new kind or role for command output  | It needs a change in both apps for no visible gain.                               |
| Keep the output uncut                  | It would be the only uncut tool result. The API contract would need an exception. |
| Show only the summary of a task notice | It drops subagent reports and monitor output.                                     |
| Leave task notices raw                 | The "you ›" row says that the user wrote a harness message.                       |

## Consequences

- Android and iOS get the fix with no change, because both show the item text as the daemon sends it.
- Command output and task notices fold with the tool steps ([ADR 0026](0026-show-agent-text.md)).
- The API keeps its kinds and roles.
- Herdr's own wrappers (`<hc>` notes, `<hc from="…">` messages) and `<pasted_content>` still show raw.
