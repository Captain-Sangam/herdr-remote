# Plan: phone-ux-fixes (draft for round two)

## 1. Outcome

Five fixes from the user's use of the Android app, in the daemon and the app:

1. **Final reply.** The transcript screen keeps reloading while it is on screen: each 1 s while the agent works, then after 1 s, 2 s and 5 s, then each 5 s. One reload runs at a time. The last reply shows within about 1 to 2 s of the turn end.
2. **New tabs and spaces.** Three daemon endpoints run `herdr-app do tab.new` and `herdr-app do space.new`. The phone picks only an agent kind (Claude Code or Codex), a space, or a folder from Herdr's recent list, and an optional first message. The daemon builds the program arguments itself.
3. **Usage.** The usage panel names the windows "Current session" and "Current week", like the Claude Code `/usage` screen, and shows "Resets in 2 h 14 min".
4. **Native question input.** A multi-select shows real check boxes. Each tap is still one guarded key. "Type something" becomes a key that opens the text field on the Mac. The phone then shows a text box, and its Send pastes the text into that field under the full guard. Questions open in a bottom sheet.
5. **Clean user text.** The daemon removes the `<pasted_content id="…">` wrapper and keeps the text around it. A whole `<hc from="…">` message becomes a message with a sender, shown as "t1zq ›".

Consequence: SR-2 and FR-12 change, and three new ADRs record the new powers and rules.

## 2. Current behaviour

Revision inspected: `herdr-remote` `main` at `d27db05aa087b7e9c415e4043afb686474933e0f`. Android paths are under `android/app/src/main/java/dev/herdrremote/`.

- **Transcript reload.**
  - `Transcript` reloads each 1 s only while `working` is true (`ui/AgentScreen.kt:385-393`). The effect stops when `working` goes false.
  - `AgentViewModel` reloads once when the hc turn changes (`ui/AgentViewModel.kt:140-151`).
  - hc sends the `done` status first and the turn after it (`daemon/testdata/events-probe.jsonl:39-40`). So the last reload is the turn reload.
  - The daemon reads the file fresh and drops a partial last line (`daemon/transcript.go:224-240`). A second read gets a record that was not complete at the first (`daemon/transcript_test.go:311-323`).
  - `mergeTail` keeps the old items only when the new page overlaps their end (`ui/AgentViewModel.kt:41-48`). An older page that lands after a newer one replaces the items, and drops the newest.
  - So the cause: the one reload at the turn end can read the file before Claude Code writes the last record, and nothing reloads after it. The write delay was not measured.
- **Spaces.**
  - `/v1/spaces` runs `herdr-app ls` (`daemon/state.go:382`). `refreshLayout` reads only `id`, `name`, `machine` and the tabs (`daemon/state.go:287-300`).
  - `herdr-app ls` gives each space `{id, name, folder, machine, active, tabs}`, and a `recent` list of 20 `{name, folder}` (checked on this Mac).
  - `herdr-app do tab.new {name, space, folder, argv, task, mod, props, focus}` and `space.new {name, folder, tab, argv, task, machine, focus}` exist (`herdr-app commands`). `herdr-app do` takes one JSON object. `tab.new` uses the focused terminal's folder when no folder is given.
  - The runner is the only place that builds a command, with a bare environment and fixed argument shapes (`daemon/run.go:86-106`, `:130-134`).
  - The space screen does not add new agents by itself (ADR 0016, Consequences). `SpaceScreen` shows the space it got (`ui/ListScreens.kt:211-217`).
- **Usage.** Windows come as `{name: "5h" | "7d" | …, used_percent, resets_at}` (`daemon/usage.go:34-38`, `:96-100`). `UsageMeter` shows "5 h", "N% used", a bar and "Resets Today 14:30" (`ui/UsagePanel.kt:323-375`, `displayName` and `resetTime` at `:396-409`). The panel already keeps a Mac-adjusted time (`ui/UsagePanel.kt:135-149`).
- **Questions.**
  - `parseQuestion` gives one key for each numbered option, adds `tab` (Next) after a multi-select, and leaves out "Type something" (`daemon/actions.go:244-290`).
  - The prompt hash covers the whole block (`daemon/actions.go:294-300`), so each check box toggle gives a new hash.
  - Each key is one guarded `POST /decision` (`daemon/actions.go:419-578`, ADR 0021).
  - `HC.Send` always sends `force: false` (`daemon/hc.go:509-517`). hc refuses a blocked program without `force` (`docs/interfaces.md:35`).
  - `Approval` shows the prompt inline above the transcript, with a `KeyButton` for each option (`ui/AgentScreen.kt:209-325`). Material3 is a dependency (`android/app/build.gradle.kts:48`), and no screen uses a sheet or dialog yet.
