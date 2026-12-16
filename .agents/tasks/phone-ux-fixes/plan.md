# Plan: phone-ux-fixes

## 1. Outcome

Five fixes to the Android app and the daemon, from the user's use of the phone:

1. **Final reply.** The transcript screen keeps reloading while it is on screen: each 1 s while the agent works, then 1 s, 3 s, 8 s and 18 s after work ends, then each 30 s. One reload runs at a time. The last reply shows a few seconds after the turn ends, with no send.
2. **New tabs and spaces.** Three new daemon endpoints run `herdr-app do tab.new` and `herdr-app do space.new`. The phone picks only an agent kind (Claude Code or Codex), a space, or a folder from Herdr's recent list, and an optional first message. The daemon builds the program arguments itself.
3. **Usage.** The usage panel names the windows "Current session" and "Current week", like the Claude Code `/usage` screen, and shows "Resets in 2 h 14 min" in place of a clock time.
4. **Native question input.** Questions open in a bottom sheet. A multi-select shows real check boxes, and each tap is still one guarded key. "Type something" becomes a key that opens the text field on the Mac. The phone then shows a text box, and its Send pastes the text into that field under the full approval guard.
5. **Clean user text.** The daemon removes the `<pasted_content id="…">` wrapper and keeps the text around it. A whole `<hc from="…">` message shows with its sender, for example "t1zq ›".

Practical consequence: the phone gets two new powers, starting an agent and typing into a question's text field. SR-2, FR-12 and ADR 0003 change, and three new ADRs record the rules. One question is open for the user: whether a Codex tab starts with `--no-daemon` (section 7).

## 2. Current behaviour

Revision inspected: `herdr-remote` `main` at `d27db05aa087b7e9c415e4043afb686474933e0f`. Android paths are under `android/app/src/main/java/dev/herdrremote/`.

### Transcript reload

- `Transcript` reloads each 1 s only while `working` is true (`ui/AgentScreen.kt:385-393`). The effect stops when `working` goes false.
- `AgentViewModel` reloads once when the hc turn changes (`ui/AgentViewModel.kt:140-151`). The header shows the model from the transcript page (`ui/AgentScreen.kt:106`, `:124`).
- hc sends the `done` status first and the turn after it (`daemon/testdata/events-probe.jsonl:39-40`). So the last reload is the turn reload.
- The daemon reads the file fresh and drops a partial last line (`daemon/transcript.go:224-240`). A second read gets a record that was not complete at the first (`daemon/transcript_test.go:311-323`).
- `mergeTail` keeps the old items only when the new page overlaps their end (`ui/AgentViewModel.kt:41-48`). An older page that lands after a newer one replaces the items, and drops the newest. `refresh` and `loadOlder` are not serialized (`ui/AgentViewModel.kt:161-203`).
- **Cause:** the one reload at the turn end can read the file before Claude Code writes the last record, and nothing reloads after it. The write delay was not measured.

### Spaces

- `/v1/spaces` runs `herdr-app ls` (`daemon/state.go:382`). `refreshLayout` reads only `id`, `name`, `machine` and the tabs (`daemon/state.go:287-300`).
- `herdr-app ls` gives each space `{id, name, folder, machine, active, tabs}`, and a `recent` list of 20 `{name, folder}` (checked on this Mac).
- `herdr-app do tab.new {name, space, folder, argv, task, mod, props, focus}` and `space.new {name, folder, tab, argv, task, machine, focus}` exist (`herdr-app commands`). `herdr-app do` takes flags or one JSON object. `tab.new` uses the focused terminal's folder when no folder is given.
- The runner is the only place that builds a command. It uses a bare environment and fixed argument shapes (`daemon/run.go:86-106`, `:130-134`). Terminals start in herdr-core, which keeps its own login environment (`hc --skill`).
- The request claim, the rate limit and the audit lines guard decisions and messages (`daemon/actions.go:98-166`, `:599-661`). `rebuild` restores request ids after a restart only for the audit actions `decision` and `message` (`daemon/actions.go:62-70`).
- The space screen shows the space object that it got, and does not add new agents by itself (`ui/ListScreens.kt:211-217`, ADR 0016 Consequences).

### Usage

- Windows come as `{name: "5h" | "7d" | …, used_percent, resets_at}` (`daemon/usage.go:34-38`, `:96-100`).
- `UsageMeter` shows "5 h", "N% used", a bar and "Resets Today 14:30" (`ui/UsagePanel.kt:323-375`; `resetTime` and `displayName` at `:396-405`). The panel already keeps a Mac-adjusted time (`ui/UsagePanel.kt:135-149`).

### Questions

- `parseQuestion` gives one key for each numbered option. It adds `tab` (Next) after a multi-select and leaves out "Type something" (`daemon/actions.go:244-290`).
- The prompt hash covers the whole block (`daemon/actions.go:294-300`), so each check box toggle gives a new hash.
- Each key is one guarded `POST /decision`. After the key, the daemon runs the Mac-idle check (Rule 8) and a settle loop that reports `applied` when the screen changes (`daemon/actions.go:419-578`, settle loop at `:555-576`).
- `HC.Send` always sends `force: false` (`daemon/hc.go:509-517`). hc refuses a blocked program without `force` and waits about 3 s for the Mac to be idle (`docs/interfaces.md:35-37`). The fake hc refuses every send to a blocked terminal and ignores `force` (`daemon/fake_test.go:136-143`, `:174-184`). The tests prove "no `force: true`" today (`docs/testing.md:43`).
- `cleanMessage` drops control characters but keeps newline and tab. The 4000 limit counts runes (`daemon/actions.go:583-617`). In a question, `tab` is the Next key (`docs/interfaces.md:136`).
- `Approval` shows the prompt inline above the transcript, with a `KeyButton` for each option (`ui/AgentScreen.kt:209-325`). A hint tells the user to pick "Chat about this" for a free answer (`ui/AgentScreen.kt:285-290`).
- `PromptView.approvable` is `actionable && options.isEmpty()` (`net/Models.kt:81-82`). The blocked alert shows Approve and Deny when it is true (`watch/WatchService.kt:312`).
- Material3 is a dependency (`android/app/build.gradle.kts:48`). No screen uses a sheet or a dialog yet.

