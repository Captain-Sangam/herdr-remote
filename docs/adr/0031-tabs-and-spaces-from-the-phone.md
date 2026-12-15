# ADR 0031: The phone starts Claude Code and Codex tabs

- **Status:** Accepted, 2026-12-15. Amends SR-2, [ADR 0003](0003-allowed-hc-use.md) and [ADR 0016](0016-spaces-and-agents.md).
- **Decision:** 31. It is not in the decision table of the technical design.

## Context

- The user wanted to start an agent from the phone: in a space that exists, or in a new space for a folder from Herdr's recent list.
- SR-2 said that the phone cannot start programs on the Mac.
- `herdr-app do tab.new {name, space, folder, argv, task, mod, props, focus}` and `space.new {name, folder, tab, argv, task, machine, focus}` take one JSON object. `herdr-app ls` gives each space a `folder` and a `machine`, and a `recent` list of `{name, folder}`.
- **A probe found:** `herdr-app` runs `zsh -lic '"$@"; exec "$0" -li' zsh <argv…> <task>`. The task is one quoted argument that the shell does not read. But a task that starts with `-` reaches the program as an option: a task of `--version` ran `claude --version`, and the tab was left with a login shell.
- **A second probe found:** `claude -- <task>` and `codex --no-daemon -- <task>` both take the task as the first prompt, also when it is `--version`.

## Decision

- **Endpoints:** `GET /v1/recent`, `POST /v1/spaces {request_id, agent, folder, message?}` and `POST /v1/spaces/{id}/tabs {request_id, agent, message?}`.
- **The daemon builds the arguments.** `agent: "claude"` gives `["claude"]`, and `agent: "codex"` gives `["codex", "--no-daemon"]`. Nothing else. Codex under hc needs `--no-daemon`, or its transcript shows only terminal text.
- **Targets:** a tab's space must be in a fresh `herdr-app ls`, local, with a folder, and the tab gets that folder. A new space's folder must equal a `recent[].folder` from a fresh `ls`. `machine` is empty and `focus` is false.
- **The first message:**
  - It goes through `cleanMessage`, is trimmed, and has the 4000 rune limit. It becomes the `task`.
  - **Guard 1:** the daemon refuses a message whose first non-blank character is `-` (400 `leading_dash`), and runs nothing.
  - **Guard 2:** with a task, the argv ends with `--`: `["claude", "--", task]` and `["codex", "--no-daemon", "--", task]`. With no task, there is no `--`.
- `herdr-app do` gets one JSON object from `json.Marshal`. The runner allows only the verbs `tab.new` and `space.new`.
- **SR-6:** the request claim, the rate limit and the audit lines `dispatching` and `result`, under the action `launch`, which the daemon restores on start. The audit has the kind and the agent (`tab.new:claude`) and the message length, never the folder or the message. A timeout or an error is `outcome_unknown`, and the app never retries it.
- No Mac-in-use guard: `focus: false` does not move the Mac's view.

## Alternatives

| Alternative                                                | Why it lost                                                                 |
| ---------------------------------------------------------- | --------------------------------------------------------------------------- |
| One `POST /v1/launch` with a space or a recent token       | A union that needs an exactly-one rule, and token state for no safety gain. |
| Herdr's own new-menu list                                  | It can hold a plain shell.                                                  |
| Plain `codex`                                              | Its tab shows only terminal text.                                           |
| Send the first message later, after the agent reports idle | A wait and a second action for a case that two guards close.                |
| Only one of the two guards                                 | Each guard alone rests on one parser. Both cost a few lines.                |

## Consequences

- The phone can start only the two fixed programs, in a folder that the Mac offered.
- When the agent exits, the tab keeps a plain login shell (`herdr-app`'s wrapper). The phone cannot send to it, because it is not an agent.
- A new Claude Code or Codex tab in a folder that the agent does not trust yet stops at a trust prompt. It shows as a blocked agent, or on the Mac.
