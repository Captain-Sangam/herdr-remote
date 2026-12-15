# Brief: phone-ux-fixes

## Name

`phone-ux-fixes`

## Task

Five changes to the Android app and the daemon, from the user's use of the phone. Done means each one works on the phone:

1. **Final reply.** The transcript shows the agent's last reply when the turn ends. Today it shows only after the next send. The live view is correct.
2. **New tabs and spaces.** The phone can make a new tab in a space, and a new space. Today it cannot.
3. **Usage.** The usage panel looks like the Claude Code `/usage` screen, and shows the time left to each reset ("resets in 2 h 14 min"), not the clock time.
4. **Native question input.** The phone answers a multi-select question and a "Type something" text answer by itself, with no trip to the Mac. A question that needs more room opens in a pop-up (a sheet or dialog).
5. **Clean user text.** What the user types shows in the transcript with no wrapper text around it, as it does in the live view.

## Repos

- `herdr-remote`, `/Users/zeus/code/herdr-remote`, branch `main`, HEAD `d27db05`, primary and only repo.
  - **Transcript reload.** `AgentViewModel` reloads the last page when the hc turn changes (`android/app/src/main/java/dev/herdrremote/ui/AgentViewModel.kt:140-151`). `Transcript` reloads each 1 s only while the state is `working` (`ui/AgentScreen.kt:385-393`). The turn goes up when the status leaves `working` (`docs/interfaces.md:77`). So the last reload is at the moment the turn ends. Nothing reloads after it until the next turn. The daemon drops a partial last line (`daemon/transcript.go:236-239`).
  - **Spaces.** `/v1/spaces` runs `herdr-app ls` (`daemon/state.go:382`, ADR 0016). The daemon never changes the layout. `herdr-app do tab.new {name, space, folder, argv, task, focus}` and `herdr-app do space.new {name, folder, tab, argv, task, machine, focus}` exist (`herdr-app commands`). `herdr-app ls` also returns `recent` (`docs/interfaces.md:88`).
  - **Usage.** `daemon/usage.go` returns windows `{name: "5h" | "7d" | …, used_percent, resets_at}`. `UsageMeter` shows the name ("5 h"), "N% used", a bar and "Resets Today 14:30" (`ui/UsagePanel.kt:323-375`, `resetTime` at `:396`). Mockup: `design/usage.html`.
  - **Questions.** `parseQuestion` gives a key per numbered option, adds `tab` (Next) after a multi-select, and leaves out "Type something" (`daemon/actions.go:244-290`). Each key is one guarded `POST /decision` (ADR 0021). `Approval` shows a `KeyButton` per option inside the transcript screen, under a third-of-screen cap for the text (`ui/AgentScreen.kt:209-325`). A multi-select toggles on the Mac one key at a time.
  - **User text.** `claudeItems` and `claudeWrapper` remove Claude Code command wrappers from whole-message user records (`daemon/transcript.go:349-500`, ADR 0028). Two wrappers are left as they are, by an explicit exclusion in the command-tags plan (`.agents/tasks/command-tags/plan.md`, section 4):
    - `<pasted_content id="…">…</pasted_content id="…">` around pasted text, sometimes with typed text before or after it. 442 user records in the newest 400 transcripts on this Mac.
    - `<hc from="tNNN">…</hc>`, a message from another agent. 468 records, most inside a paste wrapper.
  - **iOS** (`ios/`) reads the same daemon items. It is paused at step 6 of its own plan.

## Binding rules

- `AGENTS.md`: a new design decision gets a new ADR, and the docs that describe the code change in the same commit. Run the daemon tests, the app tests and build, and the format check before each commit. Do not nitpick in reviews.
- `docs/product.md:161` SR-2: the phone can use only FR-5 to FR-13, and "cannot run commands, read or write files, or start programs on the Mac". Item 2 changes this rule. Item 4 (text answers) changes FR-12 and ADR 0021's "Let the phone type free text" rejection.
- `docs/adr/0003-allowed-hc-use.md`: a fixed list of allowed hc calls in `allowedMethods` (`daemon/hc.go`). A new call needs a new ADR. Keyboard input stays out.
- ADR 0010 and ADR 0021: every answer runs the full approval guard. The prompt hash ties the keys that the user saw to the screen. The guard fails closed.
- ADR 0028: remove a wrapper only when the whole message matches. A miss shows raw text, never loses words.

## Criteria

The user gave none. I will optimise for, in order: safety (the guard and fail-closed rules hold, the new powers are as narrow as the feature needs), the smallest change that fixes each item at its root, and the fewest new API shapes.

## Non-goals

- iOS app changes. Daemon fixes reach iOS for free.
- Codex questions and Codex transcripts.
- Closing, renaming or moving tabs and spaces from the phone. Remote machines.
- New usage sources or provider network calls.

## Known facts

- The command-tags fix (ADR 0028) is merged and handles commands, shell mode and task notices. Do not reopen it.
- A `terminal.send` from the daemon has no `caller`, so it arrives without an `<hc from>` tag (`docs/interfaces.md:38`). Claude Code adds the paste wrapper itself.
- "Type something" opens a text field on the Mac. "Chat about this" declines the question so that the user can send a message (`docs/interfaces.md:120-145`).
- Screenshots of the app work over `adb` (ADR 0024). Do not lock, turn off or reboot the phone in a test.

## Questions

- **For the agents:** prove the cause of item 1. Is it the race between the turn event and the last JSONL write, or something else (merge, fold, partial line)? Choose the fix: a trailing reload after `working` ends, a reload while the screen shows, or a daemon change signal.
- **For the agents:** which records hold the paste wrapper. Does every phone message get it, or only long or multi-line ones? What shows for a message with typed text around a paste?
- **For the agents:** how to put text into the "Type something" field safely. `terminal.send` with `force: false` refuses a blocked program, and keyboard input is out of ADR 0003.
- **For the user:** item 2. What may a new tab start? My default: Claude Code or Codex only, with the user's own config and no extra flags, and an optional first message. A new tab uses the space's folder. A new space takes a folder from Herdr's `recent` list only, never a typed path. No plain shell.
- **For the user:** item 3. "Like the UI here" means the Claude Code `/usage` screen: "Current session" and "Current week" names, the bar, "N% used" and the reset line. Confirm.
- **For the user:** item 5. Should a message from another agent (`<hc from="t1zq">`) show with its sender, for example "t1zq ›", and not as "you ›"? My default: yes.