### User text

- `claudeItems` and `claudeWrapper` remove the Claude Code command wrappers from whole-message user records (`daemon/transcript.go:349-500`, ADR 0028). `transcriptItem` is `{role, kind, text, ts}` (`daemon/transcript.go:26-31`).
- In the newest 400 transcripts on this Mac, 453 user string records have the paste wrapper:
  - Each has exactly one `<pasted_content id="H">` and one `</pasted_content id="H">`, with a hex id. The close tag repeats the id.
  - A newline follows the open tag and comes before the close tag.
  - 440 are the whole message. 13 have typed text before or after.
  - 437 hold one whole `<hc from="…">…</hc>`. 32 more `<hc from>` messages have no paste wrapper. A sender is an address, sometimes with a name: `t1zq` or `t12n review-impl`.
- Of 31 phone sends since 20 November (audit times matched to record times), 30 arrived as plain text, 4 of them multi-line. One long multi-line send arrived wrapped. So the wrapper does not depend on where the text came from.
- `TranscriptRow` labels a `user` `text` item "you ›" (`ui/AgentScreen.kt:624`).

## 3. Decisions

| #   | Decision | Why | Strongest rejected alternative |
| --- | -------- | --- | ------------------------------ |
| 1   | One reload loop in `Transcript`, started again when `working` changes and when the screen starts. It reloads at once, then each 1 s while working, or 1 s, 3 s, 8 s and 18 s after work ends, then each 30 s. The turn-change reload stays. | The cause is that no reload follows a turn reload that came too early. A loop with no end does not assume a maximum write delay. A restart on `working` catches work started at the Mac at once. The 30 s rate keeps an idle open screen near 2 KiB/s, not 12 KiB/s at a 5 s rate. The turn reload keeps the header model fresh on the Live tab. | Reloads at 1 s, 2 s and 4 s after work ends, then none: it still assumes the write ends within 4 s. A daemon change signal: a new API shape for a fix that the app can make. |
| 2   | One mutex in `AgentViewModel` covers each reload and each "Load earlier", from the request to the state update. "Load earlier" reads its cursor inside the lock. | An older page that lands after a newer one replaces the items (`mergeTail`). With one request at a time, the later request always shows the later file. | Drop a page that is shorter than the items: it would also drop a real change of source. |
| 3   | Multi-select: one guarded key for each tap, as today. Options get a `checked` flag (true, false, or absent) from `[✔]` and `[ ]`. The phone shows only the state from the last prompt read. | SR-6: one user action causes at most one key press (`docs/product.md:165`). The hash covers the check boxes, so a set of keys would press keys on screens that the user did not see. | One request with a set of keys: it breaks SR-6 and the hash guarantee. |
| 4   | "Type something" is a normal key. After it, the prompt parser knows the text-field screen (markers from the probe in step 4) and returns `input: true` with its own hash. A new decision `text` carries the answer. It runs the full guard on that fresh hash, then `terminal.send` with `force: true` and no caller, under the terminal lock. Then Rule 8 and the settle loop run as for a key. | Two user actions give two inputs, so SR-6 holds. The guard proves that the screen is the text field before the Enter that `terminal.send` presses. | The key and the text in one request: two inputs from one action, and the Enter could land on a screen that nobody checked. |
| 5   | The text answer: the daemon refuses a newline, a tab or any other control character (400) before it cleans the text. It counts at most `messageLimit` (4000) runes. If the probe finds no stable marker for the text field, "Type something" stays Mac-only and the implementer reports it. | A newline could submit early. A tab is the dialog's Next key. A refusal shows the user that the text did not go. No marker, no paste: fail closed. | Strip the characters and paste the rest: the user's text changes without a word to them. |
| 6   | Questions show in a Material3 `ModalBottomSheet` that fits its content and scrolls. A dismissed sheet leaves a "question waiting" bar that opens it again. Permission prompts stay inline. | The user asked for a pop-up when a question needs room. One rule for all questions is simpler than a size rule. | Inline, with a sheet only for long questions: a size rule to build and test. |
| 7   | `approvable` is true only for a permission prompt: actionable, no options and not `input`. | The text-field screen is actionable and has no options, so today's rule would show Approve and Deny inline and in the blocked alert. | Leave the rule: an Approve on a text field would press a key that nobody meant. |
| 8   | Item 2 endpoints: `GET /v1/recent`, `POST /v1/spaces {request_id, agent, folder, message?}` and `POST /v1/spaces/{id}/tabs {request_id, agent, message?}`. | Each endpoint does one thing, next to the existing `GET /v1/spaces`. A folder that must equal a fresh recent entry needs no token state. | One `POST /v1/launch` with a space or a recent token: a union that needs an exactly-one rule, and token state for no safety gain. |
| 9   | The daemon builds the arguments. `agent: "claude"` gives `["claude"]` and `agent: "codex"` gives `["codex", "--no-daemon"]`, subject to the user's answer in section 7. Nothing else. The space must be in a fresh `herdr-app ls`, local, with a folder; the tab gets that folder. A new space's folder must equal a `recent[].folder` from a fresh `ls`. `machine` is empty and `focus` is false. The message goes through `cleanMessage` and the 4000 rune limit and becomes the `task`. `herdr-app do` gets one JSON object from `json.Marshal`. | The phone never sends a program or a path that the Mac did not offer. `hc --skill` says that Codex under hc must run with `--no-daemon`, and without it a Codex transcript shows only terminal text (FR-8, `docs/interfaces.md:180-191`). One JSON object keeps phone text out of the flags. | Herdr's own new-menu list: it can hold a plain shell. Plain `codex`: its tab shows only terminal text. |
| 10  | Creation uses the request claim, the rate limit and audit lines before and after, under a new audit action `launch`, which `rebuild` restores. No Mac-in-use guard. A timeout is `outcome_unknown` and the app never retries it. | SR-6 covers a retry and a daemon restart, so a retry must never make a second tab. `focus: false` does not move the Mac's view, so the guard has nothing to protect. | Run the Mac-in-use guard: it refuses for no gain. |
| 11  | Paste: in the string branch of `claudeItems`, for `user` records that `claudeWrapper` does not match. Exactly one open and one close tag with the same hex id, a newline after the open tag and a newline before the close tag. The item text is the text with the two tags and those two newlines removed, trimmed only at its ends. Then, if the text is one whole `<hc from="X">…</hc>`, the item text is the inside and `from` is `X`. Anything else stays raw. | 453 of 453 records have this shape. A quoted pair inside a sentence has no framing newlines and stays raw. ADR 0028's rule holds: a miss shows raw text and loses no words. | Strip tags anywhere, or normalize blank lines: typed text could change. |
| 12  | `from` is a new optional field on a transcript item. The app labels such an item "X ›" in place of "you ›". iOS ignores it. | Additive. The user chose to see the sender. | Put the sender into the text: the label and the copied text would mix. |
| 13  | Usage: app only. "5h" shows as "Current session", "7d" as "Current week", other names as today. The reset line is "Resets in 2 h 14 min": "in 14 min" under an hour, "in 3 d 4 h" over a day. It updates each minute. The Stale and Reset states stay. | `resets_at` is already in the response. Only the phone knows the time at which it draws. | Format in the daemon: the text goes stale on the phone. |
| 14  | Three new ADRs: 0029 paste and agent-message wrappers (amends 0028); 0030 native question input (amends 0021 and 0003); 0031 tabs and spaces from the phone (amends SR-2, 0003 and 0016). Items 1 and 3 change only the docs that describe them. | `AGENTS.md`: a new decision gets an ADR, with the docs in the same commit. | One ADR for everything: three unrelated decisions in one record. |

