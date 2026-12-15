# Herdr and agent interfaces

herdr-remote uses Herdr.app as shipped. This page lists the facts about Herdr, Claude Code, Codex and macOS that the code depends on. Check them again when one of these tools updates.

- **Verified on:** 2026-11-08, with probe terminals. The implementer verified them again before the first build step. Nothing differed.
- **Related:** [architecture](architecture.md), [testing: probe agents](testing.md#probe-agents).

## Versions

| Tool              | Version verified                        |
| ----------------- | --------------------------------------- |
| Herdr.app         | 0.1.13                                  |
| herdr-core (`hc`) | 0.1.18; 0.1.23 for the prompt screens   |
| Claude Code       | 2.1.295; 2.1.346 for the prompt screens |
| codex-cli         | 0.167.0                                 |

A prompt that the app does not know is view-only. So a new version fails safe.

## herdr-core API

- **Protocol:** JSON-RPC 2.0, one message on each line, on a local socket.
  - `hc connect` speaks the protocol over stdin and stdout (`hc connect --help`).
  - `hello` takes `{}`.
  - `hc schema` prints the full OpenRPC document.
- **Read methods:**
  - `terminal.list` (with a `labels` filter and `all`).
  - `terminal.get`.
  - `terminal.read {terminal, lines}`: the screen plus `lines` of history, as text. `lines: 0` gives the visible screen only.
- **History limit:** while the status is `working`, `blocked` or `error`, `terminal.read` returns only the visible screen, marked incomplete (`hc --skill`, "History reads").
- **Events:** `events.subscribe` returns `{seq, terminals[]}`. After that, the connection carries only notifications:
  - fact changes: created, lost, restarted, finished, removed, status, turn, title, labels, size, doc
  - `heartbeat {seq}` every 15 s
  - `missed`, then a fresh snapshot, for a subscriber that falls behind.
- **Action methods:**
  - `terminal.send {terminal, text, force, if, wait, timeout}` pastes text and presses Enter. It refuses a blocked program unless `force` is true. `if` accepts only `idle` or `working`.
  - `terminal.keys {terminal, keys[]}` presses named keys and returns `KeysResult {status, turn}`. It has no blocked refusal and no status condition.
  - Both methods wait until nobody types at the Mac for about 3 s. hc holds keys that a person presses in that time.
  - A `terminal.send` from a process outside any terminal, with no `caller`, arrives as a plain prompt without an `<hc from=…>` tag. One sent from a terminal arrives tagged.
- **Methods that herdr-remote never uses:** `terminal.run`, `terminal.kill`, `terminal.rm`, `terminal.put`, `terminal.label`, `terminal.attach` (framed mode, wire format not documented), `machine.exec`, `file.read`, `file.write`, `file.edit`, `doc.get`, `doc.set`, `server.*`, `machine.*`.

### Event shapes

The schema does not describe the payloads of fact changes. These shapes come from the probes, in `daemon/testdata/events-probe.jsonl`:

- **Snapshot:** `{"channel":null,"seq":N,"terminals":[Terminal, …]}`.
- **Notifications:**
  - `{"jsonrpc":"2.0","method":"event","params":{"type":T,"terminal":"t2c","seq":N,"data":D}}`
  - `{"jsonrpc":"2.0","method":"heartbeat","params":{"seq":N}}`.
- **`data` by type:**

  | Type         | `data`                                                     |
  | ------------ | ---------------------------------------------------------- |
  | `created`    | The full Terminal.                                         |
  | `status`     | `{records:{}, reported, status:{app, state, kind?, msg?}}` |
  | `turn`       | `{state, turn}`                                            |
  | `title`      | `{title}`                                                  |
  | `labels`     | `{labels}`                                                 |
  | `size`       | `{cols, rows}`                                             |
  | `foreground` | `{pid, name, argv, cwd}`                                   |
  | `finished`   | `{exit_code, finished_ms, reason, signal}`                 |
  | `removed`    | `{}`                                                       |

- `missed` and the snapshot after it were not seen. The daemon treats any notification whose params carry a `terminals` list as a snapshot.
- hc sends the status and the turn as two events. The turn goes up after the blocked status arrives.
- The fixture keeps only three `title` events for each terminal.

## Terminal facts

`hc get <t> --json` returns:

- `address`, `cols`, `rows`, `created_ms`, `reported`, `turn`, `title`, `state` (`live` or `finished`).
- `foreground {pid, name, argv, cwd}`. Names differ: `claude`, `claude.exe`, and `node` for npm Codex.
- `labels`. Herdr's own terminals have `herdr.space`, `herdr.tab` and `where`, for example `"where": "Niti / Niti Phase 0 PR"`.
- `status {state, app, kind, msg, title, progress}`:
  - `state` is `idle`, `working`, `done`, `blocked` or `error`.
  - `kind` is `permission`, `question` or `auth`. It is set only when the state is `blocked`.
  - `turn` goes up each time the status leaves `working`.
- A program reports its status over OSC 7501. A plain terminal shows as an agent if it prints `ESC ] 7501 ; state=idle BEL`.

## Live stream

- `hc attach --observe [--history N] <t>` writes the first paint and then the live bytes to a plain pipe, with colors.
- It needs no TTY. It never types and never resizes.
- A probe gave 12 KiB of colored bytes in 3 s with `--history 20`, with the SGR colors intact.

## Window model

- `herdr-app ls` returns `{spaces: [{id, name, folder, machine, active, tabs: [{id, name, active, terminals: [{terminal, pane, status, app, name, sub_agents}]}]}], recent}`.
- `sub_agents` is a list of terminal addresses (strings), not objects.
- `hc ls` and `herdr-app ls` both work with `env -i HOME=$HOME PATH=/usr/bin:/bin`. So a LaunchAgent can run them.
- A space rename does not cause an hc event.

## Herdr mods

- A mod is trusted JavaScript in `~/.config/herdr-app/mods/<name>/` (`main.js`, `mod.json`). It can run programs with `exec` and use the network (`~/.config/herdr-app/AGENTS.md:971, 996`).
- `exec` has a limit of 30 s and 8 MiB of output (`herdr.d.ts:10`).
- `image(path)` and `svg(path)` load files from the app directory only. `div()` is a plain layout element (`gpui-kit.d.ts:20271` to `20290` in each shipped mod folder).
- A save of any file in a mod folder reloads the mod. Hidden files, `.d.ts`, `jsconfig.json` and `node_modules` are exceptions (`AGENTS.md:789`).
- Each mod redraw redraws the full window. So a mod must not redraw on a timer (`AGENTS.md:893`).
- `mod.open {name}` opens or closes a mod as the overlay that its `mod.json` describes (`herdr-app commands`).
- `herdr-app check <dir>` validates a mod. `herdr-app shot <file>` captures the window.
- The shipped mods belong to Herdr. herdr-remote does not change them.

## Claude Code permission prompts

Verified with probe agents in `--permission-mode default`:

- **Command prompt:**
  - Status: `{app: "claude-code", kind: "permission", msg: "approve Bash: touch <path>", state: "blocked"}`.
  - Screen: `Do you want to proceed?`, `1. Yes` (with the cursor on it), `2. Yes, and always allow …`, `3. Yes, and switch to auto mode …`, `4. No`, then `Esc to cancel · Tab to amend`.
- **Write-tool prompt:**
  - Status `msg`: `approve Write: <path>`.
  - Screen: `Do you want to create <file>?`, `1. Yes` (with the cursor on it), `2. Yes, and switch to accept edits …`, `3. No`, then `Esc to cancel · Tab to amend`.
- **Keys:**
  - `1` approves. The file appeared, the status went to `done`, and the turn went from 1 to 2.
  - `esc` denies. No file appeared, the status went to `idle`, and the turn did not change.
  - "No" was option 4 in one prompt and option 3 in the other. So a digit is not a safe way to deny.
- **Markers that the daemon checks:** `1. Yes` and `esc to cancel`, with no regard to case (2.1.346 writes it in lowercase).
- **Auto mode:** Claude in `--permission-mode auto` ran `touch` with no prompt. So auto-mode prompts were not seen.

## Claude Code questions

Verified on 2026-11-12 with a probe agent that called `AskUserQuestion` ([ADR 0021](adr/0021-answer-questions.md)):

- **Status:** `{app: "claude-code", kind: "question", msg: "answer: Which colour? (Red · Green · Blue)", state: "blocked"}`. `msg` names only the first question, also while a later question shows. The turn does not change between the questions.
- **Screen:** at the bottom of the screen, under a rule:
  - The question tabs: ` ☐ Colour` for one question, or `←  ☒ Colour  ☐ Sizes  ✔ Submit  →`. `☒` marks an answered question.
  - The question text, then `❯ 1. Red` (the cursor), `2. Green`, and so on. A description line under an option has no number.
  - `4. Type something.` and, under a rule, `5. Chat about this`.
  - `Enter to select · ↑/↓ to navigate · Esc to cancel`, or `Tab/Arrow keys to navigate` with tabs.
  - A multi-select option shows `[ ]` or `[✔]`, and a `Submit` line with no number.
  - The review screen: `Review your answers`, the answers, `Ready to submit your answers?`, `1. Submit answers`, `2. Cancel`. It has no key hint line.
- **Keys:**
  - A digit picks a single-choice option. The dialog goes to the next question, or ends after the last. The status went to `done`, and the turn went from 1 to 2.
  - A digit toggles a multi-select option. The cursor stays.
  - `tab` goes to the next question, and from the last question to the review screen.
  - On the review screen, `1` submits. `2` declines ("User declined to answer questions"), and the status goes to `idle`.
  - "Chat about this" declines the question and tells Claude that the user wants to clarify. The agent then stops.
  - "Type something" opens a text field on the Mac.
- **Markers that the daemon checks:**
  - the question tabs, or from 2.1.346 the `Ask` header
  - numbered options that count from 1 with no gap
  - `esc to cancel` (with no regard to case) or `Submit answers`.

### Claude Code 2.1.346: questions and the text field

Verified on 2026-12-15 with probe agents in a scratch folder, Claude Code 2.1.346 and hc 0.1.23 (plan `phone-ux-fixes`, step 4). The screens changed since 2.1.295. The daemon checks both layouts: the `Ask` header, and `esc to cancel` with no regard to case (plan `phone-ux-fixes`, step 4b). A screen that matches neither stays view-only.

- **Question screen:**
  - The header is `Ask · Colour` for one question, or `Ask  Colour ✔   Size   Submit` for two. No line starts with `←`, `☐` or `☒`.
  - The options: `❯ 1. Red` (the cursor), `2. Green`, …, and a last option `N. Type something else`. "Chat about this" is gone.
  - The key hint: `↑/↓ to navigate · enter to select · esc to cancel`, with `←/→ to switch` when there are two questions. `esc` is lowercase.
  - A multi-select: `1. [ ] Small` or `[✔]`, `4. [ ] Type something else`, then `Submit` with no number, and `space to toggle` in the hint.
  - The review screen: `Colour:  Red`, `Size:    Small`, `❯ 1. Submit answers`, `2. Cancel`, and the hint with `enter to select`.
  - Options and descriptions are indented. A description line is indented to the option's label, after its check box. The key hint and `Submit` are indented less.
- **Next in a multi-select (`tab`):** with two questions, it moves to the next question, or from the last question to the review screen. With one question there is no review screen: it moves the cursor to `Submit` (hint `enter to confirm`), and Enter there submits. So the phone cannot end a one-question multi-select; the user presses Enter on the Mac.
- **Permission prompt:** `Do you want to create a.txt?`, `❯ 1. Yes`, …, then `tab to amend · ctrl+x r to report unwanted prompt · esc to cancel`. The status is as before.
- **"Type something else" in a single choice:**
  - Its digit moves the cursor to it (`❯ 4. Type something else`). The hint becomes `↑/↓ to navigate · enter to submit · ctrl+g to edit in VS Code · esc to cancel`.
  - Typed text replaces the label: `❯ 4. xy`.
  - `esc` with text in the field cancels the whole dialog: the status goes to `idle` and the turn does not change. The typed text stays in the agent's prompt draft, and goes out with the next message.
- **"Type something else" in a multi-select:** its digit only ticks its box (`4. [✔] Type something else`). The cursor stays, and the screen shows no field.
- **A forced paste and Enter (`hc send --force`):**
  - Single choice, after the digit: the text is the answer, and the dialog ends. The status went to `done`, and the turn went up by one.
  - **Single choice, with no digit first (the cursor on option 1):** the text is also the answer, and the dialog ends. So a paste submits from a screen that is not the text field.
  - Multi-select: the text goes into the last option (`4. [✔] Huge`), and Enter moves the cursor to `Submit` (`enter to confirm`). Nothing is submitted.
  - The last of two questions, after the digit: Enter opens the review screen. Nothing is submitted.
  - In the multi-select and the two-question cases, hc returned `started: false`, but the text arrived.
- **The race that stays:** a key that a person presses on the Mac between the daemon's screen check and the paste ([herdr-core API](#herdr-core-api): hc waits about 3 s for a quiet Mac, but does not check the screen).

## Codex approval prompts

Verified with `codex --no-daemon -s read-only -a on-request`. This version rejects `-a untrusted`.

- **Command prompt:**
  - Status: `{app: "codex", kind: "permission", state: "blocked"}`, with no `msg`.
  - Screen: `Would you like to run the following command?`, `Reason: …`, `$ <command>`, `1. Yes, proceed (y)`, `2. Yes, and don't ask again … (p)`, `3. No, and tell Codex what to do differently (esc)`, `Press enter to confirm or esc to cancel`.
- **File-edit prompt:**
  - Screen: `Would you like to make the following edits?`, `Description: …`, `Destination: …`, `1. Yes, proceed (y)`, `2. Yes, and don't ask again for these files (a)`, `3. No, … (esc)`, `Press enter to confirm or esc to cancel`.
- **Keys:** `y` approves and `esc` denies, for both prompts. After `esc`, the Codex turn goes up by one. The Claude turn does not.
- **Markers that the daemon checks:** `Yes, proceed (y)` and `(esc)`.

## Transcript files

### Claude Code

- `foreground.pid` leads to `~/.claude/sessions/<pid>.json`. Its keys include `sessionId`, `cwd` and `updatedAt`.
- `sessionId` leads to `~/.claude/projects/<slug>/<sessionId>.jsonl`.
- Records with `type` `user` or `assistant` have `message.content`. It is a string, or a list of `text`, `thinking`, `tool_use` and `tool_result` blocks. Other types (`attachment`, `mode`, `ai-title` and more) are not messages.
- The sessions file appears after the first prompt.
- Some `user` records hold a wrapper as string content ([ADR 0028](adr/0028-command-tags.md)):
  - A command: `<command-message>council</command-message>`, `<command-name>/council</command-name>` and `<command-args>…</command-args>`. A built-in command puts `command-name` first, on indented lines. The args tag can be missing or empty. A plugin skill has a name such as `/brag:brag`.
  - Built-in command output: `<local-command-stdout>…</local-command-stdout>`, sometimes empty.
  - Shell mode (`!`) input: `<bash-input>…</bash-input>`. Its output: `<bash-stdout>…</bash-stdout><bash-stderr>…</bash-stderr>`. Both output tags are always there, and either can be empty.
  - A task notice: `<task-notification>` with `task-id`, `tool-use-id`, `output-file`, `status` and `summary`. A subagent notice adds `note`, `result` and `usage`. A monitor notice has `task-id`, `summary` and `event`, and sometimes untagged harness text before the close.
  - The `<local-command-caveat>` record and the skill body after a command are `isMeta` records.
- A long paste is a `user` string record with `<pasted_content id="H">`, a newline, the text, a newline and `</pasted_content id="H">`. `H` is hex, and the close tag repeats it. Typed text can come before or after it. The wrapper does not depend on where the text came from ([ADR 0029](adr/0029-paste-and-agent-messages.md)).
- A message from another agent is `<hc from="X">…</hc>`, often inside a paste wrapper. `X` is an address, sometimes with a name: `t1zq` or `t12n review-impl`.
- An `attachment` record with `attachment.type: "skill_listing"` lists the agent's skills in `attachment.names`. The first has `isInitial: true`. A later one, with `isInitial: false`, adds skills.
  - The list leaves out a skill whose `SKILL.md` has `disable-model-invocation: true`, such as `council`. The user can still start it with `/council`.

### Codex with `--no-daemon`

- The `codex` process under the foreground process keeps its rollout file open: `~/.codex/sessions/YYYY/MM/DD/rollout-<ts>-<thread id>.jsonl` (`lsof -p`).
- Records are `session_meta`, `response_item` (payload `message`, `custom_tool_call`, `custom_tool_call_output`), `event_msg`, `turn_context` and others.
- Guardian sub-agent threads have their own rollout files, with `session_meta.parent_thread_id` set. The main thread has no `parent_thread_id`.

### Codex in daemon mode (plain `codex`)

- A plain `codex` runs its threads in a shared `codex app-server` daemon, whose parent is pid 1.
- No process of the terminal holds the rollout file. The daemon closes rollouts that are idle.
- Each live thread has a lock file `~/.codex/thread-writer-locks/<thread id>.lock`. The process that serves the thread holds the lock:
  - the app-server, for daemon-mode threads
  - the `codex` process itself, for `--no-daemon` threads.
- A Codex that has had no prompt has a lock but no rollout yet.
- The first line of each rollout is `session_meta`, with `cwd`, `source` (`cli`, `vscode`, or an object for sub-agents), `timestamp`, and `parent_thread_id` for sub-agents.
- No shipped interface ties a daemon-mode terminal to its thread. The files in `~/.codex/tui-thread-reference-capabilities/` are empty markers.
- A match by folder can pick the session of another Codex client: one outside Herdr, one that exited, or one that was resumed. So herdr-remote shows terminal text for daemon-mode Codex ([ADR 0009](adr/0009-transcripts.md)).
- Herdr's own launcher for Codex runs plain `codex`: `~/.config/herdr-app/shared.json`, `new-menu.agents[1].run = ["codex"]`. `hc --skill` says that Codex under hc must run with `--no-daemon`.

## Usage limits

- The Claude Code status line receives `rate_limits.five_hour` and `rate_limits.seven_day`. Each has `used_percentage` and `resets_at` in Unix seconds. The status line writes these values with its reading time in `at`.
- Codex writes `event_msg` records whose `payload.type` is `token_count`. A non-null `payload.rate_limits` can carry `primary`, `secondary` and `plan_type`. Each window has `used_percent`, `window_minutes` and `resets_at` in Unix seconds. The event's `timestamp` gives its reading time.

## macOS

- `ioreg -c IOHIDSystem -d 4` prints `HIDIdleTime`: the nanoseconds since the last keyboard or mouse input on the Mac.
- A sleeping display is fine for the idle guard, because the idle time only grows.

## Assumptions

These facts are not documented by their tools. Each one has a safe fallback:

- `~/.claude/sessions/<pid>.json`, the Claude projects layout and the Codex rollout layout can change. Then the terminal-text fallback applies.
- The prompt markers match Claude Code 2.1.295 and 2.1.346, and Codex 0.167.x. A change makes the prompt view-only, which is safe. Then update the markers in `daemon/actions.go`.
- Claude auto-mode prompts were not seen. They probably use the same dialog. If not, they are view-only.

## Check after a tool update

1. Print the versions: `hc --version`, `herdr-app --version`, `claude --version`, `codex --version`.
2. Run the [probe agents](testing.md#probe-agents) and compare the prompts and keys with this page.
3. Run `hc attach --observe` with the output to a file. Check for colored bytes.
4. Run `ioreg -c IOHIDSystem -d 4 | grep HIDIdleTime`.
5. Check a transcript for a Claude agent and for a `codex --no-daemon` agent on the phone.