- **User text.**
  - `claudeItems` and `claudeWrapper` remove the Claude Code command wrappers from whole-message user records (`daemon/transcript.go:349-500`, ADR 0028).
  - In the newest 400 transcripts, 453 user string records have the paste wrapper. Each has exactly one `<pasted_content id="H">` and one `</pasted_content id="H">`, with a hex id. 440 are the whole message, 13 have typed text before or after. 437 hold one whole `<hc from="…">…</hc>`. 32 more `<hc from>` messages have no paste wrapper.
  - Of 31 phone sends since 20 November (audit times against record times), 30 arrived as plain text and one long multi-line send arrived wrapped. So the wrapper does not depend on where the text came from.
  - `TranscriptRow` labels a `user` `text` item "you ›" (`ui/AgentScreen.kt:622-649`).

## 3. Decisions

| #   | Decision | Why | Strongest rejected alternative |
| --- | -------- | --- | ------------------------------ |
| 1   | One reload loop in `Transcript` while the screen is started: at once, each 1 s while working, then 1 s, 2 s and 5 s after work ends, then each 5 s. One reload at a time (a mutex in `refresh`). The turn-change reload in `AgentViewModel` goes. | The cause is no reload after a turn end that came too early (section 2). A loop with no end does not assume a maximum write delay, and also shows changes made at the Mac. One reload at a time stops an older page from replacing a newer one. | Reloads at 1 s, 2 s and 4 s after work ends, then none: it still assumes the write ends within 4 s. A daemon change signal: a new API shape for a fix the app can make. |
| 2   | Questions: one guarded key for each tap, as today. Options get a `checked` flag (true, false, or absent) from `[✔]` and `[ ]`. | SR-6: one user action is at most one key press. The hash covers the check boxes, so a set of keys would press keys on screens the user did not see. | One request with a set of keys: breaks SR-6 and the hash guarantee. |
| 3   | "Type something" is a normal key. After it, the prompt parser knows the text-field screen (markers from a probe) and returns `input: true`. A new decision `text` carries the answer. It runs the full guard on the fresh hash, then `terminal.send` with `force: true` and no caller, under the terminal lock. | Two user actions, two inputs, so SR-6 holds. The guard proves that the screen is the text field before the Enter that `terminal.send` presses. | The key and the text in one request: two inputs from one action, and the Enter could land on a screen that nobody checked. |
| 4   | The text is cleaned like a message (`cleanMessage`), one line, at most `messageLimit` (4000) bytes. If the probe finds no stable marker for the text field, "Type something" stays Mac-only and the plan reports it. | A newline in a paste could submit early. Fail closed: no marker, no paste. | Paste many lines: the effect of a newline in the field is not known. |
| 5   | Questions show in a Material3 `ModalBottomSheet` that fits its content and scrolls. A dismissed sheet leaves a "question waiting" bar that opens it again. Permission prompts stay inline. | The user asked for a pop-up when a question needs room. One rule for all questions is simpler than a size rule. | Inline, with a sheet only for long questions: a size rule to build and test. |
| 6   | Item 2 endpoints: `GET /v1/recent`, `POST /v1/spaces {request_id, agent, folder, message?}` and `POST /v1/spaces/{id}/tabs {request_id, agent, message?}`. | Each endpoint does one thing, next to the existing `GET /v1/spaces`. | One `POST /v1/launch` with a space or a recent token: a union that needs an exactly-one rule, and token state. |
| 7   | The daemon builds the arguments: `agent` `claude` gives `["claude"]`, `codex` gives `["codex", "--no-daemon"]`. Nothing else. The space must be in a fresh `herdr-app ls`, local, with a folder; the tab gets that folder. A new space's folder must equal a `recent[].folder` from a fresh `ls`. `machine` is empty and `focus` is false. The message goes through `cleanMessage` and the 4000 limit and is the `task`. `herdr-app do` gets one JSON object from `json.Marshal`. | The phone never sends a program or a path that the Mac did not offer. `--no-daemon` is a mode flag, not a permission: without it a Codex transcript shows only terminal text (FR-8, `docs/interfaces.md:180-191`). One JSON object keeps phone text out of the flags. | Herdr's own new-menu list: it can hold a plain shell. Plain `codex`: its tab shows terminal text only. |
| 8   | Creation uses the request claim, the rate limit and audit lines before and after, as `handleMessage` does. No Mac-in-use guard. A timeout is `outcome_unknown` and is never retried. | A retry must not make two tabs (SR-6 spirit). `focus: false` does not move the Mac's view, so the guard has nothing to protect. | Run the Mac-in-use guard: it refuses for no gain. |
| 9   | Paste: in the string branch of `claudeItems`, for `user` records, when the text has exactly one open and one close tag with the same id. The item text is the text before, the inside and the text after, each trimmed of blank lines at its ends, joined by a blank line. Then a whole `<hc from="X">…</hc>` gives the inside text with `from: "X"`. Anything else stays raw. | 453 of 453 records have one pair. ADR 0028's rule: a miss shows raw text and never loses words. | Strip tags anywhere: words could go. |
| 10  | `from` is a new optional field on a transcript item. The app labels such an item "X ›" in place of "you ›". iOS ignores it. | Additive. The user chose to see the sender. | Put the sender into the text: the copy text and the label would mix. |
| 11  | Usage: app only. "5h" shows as "Current session", "7d" as "Current week", others as today. The reset line is "Resets in 2 h 14 min" ("in 14 min" under an hour, "in 3 d 4 h" over a day), updated each minute. Stale and Reset states stay. | `resets_at` is already in the response. Only the phone knows the time it draws. | Format in the daemon: the text goes stale on the phone. |
| 12  | Three new ADRs: 0029 paste and agent-message wrappers (amends 0028); 0030 native question input (amends 0021 and 0003); 0031 tabs and spaces from the phone (amends SR-2, 0003 Consequences and 0016). Items 1 and 3 change only the docs that describe them. | `AGENTS.md`: a new decision gets an ADR, with the docs in the same commit. | One ADR for everything: three unrelated decisions in one record. |