## 4. Scope and acceptance criteria

Delivered: the daemon and Android changes, their tests, ADRs 0029 to 0031 and the doc updates.

Excluded:

- iOS UI. The daemon fixes reach iOS, which ignores `from` and the new fields.
- Codex questions and Codex transcript parsing.
- Closing, renaming or moving tabs and spaces. Remote machines. A plain shell or any program other than the two in decision 9.
- New usage sources.

Acceptance criteria:

1. After an agent's turn ends, its last reply shows on the open transcript screen within 10 s, with no send. Work started at the Mac shows within 3 s while the screen is open.
2. Two reloads, or a reload and a "Load earlier", never run at the same time. An older page never replaces a newer one.
3. A user record that is one framed paste wrapper shows only its inside text. Typed text before or after it stays, in order. A record with a broken, unframed or second wrapper shows raw.
4. A whole `<hc from="X">body</hc>`, alone or inside a paste wrapper, shows as "X › body".
5. The usage panel shows "Current session", "Current week" and "Resets in …", with no clock time. A reset in the past never shows a negative time.
6. A multi-select shows check boxes that match the Mac. Each tap toggles one box on the Mac, under the guard.
7. "Type something" opens the field on the Mac. The phone's text answer lands in that field and submits, under the guard. A changed screen, a stale hash, a newline or a tab refuses the answer and pastes nothing. The text-field screen never shows Approve or Deny, inline or in an alert.
8. A question shows in a bottom sheet that scrolls. A dismissed sheet can open again.
9. The phone can make a tab with Claude Code or Codex in an existing local space, and a space from a recent folder, each with an optional first message. The new agent shows on the phone without leaving the screen.
10. The daemon refuses an unknown agent, a space that is not in a fresh `ls`, a remote space, a space with no folder, and a folder that is not in the fresh recent list. It never runs a program other than the two fixed argument lists.
11. A retry with the same request id makes no second tab or space, also after a daemon restart.

## 5. Implementation plan

### Step 1: transcript reload loop

- **Change.**
  - `ui/AgentScreen.kt` `Transcript`: replace the `LaunchedEffect(working)` loop with one loop keyed on `working`, under `repeatOnLifecycle(STARTED)`. It reloads at once, then waits 1 s while working, or 1 s, 3 s, 8 s, 18 s after work ends, then 30 s. Put the wait schedule in a pure function. Update the `ponytail:` note: the idle cost is one last page (about 60 KiB) each 30 s; an "after" cursor is the upgrade.
  - `ui/AgentViewModel.kt`: one `Mutex` around `refresh()` and the request and update of `loadOlder()`, with the cursor read inside the lock. Keep the turn-change reload.
  - `docs/architecture.md:327`: the new reload rule.
- **Implements.** Decisions 1 and 2.
- **Invariant.** One request at a time. Fails toward a late reply, at most one 30 s wait, never toward a lost one.
- **Verified today.** Section 2, transcript reload.
- **Depends on.** None.
- **Check.**
  - Unit test (proposed) for the wait schedule.
  - View-model test (proposed): two overlapping `refresh` calls whose fake responses come back in reverse order. The newer items stay. The test fails without the mutex.
  - On the phone: send a prompt, keep the transcript open, and see the last reply with no second send. Leave the Live tab and come back, and see the transcript up to date.

### Step 2: paste and agent-message wrappers

- **Change.**
  - `daemon/transcript.go`: a pure helper next to `claudeWrapper` for decision 11, called in the string branch for `user` records when `claudeWrapper` does not match. `transcriptItem` gets `From string` with `json:"from,omitempty"`.
  - `daemon/transcript_test.go`: tests for each case in the check.
  - `net/Models.kt` `TranscriptItem.from` (default empty). `TranscriptRow` shows "X ›" for an item with `from`.
  - Docs: ADR 0029 (proposed), `docs/README.md` ADR table, `docs/api.md` (transcript item), `docs/interfaces.md` (the paste and `<hc from>` record shapes), `docs/architecture.md` (transcript rules).
- **Implements.** Decisions 11 and 12.
- **Invariant.** A miss shows the raw text. No words go.
- **Verified today.** Section 2, user text.
- **Depends on.** None.
- **Check.**
  - `cd daemon && go test ./...`: a whole wrapper; text before and after; mismatched ids; two wrappers; a pair quoted inside a sentence (no framing newlines) stays raw; an `<hc from>` inside a paste; a bare `<hc from>`; an `<hc from>` with extra text around it stays raw text; a sender with a name; a command record is unchanged.
  - On the phone: a long multi-line send shows clean.

### Step 3: usage panel

- **Change.** `ui/UsagePanel.kt`: `displayName` and the reset line per decision 13, with the countdown text in a pure function and a tick each minute. A unit test. `docs/product.md` FR-16, and `design/usage.html` where it shows the old text.
- **Implements.** Decision 13.
- **Invariant.** The Stale and Reset states show as today. A past reset never shows a negative countdown.
- **Verified today.** Section 2, usage.
- **Depends on.** None.
- **Check.** A unit test (proposed) for the countdown text: 14 min, 2 h 14 min, 3 d 4 h, a past time. A phone screenshot.

### Step 4: probe the text field

- **Change.** No product code. With a probe Claude Code agent that calls `AskUserQuestion` in a scratch folder, as for ADR 0021, record:
  - the screen after the "Type something" digit, and a stable marker for the text field;
  - what a forced paste (`hc send --force`) plus Enter does in a single choice, a multi-select and a two-question dialog: does it submit, go to the next question or reach the review screen;
  - what happens when the field already holds text, and what `esc` does there.
  - Write the facts to `docs/interfaces.md` "Claude Code questions". Write down the race that stays: a Mac key press between the check and the paste (`docs/interfaces.md:35-37`).
- **Implements.** Decisions 4 and 5.
- **Invariant.** No phone path pastes into a question until this is done.
- **Verified today.** "Type something" opens a text field on the Mac (`docs/interfaces.md:120-145`). Its screen was never recorded.
- **Depends on.** None.
- **Check.** The facts are in `docs/interfaces.md`. If no stable marker exists, steps 5 and 6 build the check boxes, `approvable` and the sheet only, and the text answer is reported as blocked.

### Step 5: daemon question input

- **Change.**
  - `daemon/actions.go`: `checked` on `promptOption`; the "Type something" option as a key; the text-field screen gives `input: true` with its own hash; decision `text` in `handleDecision` with the full guard, the refusals of decision 5, then the forced send, then Rule 8 and the settle loop as for a key (`daemon/actions.go:555-576`). Audit action `decision`, decision `answer:text`, with the length, never the text.
  - `daemon/hc.go`: a forced send method used only by the `text` decision.
  - `daemon/fake_test.go`: the fake accepts a send to a blocked terminal only with `force: true`, and records `force`.
  - Docs: ADR 0030 (proposed), amendments to ADR 0003 and ADR 0021, `docs/product.md` FR-12, `docs/api.md` (`checked`, `input`, decision `text`), `docs/architecture.md:68-72` (the allowed hc use) and the prompt card row at `:326`, `docs/testing.md:43`.
- **Implements.** Decisions 3, 4 and 5.
- **Invariant.** No paste without a fresh text-field screen whose hash the phone sent. Every check fails toward a refusal. Only the `text` decision can send with `force: true`.
- **Verified today.** Section 2, questions.
- **Depends on.** Step 4.
- **Check.** `go test ./...`: a `text` decision on a permission screen, on an option screen, with a stale hash, with a newline and with a tab is refused and sends nothing; on the field screen it sends once with `force: true`; a repeated request id sends nothing; a plain message still sends `force: false`.

### Step 6: app question sheet

- **Change.**
  - `ui/AgentScreen.kt`: questions in a `ModalBottomSheet` with check boxes, a text box and Send when `input` is true, and the "question waiting" bar. Remove the "pick Chat about this" hint when the "Type something" key exists.
  - `net/Models.kt`: `checked`, `input`, and `approvable` per decision 7.
  - `ui/AgentViewModel.kt` and `net/Api.kt`: the `text` decision.
- **Implements.** Decisions 3, 4, 6 and 7.
- **Invariant.** The phone shows only what the last prompt read shows. No local check state that the Mac does not have.
- **Verified today.** Section 2, questions.
- **Depends on.** Step 5.
- **Check.**
  - Unit test (proposed): `approvable` is false for an `input` prompt.
  - On the phone, with a probe agent: a single choice, a multi-select, a text answer, a dismissed and reopened sheet, and the blocked alert on the text-field screen with no Approve or Deny.

### Step 7: daemon tabs and spaces

- **Change.**
  - `daemon/run.go`: two fixed shapes for `herdr-app do`, each with one JSON object.
  - `daemon/state.go`: read `folder` and `recent` from `herdr-app ls`.
  - `daemon/api.go` and a handler file: the three endpoints, the checks of decision 9, and the guard of decision 10. `daemon/actions.go` `rebuild`: restore the `launch` action.
  - Tests with the fake runner.
  - Docs: ADR 0031 (proposed), `docs/product.md` SR-2 and a new FR, ADR 0003 and ADR 0016 amendments, `docs/api.md`, `docs/architecture.md`.