## 4. Scope and acceptance criteria

Delivered: the daemon and Android changes, their tests, three ADRs and the doc updates.

Excluded: iOS UI; Codex questions; closing, renaming or moving tabs and spaces; remote machines; a plain shell; new usage sources.

Acceptance criteria:

1. After an agent's turn ends, its last reply shows on the open transcript screen within 6 s, with no send. A change made at the Mac shows within 6 s while the screen is open.
2. Two reloads never run at the same time, and an older page never replaces a newer one.
3. A user record that is one paste wrapper shows only its inside text. Typed text before or after it stays, in order. A record with a broken or second wrapper shows raw.
4. A whole `<hc from="X">body</hc>`, alone or in a paste wrapper, shows as "X › body".
5. The usage panel shows "Current session" and "Current week" and "Resets in …" with no clock time.
6. A multi-select shows check boxes that match the Mac. Each tap toggles one box on the Mac, under the guard.
7. "Type something" opens the field on the Mac. The phone's text answer lands in that field and submits, under the guard. A changed screen refuses the answer and pastes nothing.
8. A question shows in a bottom sheet that scrolls. Dismissed, it can open again.
9. The phone can make a tab with Claude Code or Codex in an existing local space, and a space from a recent folder, with an optional first message. The new agent shows on the phone.
10. The daemon refuses an unknown agent, a space that is not in a fresh `ls`, a remote space, a space with no folder, and a folder not in the fresh recent list. It never runs anything but the two fixed argument lists.
11. A retry with the same request id makes no second tab or space.

## 5. Implementation plan

### Step 1: transcript reload loop

- **Change.** `ui/AgentScreen.kt` `Transcript`: replace the `LaunchedEffect(working)` loop with one loop under `repeatOnLifecycle(STARTED)` that reloads at once, then waits 1 s while working, or 1 s, 2 s, 5 s after work ends, then 5 s. `ui/AgentViewModel.kt`: a `Mutex` around the body of `refresh()`; drop the turn-change `loadTranscript()` (keep the prompt logic). `docs/architecture.md:327`: the new reload rule.
- **Implements.** Decision 1.
- **Invariant.** One reload at a time. Fails toward a late reply (at most one 5 s wait), never toward a lost one.
- **Verified today.** Section 2, transcript reload.
- **Depends on.** None.
- **Check.** A unit test for the wait schedule (proposed, a pure function). On the phone: send a prompt, keep the transcript open, see the last reply without a second send.

### Step 2: paste and agent-message wrappers

- **Change.** `daemon/transcript.go`: a pure helper next to `claudeWrapper` for decision 9, called in the string branch for `user` records when `claudeWrapper` does not match. `transcriptItem` gets `From string \`json:"from,omitempty"\``. Tests in `daemon/transcript_test.go`. `net/Models.kt` `TranscriptItem.from`; `TranscriptRow` label. `docs/api.md`, `docs/interfaces.md`, `docs/architecture.md`, ADR 0029 (proposed), `docs/README.md`.
- **Implements.** Decisions 9 and 10.
- **Invariant.** A miss shows the raw text. No words go.
- **Verified today.** Section 2, user text.
- **Depends on.** None.
- **Check.** `cd daemon && go test ./...`: whole wrapper, text before and after, mismatched ids, two wrappers, nested hc, bare hc, an hc with extra text, a quoted wrapper inside a command. On the phone: a long multi-line send shows clean.

### Step 3: usage panel