- **Implements.** Decisions 8, 9 and 10.
- **Invariant.** Only the two fixed argument lists can run. Every check fails toward a refusal.
- **Verified today.** Section 2, spaces.
- **Depends on.** The user's answer on `--no-daemon` (section 7), or the default.
- **Check.**
  - `go test ./...`: each refusal in criterion 10; a retry with the same request id in one process and after a restart (criterion 11); the JSON that reaches the runner for each agent, with and without a message.
  - On the Mac, once: the daemon starts Claude Code and Codex through `tab.new`, the first message arrives, and each new terminal reports as an agent. Close the test tabs after.

### Step 8: app tabs and spaces

- **Change.**
  - `ui/ListScreens.kt`: "New tab" on the space screen and "New space" on the spaces screen, with the recent list, the agent choice and an optional message.
  - After a success, reload the spaces and update the open space screen, so the new agent shows when it reports.
  - `net/Api.kt` and `net/Models.kt`.
- **Implements.** Decision 8.
- **Invariant.** The app checks the biometric gate first, as for a send. An unknown outcome shows as such and is not retried.
- **Verified today.** Section 2, spaces.
- **Depends on.** Step 7.
- **Check.** On the phone: make a tab and a space, and see the new agent on the open screen.

### Step 9: phone check

- Over `adb`, with screenshots, criteria 1 and 3 to 9. Never lock, turn off or reboot the phone.

## 6. Testing strategy

- Commands (from `AGENTS.md`):
  - Daemon: `cd daemon && go test ./...` (about 80 s).
  - App: `cd android && JAVA_HOME=/opt/homebrew/opt/openjdk@17 ANDROID_HOME=/opt/homebrew/share/android-commandlinetools ./gradlew testDebugUnitTest assembleDebug`.
  - Format: `scripts/format.sh --check`.
  - Install: `scripts/install.sh` (daemon), `adb install -r android/app/build/outputs/apk/debug/app-debug.apk` (`adb` is in `/opt/homebrew/share/android-commandlinetools/platform-tools/`).
- Map:
  - Criteria 1 and 2: step 1 (schedule test, overlap test, phone).
  - Criteria 3 and 4: step 2 (daemon tests, phone).
  - Criterion 5: step 3 (unit test, screenshot).
  - Criteria 6 to 8: steps 4 to 6 (probe facts, daemon tests, `approvable` test, phone with a probe agent).
  - Criteria 9 to 11: steps 7 and 8 (daemon tests, the Mac check, phone).
  - All on the device: step 9.
- Setup: the paired phone over `adb`, Herdr.app open, and a probe Claude Code agent in a scratch folder for steps 4 and 6. The proposed tests are named in each step. None has run yet.

## 7. Constraints and open questions

- **Question for the user (non-blocking assumption, step 7):** the approved brief said a new tab starts the agent with "no extra flags". The plan starts Codex with `codex --no-daemon`, a mode flag that gives no extra permission. Without it, a Codex tab started from the phone shows only terminal text, not a transcript (`docs/interfaces.md:180-191`), and `hc --skill` says that Codex under hc must use it. Recommendation: `--no-daemon`. If the user says no, decision 9 uses `["codex"]`.
- **Blocker for the text answer only:** a stable text-field marker from the probe (step 4). If there is none, the text answer stays Mac-only, and steps 5 and 6 still deliver the check boxes, `approvable` and the sheet.
- **Ready:** steps 1, 2, 3, 4 and 8 after 7. Step 7 is ready with the recommended default.
- **Assumptions:**
  - Claude Code writes the last record shortly after the turn event. The loop does not depend on how long.
  - A new Claude Code tab in a folder from a space or the recent list is past its trust prompt. Step 7's Mac check shows this. A tab that stops at a trust prompt still shows as a blocked agent, or as a terminal on the Mac.
  - herdr-core starts the new terminal with its own login environment, so the daemon's bare environment does not reach `claude` or `codex`. Step 7's Mac check shows this.
- **Implementation discretion:** names of new functions and files, the sheet's layout within the Pane design system, the exact countdown wording in other cases.

## 8. For the implementer

- Before you start, check that `main` is still at the revision in section 2, or that the files it names have not changed in the parts it cites. Read `AGENTS.md` and `docs/design.md`.
- Work in step order. Steps 1, 2 and 3 are independent and small. Step 4 is a probe and comes before 5 and 6. Step 7 comes before 8.
- Each step ends with its check, the three checks from `AGENTS.md`, and one commit. Never push.
- Write as-built notes in a dated "As built" section at the end of this document.
- Stop and report:
  - The probe shows that a forced paste can submit on a screen other than the text field, or there is no stable marker.
  - `herdr-app do` cannot take one JSON object, or a new terminal does not start from the daemon.
  - Any step needs an hc method, a key or a program outside its decision.
- Resolve alone: layout details, test names, helper names, wording that fits the house style.

## 9. Verification status

- Inspected: `herdr-remote` `main` at `d27db05`. The orchestrator checked every file reference against that revision, and the record shapes and phone sends on this Mac (shapes and counts only).
- Two agents checked the draft. They agreed with all of its decisions and found gaps in the steps. This plan fixes each gap: the SR-6 line, the restart recovery for `launch`, the rune limit and the tab refusal, the overlap test, a loop keyed on `working`, the fake hc, `approvable`, the "Chat about this" hint, the doc lines, the framing rule for pastes and the update of the open space screen.
- Not checked by the agents: two changes made after their check. The idle reload rate is 30 s in place of 5 s, after a cost of about 43 MB an hour at 5 s that one agent raised. The turn-change reload stays, because removing it leaves the header model stale on the Live tab. Both are small and reversible.
- Not measured: the delay between the turn event and the last transcript write.

## Decisions before implementation (2026-12-15)

- The user started implementation with `/council implement using opus5.5` and did not answer the question in section 7. The recommended default applies: a Codex tab started from the phone runs `["codex", "--no-daemon"]` (decision 9). If the user later asks for plain `codex`, only that argument list changes.
- The text answer stays conditional on the probe in step 4, as section 7 says. No other blocker exists, so every step is authorized.

## As built (2026-12-15)

Revision check: `main` was at `d27db05`, as in section 2. Implementer: `phone-ux-fix-impl`. The work stopped after step 4, at a stop condition in section 8.

- **Step 1, done (`e441056`):** `TranscriptLoader` in `ui/AgentViewModel.kt` holds the pages and one `Mutex` for `refresh` and `loadOlder`. `loadOlder` reads its cursor inside the lock. `reloadWait` gives the schedule. One `LaunchedEffect(working)` loop under `repeatOnLifecycle(STARTED)` runs in `Transcript`. The turn-change reload stays. Tests: `TranscriptLoaderTest` (schedule, overlap). The overlap test failed with the lock removed, as required. `docs/architecture.md` updated.
- **Step 2, done (`f4a2afe`):** `userText`, `unwrapPaste` and `hcMessage` in `daemon/transcript.go`, and `transcriptItem.From`. `TestTranscriptPasteAndAgentMessages` covers each case in the step's check. The app labels an item with `from` as "X ›". ADR 0029, with ADR 0028 amended. `docs/README.md`, `api.md`, `interfaces.md` and `architecture.md` updated.
- **Step 3, done (`89596ba`):** `usageWindowName` and `usageResetLine` in `ui/UsageState.kt`, with tests in `UsageStateTest`. The panel's existing tick each minute updates the line. `docs/product.md` FR-16, `docs/design.md` and `design/usage.html` updated.
- **Step 4, done, and it hit the stop condition (`4d0fa12`):** the facts are in `docs/interfaces.md`, "Claude Code 2.1.346: questions and the text field".
  - A forced paste and Enter submits a single-choice answer also from the plain question screen, with no digit first. Section 8: "a forced paste can submit on a screen other than the text field". Stop.
  - In a multi-select, the "Type something else" digit only ticks a box. No text-field screen shows, so no stable marker exists there.
  - Drift beyond the plan: Claude Code is now 2.1.346 (the docs say 2.1.295). The question header is `Ask · …` with no `←`/`☐`/`☒`, the hint says `esc to cancel` (lowercase), and "Chat about this" is gone. Permission prompts also end with a lowercase `esc to cancel`. So `questionBlock`, `hasMarkers` and `promptBlock` (`daemon/actions.go:178`, `:213`, `:222-238`, `:351`) match no prompt today. Every question and permission prompt is view-only on the phone. It fails safe, and it was broken before this task.
- **Steps 5 to 9: not started.** Steps 5 and 6 parse questions with markers that no longer match. Their checks cannot pass without new markers, and no decision covers them. Steps 7 and 8 do not depend on questions, but section 8 says to stop and report.

Assumptions:

- "1 s, 3 s, 8 s and 18 s after work ends" are reload times from the loop start, so the waits are 1, 2, 5 and 10 s.
- The `<hc from>` body is trimmed at its ends. A message with a second `<hc from="` or `</hc>` stays raw.
- A past reset shows "Scheduled reset passed", and a stale reading shows "Scheduled reset in …". Minutes round up. "2 h" and "3 d" show without a zero part.

Deviations:

- The on-phone checks of steps 1 to 3 did not run. No phone was attached to `adb` (no USB, no wireless device). The daemon was installed with `scripts/install.sh` and runs. The app is built but not installed.

Left for the plan owner:

- Decide new question and permission markers for Claude Code 2.1.346, and fix `daemon/actions.go`. Phone approvals do not work until then.
- Decide whether a text answer can be safe, given that a paste on the plain question screen submits. One option: the guard requires the cursor on the "Type something else" line and the `enter to submit` hint in the fresh block. The race in `docs/interfaces.md` stays.
- Resume with steps 7 and 8, which are independent of questions, then 5, 6 and 9 after the amendment. Run the phone checks of steps 1 to 3 with the phone on `adb`.

## Decisions before resuming (2026-12-15)

The user approved these after the stop at step 4. They amend the plan. Where they differ from sections 3 to 8, they win. The probe facts are in `docs/interfaces.md`, "Claude Code 2.1.346: questions and the text field".

1. **New step 4b, before step 5: prompt checks for Claude Code 2.1.346.** Phone approvals and answers work again, on the old and the new screens.
   - **Change.** `daemon/actions.go`: `hasMarkers` for Claude Code matches `1. Yes` and `esc to cancel` with no regard to case. `questionBlock` also knows the new header line (`Ask · …`, or `Ask` followed by the question names). The question check accepts `esc to cancel` with no regard to case, or `Submit answers`. "Type something" matches the old label and the new "Type something else". Codex markers do not change. Tests for each new screen from the probe facts and for each old screen that the tests already hold. `docs/interfaces.md` and `docs/architecture.md` where they name the markers.
   - **Next in a multi-select.** Probe which single key moves from a multi-select to the next question or the review screen without submitting. If it is `tab`, nothing changes. If it is another single key, add only that key, only for that use, under the full guard, and record it in ADR 0030 as an amendment of ADR 0003. If no key does it safely, the check boxes still work and the user moves on at the Mac; report it.
   - **Invariant.** A screen that matches neither layout stays view-only. Fails toward view-only.
   - **Check.** `go test ./...` with the new screens. With a probe agent: the phone's prompt view (`GET /v1/terminals/{t}/prompt`, or the app) shows actionable keys for a permission prompt, a single choice, a multi-select and the review screen.
   - **Commit.** Its own commit, before step 5.