- **Change.** `ui/UsagePanel.kt`: `displayName` and the reset line per decision 11, with the countdown in a pure function and a minute tick. A unit test. `docs/product.md` FR-16, `design/usage.html` if it shows the old text.
- **Implements.** Decision 11.
- **Invariant.** Stale and Reset states show as today. A reset time in the past never shows a negative countdown.
- **Verified today.** Section 2, usage.
- **Depends on.** None.
- **Check.** Unit test for the countdown text. A phone screenshot.

### Step 4: probe the text field

- **Change.** No code. With a probe Claude Code agent that calls `AskUserQuestion` (as for ADR 0021), record: the screen after the "Type something" digit, a stable marker, what Enter does in a single-choice, a multi-select and a two-question dialog, and what `esc` does there. Write the facts to `docs/interfaces.md` "Claude Code questions".
- **Implements.** Decisions 3 and 4.
- **Invariant.** No phone path pastes until this is done.
- **Depends on.** None.
- **Check.** The facts are in `docs/interfaces.md`. If no stable marker exists, steps 5 and 6 build the check boxes and the sheet only, and the text answer is reported as blocked.

### Step 5: daemon question input

- **Change.** `daemon/actions.go`: `checked` on `promptOption`; the "Type something" option as a key; the text-field screen gives `input: true` and its own hash; decision `text` in `handleDecision` with the full guard, then a new `HC.SendForced` (proposed name) used only there. `daemon/hc.go`. Audit `answer:text` with the length, never the text. Tests. `docs/api.md`, ADR 0030 (proposed), ADR 0003 and 0021 amendments, FR-12.
- **Implements.** Decisions 2, 3 and 4.
- **Invariant.** No paste without a fresh text-field screen whose hash the phone sent. Fails toward a refusal.
- **Depends on.** Step 4.
- **Check.** `go test ./...`: a `text` decision on a permission screen, on an option screen, with a stale hash and with a newline is refused; on the field screen it sends once.

### Step 6: app question sheet

- **Change.** `ui/AgentScreen.kt`: questions in a `ModalBottomSheet` with check boxes, a text box when `input` is true, and the "question waiting" bar. `ui/AgentViewModel.kt`: the `text` decision. `net/Models.kt`, `net/Api.kt`.
- **Implements.** Decisions 2, 3 and 5.
- **Invariant.** The phone shows only what the last prompt read shows. No local check state that the Mac does not have.
- **Depends on.** Step 5.
- **Check.** Unit tests where logic is pure. On the phone, with a probe agent: a single choice, a multi-select, a text answer, a dismissed sheet.

### Step 7: daemon tabs and spaces

- **Change.** `daemon/run.go`: two fixed shapes for `herdr-app do` with one JSON object. `daemon/state.go`: read `folder` and `recent`. New handlers and routes in `daemon/api.go`. Tests with the fake runner. ADR 0031 (proposed), SR-2, a new FR, ADR 0003 Consequences, ADR 0016, `docs/api.md`, `docs/architecture.md`.
- **Implements.** Decisions 6, 7 and 8.
- **Invariant.** Only the two fixed argument lists can run. Every check fails toward a refusal.
- **Depends on.** None.
- **Check.** `go test ./...` for each refusal in criterion 10 and the retry in criterion 11. On the Mac, once: the daemon's bare environment can start `claude` through `tab.new`.

### Step 8: app tabs and spaces

- **Change.** `ui/ListScreens.kt`: "New tab" on a space screen, "New space" on the spaces screen with the recent list, an agent choice and an optional message. Reload the spaces after a success. `net/Api.kt`, `net/Models.kt`.
- **Implements.** Decision 6.
- **Invariant.** The app checks the biometric gate first, as for a send.
- **Depends on.** Step 7.
- **Check.** On the phone: make a tab and a space; the agent shows.

### Step 9: phone check

- Over `adb`, with screenshots, criteria 1 to 9. Never lock, turn off or reboot the phone.

## 6. Testing strategy

- Daemon: `cd daemon && go test ./...`. App: `cd android && JAVA_HOME=/opt/homebrew/opt/openjdk@17 ANDROID_HOME=/opt/homebrew/share/android-commandlinetools ./gradlew testDebugUnitTest assembleDebug`. Format: `scripts/format.sh --check`.
- Criteria 1, 2: step 1. 3, 4: step 2. 5: step 3. 6 to 8: steps 4 to 6. 9 to 11: steps 7 and 8. All: step 9.

## 7. Constraints and open questions

- Blocker for the text answer only: a stable text-field marker (step 4). The other steps are ready.
- Non-blocking: the Codex argument `--no-daemon` (decision 7) goes beyond the brief's "no extra flags". It is a mode flag.

## 8. For the implementer

Re-check the revision in section 2. Work in step order. Each step ends with its check and a commit. Write as-built notes in a dated "As built" section at the end.

## 9. Verification status

Draft. File references checked against `d27db05` by the orchestrator. Not yet checked by the agents.