2. **Text answer, single choice.** `input: true` only when the fresh block shows the cursor on the "Type something else" line (`❯ N. Type something…`) and the hint has `enter to submit`. The `text` decision needs the hash of that block, then the forced paste. This replaces the plan's text-field screen marker.
3. **Text answer, multi-select.** `input: true` only when the fresh block shows the "Type something else" box ticked (`[✔] Type something else`, the label not yet replaced). The forced paste fills that option, and Enter moves the cursor to Submit. Nothing is submitted. The user then submits with Next, as for any multi-select.
4. **The stop condition in section 8** about a forced paste that can submit on another screen is replaced by rules 2 and 3: the guard pastes only on a fresh screen with those markers, whose hash the phone sent. The race in `docs/interfaces.md` (a Mac key press between the check and the paste) stays, and ADR 0030 names it.
5. **Steps 7 and 8** are built in this turn too, after steps 4b, 5 and 6.
6. **Order:** commit this section first, then 4b, 5, 6, 7, 8, 9. **Step 9** runs only if `adb devices` lists the phone. If not, it is reported as not run, with the phone checks of steps 1 to 3.

### As built, second turn (2026-12-15)

Implementer: `phone-ux-fix-impl`. The decisions section is committed (`82ee64c`). The work stopped at step 7, at a decision that cannot be honoured.

- **Step 4b, done (`af6ef79`):** `questionHeader` knows the `Ask · …` and `Ask  …` headers. `dialogEnds`, `hasMarkers` and the question check match `esc to cancel` with no regard to case. A description line must reach the option's label column (after a check box), so the indented key hint and `Submit` are not details. Fixtures `screen-claude2-*.txt` come from a probe. `TestQuestionOptions` and `TestPromptActionableOnClaude2Screens` cover the new and the old screens. A screen that matches neither layout stays view-only.
  - **Next:** `tab`. With two questions, it moves from a multi-select to the next question or to the review screen, so no new key. A one-question multi-select has no review screen: `tab` moves the cursor to `Submit`, and Enter there submits. The user ends that case on the Mac.
  - **Live check:** the daemon's own `prompt()` against a probe showed actionable keys for a permission prompt, a single choice, a multi-select (with the checked state after a toggle) and the review screen. This used a throwaway test with the real hc client, not the manual harness, because the harness pairs a generated phone key.
- **Step 5, done (`e75e27f`):** `checked`, "Type something" as a key, `textField` (rules 2 and 3), `input`, the `text` decision, `HC.SendForce`, and the fake refuses a blocked send without `force`. ADR 0030, with ADRs 0003 and 0021 amended. `TestTextAnswer` and `TestTextFieldInAMultiSelect` cover the step's check. A live check showed `input: true` on both field screens.
- **Step 6, done (`2ac75ee`):** `QuestionSheet` (`ModalBottomSheet`, square, flat, no drag handle), `CheckRow`, `AnswerField`, a "? Question waiting · open" key, `answerText`, and `approvable` per decision 7, with a unit test in `TextsTest`.
- **Step 7, blocked. The code is in the working tree, not committed:** `daemon/launch.go`, `launch_test.go`, `run.go` (`herdrAppNew`), `api.go` (routes), `actions.go` (`rebuild` restores `launch`) and `fake_test.go` (`do`). `go test ./...` and the format check pass.
  - **The Mac check:** `tab.new` through the daemon's runner (bare environment) started Claude Code and Codex. Both reported as agents, and the first message arrived.
  - **The finding:** `herdr-app` puts the task into the program's argv: `zsh -lic '"$@"; exec "$0" -li' zsh claude <task>`. A task of `--version` ran `claude --version`, and the tab was left with a login shell. So a phone message that starts with `-` becomes a flag, for example `--dangerously-skip-permissions`. Decision 9 ("one JSON object keeps phone text out of the flags") does not hold, and criterion 10 fails.
  - **Also:** when the agent exits, the tab keeps a plain login shell. The phone cannot send to it, because it is not an agent.
- **Steps 8 and 9: not started.** No phone was attached to `adb` during this turn. The phone checks of steps 1 to 3 and 6 did not run.

Assumptions:

- An option label keeps its check box (`[✔] Small`), so iOS still shows the state. Android shows `name`, the label without the box.
- When the key hint says `enter to submit`, the prompt has no option keys: a probe showed that a digit types into the field there. A field that already holds text typed on the Mac is view-only.
- The text decision's 400 for a control character shows as "Write the answer on one line, with no tabs."

Left for the plan owner (step 7):

- Choose one:
  1. Refuse a message whose first character is `-` (400). This is the smallest change, and it fails closed.
  2. Put `--` at the end of each fixed argv, so the task always comes after the options. This needs a check that both CLIs read `--` as the end of options.
  3. Send no task with `tab.new`. Send the first message on the guarded message path after the agent reports idle.
- Recommendation: 1, and 2 too if a probe shows that both CLIs accept `--`.
- The installed daemon dates from the first turn, so phone approvals stay broken until it is installed again. `scripts/install.sh` builds the working tree, which holds the step 7 code, so I did not install it. Install it after step 7 is settled, or from a clean tree at `2ac75ee`.

## Decision on the first message (2026-12-15)

The user chose to keep the optional first message, with two guards. This amends decision 9 and step 7. `herdr-app` runs `zsh -lic '"$@"; exec "$0" -li' zsh <argv…> <task>`, so the task is one quoted argument that the shell does not read, but a task that starts with `-` reaches the program as an option.

1. **Refuse a leading dash.** After `cleanMessage`, the daemon skips leading whitespace (spaces, tabs, newlines). If the first character left is `-`, it refuses the request with 400 and runs nothing. The app shows the reason in words, for example "A first message cannot start with -." This holds for both endpoints.
2. **End of options.** Probe first, in a scratch folder: does `claude -- "<text>"` start Claude Code with the text as its first prompt, and does `claude -- --version` treat `--version` as prompt text, not as an option? The same for `codex --no-daemon -- "<text>"`. For each CLI where both are true, its fixed argv puts `--` before the task: `["claude", "--", task]` and `["codex", "--no-daemon", "--", task]`. With no task, no `--`. For a CLI where the probe fails, only rule 1 applies, and the As built note says so.
3. **Tests.** A message that starts with `-`, and with whitespace then `-`, is refused, and nothing reaches the runner. The JSON that reaches the runner has `--` before the task only for the CLIs that passed the probe.
4. **ADR 0031** records the finding and both guards. Criterion 10 now also reads: the daemon refuses a first message whose first non-blank character is `-`.
5. **Then** steps 8 and 9 as planned. After step 7 is committed, install the daemon with `scripts/install.sh` (the tree then holds no uncommitted daemon code), so that phone approvals work again.

### As built, third turn (2026-12-15)

Implementer: `phone-ux-fix-impl`. The first-message decision is committed (`8fd7ec4`).

- **Probe, end of options:** through `herdr-app do tab.new` in a scratch folder.
  - `claude`: `["claude", "--"]` with a task started Claude Code with the task as its first prompt. With the task `--version`, the prompt was `--version`, and Claude answered it as a message. Passed.
  - `codex`: `["codex", "--no-daemon", "--"]` with a task stopped first at Codex's folder-trust dialog for the scratch folder, then took the task as its first prompt. With `--version`, the prompt was `--version`. Passed.
  - So both fixed argv lists get `--` before a task (rule 2), and rule 1 applies too.
- **Step 7, done (`da35f16`):** the turn-2 code, plus rule 1 (400 `leading_dash` after `cleanMessage` and a trim) and rule 2 (`--` before a task, none without one). The tests cover a leading dash, blank then a dash, and the runner JSON with and without a task. ADR 0031, SR-2, FR-17, ADR 0003 and 0016 amendments, and `api.md`, `architecture.md` and `operations.md` are updated. The turn-2 Mac check (Claude Code and Codex from the daemon's runner, both reporting, first message arrived) and this probe cover the Mac check.
- **Install:** `scripts/install.sh` ran after `da35f16` from a tree with no uncommitted daemon code. The LaunchAgent runs (`state = running`). So steps 4b, 5 and 7 are live on the Mac.
- **Step 8, done (`5897b43`):** `LaunchSheet` in `ui/ListScreens.kt` ("+ New space" on the spaces screen, "+ New tab" on a space), `HerdrApi.recent`, `newTab`, `newSpace`, `RecentFolder` and `LaunchRequest`. The texts are "started", `leading_dash` and `not_launchable`. `SpaceScreen` loads its space again when the agent set changes or a tab starts. This also closes the ADR 0016 known issue. The sheet from step 6 is now `PaneSheet`.
- **Step 9: not run.** `adb devices` listed no phone, also over mDNS. So these did not run: the phone checks of steps 1, 2, 3, 6 and 8, and criteria 1 and 3 to 9 on the device. The app is built, not installed.

Assumptions:

- The daemon trims the first message at both ends before the dash check. So any leading Unicode space counts as blank, which is stricter than "spaces, tabs, newlines".
- A tab's space id `closed` or `other` is a group, not a Herdr space, so the space screen shows no "+ New tab" for it.
- The daemon does not name the new tab. Herdr names it by its number.

Left:

- Step 9 and the earlier phone checks, with the phone on `adb`: install `android/app/build/outputs/apk/debug/app-debug.apk`, then check criteria 1 and 3 to 9.

## Review (2026-12-16)

The council review is `.agents/tasks/phone-ux-fixes/review.md`. Seven findings were fixed (`fb9d466` to `f2098e4`, then `8ccf9d1` and `d971ffe`). The plan now says:

- **Text answer, single choice:** the marker is `enter to submit` in the key hint line, and a label that is exactly a known placeholder ("Type something else", "Type something", "Type something."), with a parsed option list. Option keys drop when `enter to submit` appears anywhere after the last option.
- **Text answer, multi-select:** the "Type something" option is a box that the parser read as ticked, and the cursor is on another numbered option. The premise "Enter moves the cursor to Submit, nothing is submitted" holds only then.
- **Check boxes:** only the glyphs `[ ]` and `[✔]`, and only when every option has one (the old layout's "Chat about this" excepted).
- **Answers:** every approve, deny, answer and text call carries the turn and hash of the prompt the user saw.
- **Launch sheet:** no dismissal while busy; it closes on success; Start stays off after an unknown outcome; an unreachable Mac (nothing sent) keeps Start on.

Known issues, accepted (likelihood × severity):

- A cancelled reload flashes an error note (5 × 2).
- The old app shows Approve and Deny on a text-field screen; the daemon refuses them (3 × 2).
- Every `herdr-app` error is `outcome_unknown` (3 × 2).
- A rotation during a launch loses its result (1 × 5).
- The old 2.1.295 text-field screen was never recorded (1 × 3).
- The reload times drift by the fetch time (1 × 2).
- The phone counts 4000 UTF-16 units, the daemon 4000 code points (1 × 2).

Closing check at `d971ffe`: criteria 2, 3, 4, 5, 10 and 11 are delivered with tests. Step 9 ran on 2026-12-16 on the phone (SM-S942B): all 14 device checks passed, covering criteria 1 and 3 to 9 and a phone approval on the Claude Code 2.1.346 screens (`implement4/phone-check.md`). Seen on the phone and not fixed: the check boxes have no checked state for TalkBack, the new-space sheet marks every recent entry with the chosen folder, and the sender label is cut short.
