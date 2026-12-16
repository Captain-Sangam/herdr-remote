# Plan: build the 19 Ink design in the Android app

## 1. Outcome

The Android app gets the 19 Ink design from `design/ink.html` ([ADR 0032](../../../docs/adr/0032-ink-phone-preview.md)). Ink replaces the Pane look:

- grouped rows with rounded corners and folder icons;
- a black, white and blue palette that follows the system light or dark mode;
- the system sans font for text, and JetBrains Mono for code.

The navigation changes to a bottom bar (Home, Spaces, Agents, Settings) and a drawer, with full screens for Usage and Create. The agent screen gets a third view, Summary, made from data that the app already loads.

Only the Android app changes. The daemon, the API, the mod and the iOS app stay as they are. Every behaviour of the app stays: approve, deny, questions, messages, skills, launch, usage, alerts, the lock screen and pairing. The prototype's Terminal option and shell screen are not built, because the phone can start only Claude Code and Codex ([ADR 0031](../../../docs/adr/0031-tabs-and-spaces-from-the-phone.md)).

## 2. Current behaviour

Revision inspected: `herdr-remote` at `750ce5f` on branch `design/19-ink`. Kotlin paths are under `android/app/src/main/java/dev/herdrremote/`.

- **Theme.** `ui/theme/PaneTheme.kt` holds:
  - the colour tokens: `PaneLight` (`:64`) and `PaneDark` (`:83`);
  - the type scale: `mono()` (`:128`) and `PaneTypeScale` (`:137`);
  - spacing (`:149`) and shapes (`:163`);
  - the `Pane` object (`:175`) and `PaneTheme()` (`:253`), which follows `isSystemInDarkTheme()`.

  Every screen reads `Pane.colors`, `Pane.type` and `Pane.space`. The state colours also serve other roles: `PaneNote` uses `error` for a warning and `blocked` for an error (`ui/theme/PaneComponents.kt:596-597`), the Stop key uses `blocked` (`:463`), `PaneBanner` uses `error` (`:630`), the connect log uses `blocked` (`ui/ListScreens.kt:116`), and the usage signal uses them too (`ui/UsagePanel.kt:155-160`).
- **Components.** `ui/theme/PaneComponents.kt` holds `StatusTag` (`:97`), `StatusGlyph` (`:112`), `StatusMeter` (`:170`), `PaneBox` (`:190`), `StatusRow` (`:226`), `PaneHeader` (`:275`), `PaneSubline` (`:326`), `PaneTabs` (`:343`), `TmuxBar` (`:379`), `KeyButton` (`:448`), `PromptField` (`:511`), `PaneNote` (`:591`), `PaneBanner` (`:625`), `PaneSwitch` (`:639`), `PaneField` (`:660`) and `CodeBlock` (`:694`). `animationsOff()` (`:145`) honours reduced motion. The app has no icon library (`android/app/build.gradle.kts:44-50`).
- **Navigation.** In `ui/App.kt`:
  - `Screen` (`:43`) has Home, SpaceDetail, AllAgents, AgentDetail and Settings.
  - `TmuxBar` (`:167`) switches between spaces, agents and settings, and shows the blocked count on agents (`:171`).
  - Back always goes to Home (`:130`). The screen resets to Home after pairing (`:125`) and after Forget (`:159`).
  - Usage is an overlay (`UsageOverlay`, `:175`). Its state comes from `rememberSpacesUsage`, which runs only while Home shows (`:132`). While the overlay is open, the semantics of the screen under it are cleared (`:133-137`).
- **Lists.** In `ui/ListScreens.kt`:
  - Shared helpers: `urgency` and `rank` (`:62-65`), `counts` (`:70`), `stale` (`:79`, dims only, rows stay clickable), `StaleBanner` (`:86`), `ConnectLog` (`:104`). `AgentRow` (`:131`) takes its title from `label`, and its detail from `msg` when blocked, else from `title`.
  - `SpacesScreen` (`:146`) is Home. It loads `/v1/spaces` on each change of the agent set and after a launch (`:158`). It shows "needs you" and the spaces, with the usage key (`:173`) and "+ New space" (`:225`).
  - `SpaceScreen` (`:240`) reloads its space and hides New tab for the `closed` and `other` groups (`:270`).
  - `LaunchSheet` (`:289-406`) handles both new tabs and new spaces. It loads the recent folders, offers Claude Code or Codex, and takes an optional first message of up to 4000 characters. Its guards:
    - it checks `Gate.locked`;
    - it sends a UUID request id and never retries;
    - Start stays off after an unknown outcome;
    - the sheet is locked while busy;
    - the request runs in `rememberCoroutineScope` (`:299`);
    - on success it calls `onStarted`, which reloads the list (`:170`, `:258`).
  - `AllAgentsScreen` (`:414`) shows blocked agents first, then the rest by urgency.
- **Agent screen.** In `ui/AgentScreen.kt`, `AgentScreen` (`:109`):
  - shows the header, with the app, model, space and kind in the subline (`:130-139`);
  - returns early with "This agent is gone." (`:141-150`);
  - places the approval pane or the question sheet above the tabs, so they show under both tabs (`:154-190`). A dismissed question leaves a bar that opens it again (`:157`, `:179-186`). Notes show under the approval (`:189-190`);
  - has the tabs transcript and live (`:192`), the skill list for a "/" draft (`:217-221`), and `PromptField` below both tabs, which is off while the agent is blocked (`:223-233`).

  `Approval` (`:270`) draws the prompt with its keys, check boxes and text field. `Transcript` (`:486`) runs the reload loop (`:496-509`), follow, the message fling (`:629`) and the scroll bar. `fold()` (`:444`) puts the tool steps of a turn in one row. `markdown()` (`:464`) is light markdown without tables. `TranscriptRow` (`:743`) draws one `Text` and labels agent messages by `from` (`:748`).
- **Agent view model.** `ui/AgentViewModel.kt` holds the transcript (`TranscriptState`, `:29-37`). The newest page comes first, and earlier pages load on demand through `nextCursor` (`:104`). It also holds the prompt, the turn and hash of a decision (`:146`), and `send()` (`:343-360`), which calls `onSent()` for every returned result, also an unknown outcome.
- **Live view.** `ui/LiveView.kt` shows xterm in a WebView, read only. `assets/xterm/live.html:41-47` sets the palette, with background `#14161e`. It sets no font, so xterm uses its default monospace font.
- **Usage.** `ui/UsagePanel.kt` has `SpacesUsage` (`:72`; `show()` refreshes), `rememberSpacesUsage` (`:119`, which fetches when composed and ticks each minute while `open`, `:134-145`) and the meters. `ui/UsageState.kt` has the labels and the countdowns.
- **Other screens.** `ui/SettingsScreen.kt` shows the endpoints, the device id, the watch settings (`:129-188`) and Forget this Mac, and uses `ListPane` (`:66`). `ui/PairScreen.kt` is the pairing flow. `LockedScreen` (`ui/App.kt:63-106`) shows only the name and Unlock (SR-11). `MainActivity.kt` keeps the recents card blank.
- **Connection.** `watch/AgentsRepository.kt` reconnects the event stream with a back-off from 1 s to 30 s, through a plain `delay(backoff)` (`:62-88`). `stop()` clears the state (`:48-52`). It has no way to retry at once.
- **Store.** `net/Store.kt` keeps its values in `SharedPreferences`. `forget()` (`:49`) clears them.
- **Ink reference.** In `design/ink.html`:
  - tokens: light at `:115-129`, dark at `:149-159`;
  - state rules: `:367-386`; state names: `:2169`; group names: `:2176`;
  - icons as SVG paths: `:2101-2157`;
  - usage bar: the high mark is blue (`:1016`);
  - terminal colours: `:834-842`.

## 3. Decisions

| # | Decision | Why | Strongest rejected alternative |
| --- | --- | --- | --- |
| 1 | Change the Pane tokens in place first, so that every screen takes the Ink colours, type and shapes in one step. Give the colours roles: the state colours follow decision 4. Error notes, the Stop key and the stale banner use the text colour, in bold, with the error icon. Warnings and high usage use blue. | Every screen reads `Pane.colors`, so one file re-skins the app, and the build stays green. Ink has no red; it marks a state with weight and an icon. | A second theme beside Pane: two sets of tokens to keep in step until the end. |
| 2 | Put the Ink components in a new file, `ui/theme/InkComponents.kt`. Delete each Pane component when its last caller is gone. Rename `Pane` to `Ink` in one mechanical commit at the end. | The Ink components have a different structure: a row has free leading and trailing slots (`design/ink.html:2407-2415`), but `StatusRow` needs a state (`PaneComponents.kt:226-234`). Wrappers would hide that, and would have to be removed later. | Change the Pane components in place behind wrappers. |
| 3 | Make the icons as vector drawables from the Ink paths (`design/ink.html:2101-2157`). Add no icon library. | The app has no icon dependency, and the Ink set is small. | Material icons: a new dependency and a different look. |
| 4 | Status follows the Ink rules (`design/ink.html:367-386`). Each state has its own icon and label (Waiting, Error, Working, Done, Idle; `:2169`). | The design marks a state with an icon and weight, not with red or amber. | Keep Pane's status colours: that is not the chosen design. |

The decision 4 rules for each state:

| State | Colour and weight |
| --- | --- |
| Waiting (blocked) | Blue and bold. |
| Error | The text colour, bold. |
| Working | The text colour, with a blue icon. |
| Done | Muted, with a blue icon. |
| Idle | Muted. |

| # | Decision | Why | Strongest rejected alternative |
| --- | --- | --- | --- |
| 5 | Navigation has two surfaces. The bottom bar holds the four roots (Home, Spaces, Agents, Settings). The drawer opens from the menu key on Home and holds the roots, Usage limits, New tab and New space. Back pops a stack: it returns to the screen that the user came from, and to Home from a root. The stack resets where the screen resets today, after pairing and after Forget. | The user chose both surfaces. Space detail now sits between a list and an agent, so "back to Home" would lose the user's place. | Back always to Home, as today. |
| 6 | Usage becomes a full screen. Its state moves up into the paired branch of `HerdrRemoteUi`. Opening the Usage screen calls `show()`, which refreshes the reading. Leaving it calls `dismiss()`, so the minute ticks run only while it shows. | This keeps the last reading while a new one loads. Forget drops the reading together with the pairing. | State inside the Usage screen: each visit starts empty. |
| 7 | Create is a full screen with the segments New tab and New space. New tab has a space picker (all spaces except `closed` and `other`). New space has a recent-folder picker. Open with: Claude Code or Codex. Every `LaunchSheet` guard stays. While a request runs, the back key and the system Back are off. On success, Create reloads the spaces and goes back. | ADR 0031 allows only these two programs. The request runs in the screen's scope, so leaving the screen would cancel it and hide its outcome. | The Terminal option: outside ADR 0031 and SR-2. |
| 8 | Favourites are a set of agent addresses in `Store`, cleared by `forget()`. They sort first inside their status group. | The user chose favourites on the phone only. The API gives the address as the key. | A daemon field: outside the scope. |
| 9 | The offline banner has a Retry button. It wakes the existing reconnect loop at once and resets the back-off. It starts no new loop and does not clear the state. The connecting state shows the endpoint log and has no Cancel button. | The repository reconnects by itself, so Retry only cuts the wait. Cancel has nothing to stop, and `stop()` would clear the cached data. | Cancel that ends an attempt. |
| 10 | Summary is a pure function of the agent, the prompt and the loaded transcript, in a proposed `ui/Summary.kt`. It leaves out a part that has no data. "Original request" is the first user item with an empty `from`, and it shows only when all pages are loaded (`nextCursor` empty). The pending button only switches to Transcript, or opens the question sheet again. It never sends a decision. | This needs no new data. A decision must come from the card that shows the turn and hash. | Load all older pages for Summary: an unbounded number of requests. |
| 11 | The transcript reload loop moves up from `Transcript` to `AgentScreen`, after the "agent is gone" return. It runs while Transcript or Summary shows, keyed by the address, the working state and the segment. | Summary must stay current. Today the loop stops when `Transcript` leaves the screen. | A second loop for Summary: two loops on one model. |
| 12 | Placement while the agent is blocked: the decision card takes the composer's place at the bottom of the screen, under Transcript and under Live. A dismissed question shows its "question waiting" bar in the same place, and an open question shows the sheet over any segment. Summary shows its pending block. When the agent is not blocked, the composer shows under Transcript and Live, also for an agent in error, as today. | The card stays in view and reachable from Live, as today. In Ink, the card ends the log, where the composer would be. Sending to an agent in error and from Live works today. | The card at the end of the transcript list: out of view after a scroll up, and missing under Live. |
| 13 | Markdown tables in agent replies show as a table that scrolls sideways (`design/ink.html:2738-2837`). A table needs a delimiter row. A pipe in inline code or in an indented line does not split a cell. | The design shows tables, and agent replies contain them. The parser is pure and has tests. A message becomes several blocks, which is a small change to `TranscriptRow`. | Leave tables as plain text. |
| 14 | The live view and the terminal tokens take Ink's terminal colours: background `#080e18`, text and cursor `#e0e6ed` (`design/ink.html:834-842`). The ANSI colours stay. | Two values change. The rest of the palette works on both backgrounds. | Keep `#14161e`. |
| 15 | JetBrains Mono stays for code blocks, tool steps, the connect log and other code text in Compose. The system sans is for all other text. The xterm live view keeps its current font. | The user chose to keep JetBrains Mono for code. The live view does not use it today. Loading a font into the WebView before xterm measures its cells is new risk for no gain in the design. | Load JetBrains Mono into xterm. |

## 4. Scope and acceptance criteria

Delivered:

- the Ink look and navigation;
- these screens, backed by real data: home, spaces, space, agents, usage, settings, offline, connecting, transcript, live, summary, message, skills, skillDraft, approval, editApproval, single, question, textAnswer, multiStep, review, create and newSpace;
- the pair and lock screens with the Ink tokens;
- the docs.

Not delivered:

- the Terminal option and the shell screen;
- plain shell rows in the tree;
- daemon, API, mod or iOS changes;
- a new app icon or notification design.

Acceptance criteria:

1. **Look.** The app uses the Ink tokens in light and dark mode, the system sans for text and JetBrains Mono for code. No red or amber is left. Errors show in bold with the error icon.
2. **Navigation.** The bottom bar has Home, Spaces, Agents and Settings, with the blocked count on Agents. The drawer opens from Home and reaches the four roots, Usage limits, New tab and New space. Back returns to the previous screen, and to Home from a root. A notification opens the agent with Home under it.
3. **Home.** Home shows "Needs approval" with the blocked agents, and "All spaces" with each space, its agent count and its most urgent state.
4. **Spaces.** Spaces has a search box and a tree: each space opens to its agents and their states. Space detail lists its agents by urgency and has New tab, except for `closed` and `other`.
5. **Agents.** Agents groups the agents by status (Needs approval, Errors, Working, Done, Idle), with folds. Done and Idle start closed. It has a search box and a favourite star. Starred agents sort first, and the stars survive an app restart.
6. **Offline.** While the stream is down:
   - before the first data, a connecting state shows the endpoint log;
   - later, a "Hub not connected" banner shows the age of the data and Retry;
   - the old data stays visible and dimmed, and stays clickable, as today.
7. **Agent screen.** The header shows the state pill, and the app, model, space and kind. The segments are Transcript, Live and Summary. The transcript keeps the folds, sender names, the working row, follow, the fling, the scroll bar, sensitive copy and older pages, and it shows tables.
8. **Decisions.** A permission prompt shows as a decision card at the bottom, under Transcript and Live. The card has the kind, turn, text, code, Deny, Approve and Reload. A refusal shows in the card. A question opens the sheet with the real options, check boxes and text field. A decision sends the turn and hash of the prompt shown.
9. **Composer.** The composer has the "/" key and the skill panel for Claude Code. It hides while the agent is blocked. It clears after a send returns a result, as today.
10. **Summary.** Summary shows the outcome, a pending request with a button that opens it, the latest exchange, the activity and the original request. Each part shows only when its data exists. Summary stays current while it shows.
11. **Usage.** Usage is a full screen with a fold for each provider, the meters, the countdowns and Refresh. It refreshes on each visit.
12. **Create.** Create starts Claude Code or Codex in a space or a recent folder, with an optional first message, and keeps every guard of `LaunchSheet`. Back is off while a request runs.
13. **Settings.** Settings shows the pairing data, the alerts switch with its permission flow, Usage limits and Forget this Mac.
14. **Lock.** The lock screen shows no agent data, and the recents card stays blank.
15. **Checks.** The three checks pass, and the new pure logic has unit tests.
16. **Docs.** `docs/design.md` describes Ink. ADR 0032 says that the app uses Ink. `docs/testing.md` lists the phone checks.
17. **Phone.** If the phone is attached, the screens are checked on it in light and dark mode, at font scale 0.9 and 1.3.

Failure cases to handle, as today:

- an agent that goes away while open ("This agent is gone");
- an empty agent list;
- no recent folders;
- a failed spaces load;
- a stale prompt;
- an unknown launch outcome;
- a locked gate;
- a transcript with only terminal text.

## 5. Implementation plan

Before each commit, run the three checks from `AGENTS.md`:

- `cd daemon && go test ./...`
- `cd android && JAVA_HOME=/opt/homebrew/opt/openjdk@17 ANDROID_HOME=/opt/homebrew/share/android-commandlinetools ./gradlew testDebugUnitTest assembleDebug`
- `scripts/format.sh --check`

### Step 1: Ink tokens

- **Change.** In `PaneTheme.kt`:
  - Set `PaneLight` and `PaneDark` to the Ink values, and add the fields that Ink needs: well, tint, blue and pale.
  - Add role tokens for an error, a warning and the stale banner, and point the role uses in section 2 at them, per decision 1.
  - Add a system-sans type scale for text. Keep `mono()` for code.
  - Set the shapes to Ink's 15 dp radius.
  - Map the state colours to decision 4.

  Set `terminalBg` and `terminalFg`, and the background, foreground and cursor in `live.html`, per decision 14.
- **Implements.** Decisions 1, 4, 14 and 15.
- **Invariant.** Every screen still builds and runs; only the look changes. If something goes wrong, a screen looks odd but still works.
- **Verified today.** The tokens at `PaneTheme.kt:64-99`, `:128-146` and `:163-170`. The role uses at `PaneComponents.kt:463`, `:596-597` and `:630`, `ListScreens.kt:116` and `UsagePanel.kt:155-160`. The palette at `live.html:41-47`.
- **Depends on.** Nothing.
- **Check.** The three checks. `grep` shows no red or amber hex values left in `PaneTheme.kt`, apart from the ANSI palette.

### Step 2: Ink components and icons

- **Change.** Add the proposed file `ui/theme/InkComponents.kt` with these components:
  - header: back or menu key, title, subtitle or "Hub connected", trailing keys;
  - section heading with a count, and group;
  - row with a leading slot, name, meta, and a trailing chevron or state;
  - state pill and segmented control;
  - bottom bar and drawer;
  - primary and secondary buttons;
  - search field and fold heading;
  - sheet with rounded top corners;
  - composer with the "/" key and the send key;
  - connection banner.

  Add the proposed vector drawables `res/drawable/ic_ink_*.xml`, made from `design/ink.html:2101-2157`. Keys and rows are at least 48 dp high. Reduced motion stays honoured (`PaneComponents.kt:145`). `KeyButton`, `PaneNote`, `PaneField`, `PaneSwitch`, `CodeBlock` and `PaneSheet` stay. They take the Ink look through the tokens until a later step replaces them.
- **Implements.** Decisions 2 and 3.
- **Invariant.** No screen uses the new components yet, so nothing changes on the screen.
- **Verified today.** There is no icon library. The drawables in `res/drawable/` are specific to the app.
- **Depends on.** Step 1.
- **Check.** The three checks.

### Step 3: Home, Spaces, Space detail and Agents

- **Change.**
  - Add one shared spaces loader, the proposed `rememberSpaces(app, reload)` in `ListScreens.kt`, with today's reload rule.
  - Home: "Needs approval" and "All spaces" (`design/ink.html:2480-2523`). Until step 4, Home keeps the usage key and "New space" (`ListScreens.kt:173`, `:225`), so that usage and launch stay reachable.
  - Spaces: the search box and the tree that opens (`:2530-2559`).
  - Space detail (`:2612-2645`): keeps the guard for `closed` and `other`.
  - Agents: the status groups with folds and stars (`:2561-2591`). Favourites live in `Store`, per decision 8.
  - Offline and connecting, per decision 9: add `retry()` to `AgentsRepository`. It only signals the loop, which replaces its `delay(backoff)` with a wait that ends early on that signal.
  - Keep the pure helpers (grouping, search, favourite order) as top-level functions.
  - Do not delete `ListPane`: Settings uses it until step 9.
- **Implements.** Decisions 4, 8 and 9.
- **Invariant.** These stay true:
  - blocked agents come first, and unknown states come last;
  - the row text rule of `AgentRow` stays;
  - old data stays dimmed and clickable while offline;
  - Retry starts no second stream and clears nothing.

  If something goes wrong, the screen shows old data. It never hides an agent.
- **Verified today.** `ListScreens.kt:62-79`, `:131-141`, `:146-225`, `:240-277` and `:414-455`. `AgentsRepository.kt:48-52` and `:62-88`. `Store.kt:49`.
- **Depends on.** Step 2.
- **Check.** The three checks. Add the proposed `ListsTest.kt` for grouping, search and favourite order. In the diff, `retry()` only signals the existing loop: it calls no `start()` and no `launch`.

### Step 4: Navigation, Usage and Create

- **Change.** In `App.kt`:
  - `Screen` gains Spaces, Usage and Create (a space, or a new space).
  - Add a back stack per decision 5. It resets at `App.kt:125` and `:159`.
  - The bottom bar and the drawer replace `TmuxBar`.
  - `SpacesUsage` moves up per decision 6.
  - The Usage screen (`design/ink.html:2667-2714`) reuses the meters and `UsageState.kt`.
  - The Create screen (`:3196-3232`, without Terminal) takes the body of `LaunchSheet` and its guards, per decision 7.
  - Replace both callers of `LaunchSheet` (`ListScreens.kt:170`, `:258`), and keep the reload after a success. Then delete `TmuxBar`, `UsageOverlay`, the cleared semantics at `App.kt:133-137` and `LaunchSheet`.
  - Keep `PaneSheet`: questions still use it.
  - A notification opens the agent with Home under it.
- **Implements.** Decisions 5, 6 and 7.
- **Invariant.** These stay true:
  - one start per tap, never retried;
  - Start stays off after an unknown outcome;
  - the back key and the system Back are off while busy;
  - `Gate.locked` refuses.

  If something goes wrong, nothing starts.
- **Verified today.** `App.kt:43-59` and `:110-178`. `ListScreens.kt:289-406`. `UsagePanel.kt:72-151`.
- **Depends on.** Step 3.
- **Check.** The three checks. If the back stack is a pure function, add a unit test for push, pop, root and reset.

### Step 5: The agent screen

- **Change.**
  - The header has the state pill. Its subtitle keeps the app, model, space and kind.
  - Segments: Transcript and Live. Summary comes in step 8.
  - Move the reload loop up per decision 11.
  - Draw the transcript in the Ink style (`design/ink.html:2839-2847`, `:2924-3016`).
  - The composer has the "/" key and the skill panel (`:3041-3047`). Place it per decision 12.
  - Live goes in the Ink frame, with today's footer data: size and "pinch to zoom".
  - Notes stay where they show today (`AgentScreen.kt:189-190`).
- **Implements.** Decisions 11 and 12.
- **Invariant.** These stay: follow, the fling, the scroll bar, haptics, `SensitiveClipboard`, older pages and the working row. The loop does not run under Live. The composer clears as today (`AgentViewModel.kt:353-355`). If something goes wrong, the draft stays.
- **Verified today.** `AgentScreen.kt:109-233`, `:486-652` and `:681-820`. `LiveView.kt`.
- **Depends on.** Step 4.
- **Check.** The three checks. `TranscriptLoaderTest` and `SentMarkTest` pass. Read the diff: the loop's key includes the segment, and the loop runs after the "agent is gone" return.

### Step 6: Decision card and question sheet

- **Change.**
  - Draw `Approval` (`AgentScreen.kt:270`) as the Ink decision card (`design/ink.html:2732-2736`), with the code in a block of limited height that scrolls. Place it per decision 12.
  - Draw the question sheet (`:3135-3194`) with the real options, check boxes and text field from `PromptView`.
  - Do not change the logic at `AgentScreen.kt:154-190`, `AgentViewModel.kt:142-152` or `:312-340`.
- **Implements.** Decision 12, and the rule of decision 10 that decisions come only from the card.
- **Invariant.** A decision carries the turn and hash of the prompt drawn. One tap gives one action. A prompt that only the Mac can answer shows no keys. If something goes wrong, the daemon refuses the decision.
- **Verified today.** `Models.kt:84-104`. `AgentScreen.kt:154-190` and `:270-435`.
- **Depends on.** Step 5.
- **Check.** The three checks. Read the diff: no change to the decision and answer calls.

### Step 7: Markdown tables

- **Change.** Add a pure table parser beside `markdown()`, and a table view that scrolls sideways, per decision 13. `TranscriptRow` (`AgentScreen.kt:743`) draws a message as text and table blocks, and keeps sensitive copy.
- **Implements.** Decision 13.
- **Invariant.** Text that is not a table shows as before. If something goes wrong, the text shows as plain text.
- **Verified today.** `markdown()` at `AgentScreen.kt:464` has no tables.
- **Depends on.** Step 5.
- **Check.** The three checks. Add the proposed `TableTest.kt` with these cases: a table; no delimiter row; a pipe in inline code; an indented line; a shell pipeline.

### Step 8: Summary

- **Change.** Add the proposed `ui/Summary.kt`, with `summarize(agent, prompt, items, complete)` and its view (`design/ink.html:2869-2922`), as the third segment. For a question, the pending button sets the question back to open (`AgentScreen.kt:157`).
- **Implements.** Decisions 10 and 11.
- **Invariant.** Summary sends no decision, and shows no part that has no data. If something goes wrong, a part is left out.
- **Verified today.** `TranscriptState` (`AgentViewModel.kt:29-37`), `fold()` (`AgentScreen.kt:444`), and `from` (`Models.kt:55`).
- **Depends on.** Steps 5 and 6.
- **Check.** The three checks. Add the proposed `SummaryTest.kt` with these cases: no tool steps; no user item; pages left; an agent message from another sender; a blocked question; a permission prompt; a transcript with only terminal text.

### Step 9: Settings, Pair and Lock

- **Change.**
  - Draw Settings as in `design/ink.html:2716-2730`, and keep Forget this Mac and the watch permission flow.
  - Draw Pair and Lock with the Ink tokens and components.
- **Implements.** The scope.
- **Invariant.** The lock screen shows only the name and Unlock. The recents handling in `MainActivity.kt` does not change. If something goes wrong, the screen shows less.
- **Verified today.** `SettingsScreen.kt:57-188`, `PairScreen.kt` and `App.kt:63-106`.
- **Depends on.** Steps 2 and 4 (Settings links to Usage).
- **Check.** The three checks. `PairingTest` passes.

### Step 10: Clean up and docs

- **Change.**
  - Delete the Pane components that have no callers.
  - Rename `Pane` to `Ink`: the object, the theme function and the files.
  - Rewrite `docs/design.md` for Ink: tokens, roles, components, screens, and the known differences from the prototype. The differences: no Terminal or shell, no Cancel, a different composer placement while blocked, and the live view font.
  - Update the Consequences of ADR 0032, `docs/testing.md`, and the doc table in `AGENTS.md`.
- **Implements.** Decision 2, and the doc rule in `AGENTS.md`.
- **Invariant.** The behaviour does not change.
- **Depends on.** Steps 1 to 9.
- **Check.** The three checks. `grep -rn "Pane" android/app/src/main` shows no theme names left.

### Step 11: The phone check

- **Change.** No code. If `adb devices` lists the phone:
  1. Address it by its serial with `adb -s`.
  2. Install the APK.
  3. Save the night mode and the font scale. Restore them in a cleanup trap.
  4. Take a screenshot of each reachable screen in light and dark mode, at font scale 0.9 and 1.3.
  5. Make the approval, question and working states with probe agents in a scratch folder (`docs/testing.md:128-139`). Remove the probes after use.

  Keep the screenshots in the scratch folder that the prompt names, not in the repository, because they show real transcripts. These actions are not allowed:
  - lock, reboot or power off the phone;
  - stop the daemon;
  - tap Forget;
  - approve real work.

  Record what screenshots cannot show: the fling, follow, alerts, and the offline banner with Retry. If no phone is attached, record that the check did not run.
- **Implements.** Criterion 17.
- **Depends on.** Step 10.
- **Check.** Compare the screenshots with the prototype. Write the findings under As built.

## 6. Testing strategy

| Criteria | Checks |
| --- | --- |
| 1 to 14 | Steps 1 to 9, each with the three checks and the diff reads named in its Check. |
| 5, 10 and 13 (logic) | `ListsTest`, `SummaryTest` and `TableTest`, all proposed. Also a back-stack test, if the stack is pure. |
| 8 and 9 | The existing `SentMarkTest` and `TranscriptLoaderTest` pass, and the decision and answer calls in the diff are unchanged. |
| 15 | The existing JVM tests, plus the new tests. |
| 16 | A read of the docs against the code. |
| 17 | The phone, if attached (step 11). |

These are not checked on the phone, because that needs the user: the offline banner and Retry (the daemon would have to stop), alerts, and the lock after 5 minutes.

## 7. Constraints and open questions

- No blockers. All steps are ready.
- Assumption, non-blocking: an agent address is stable while its terminal lives, so it is a good favourite key. This affects step 3.
- Assumption, non-blocking: the phone may not be attached. Step 11 then records "not run".
- Assumption, non-blocking: the live view keeps its font (decision 15). If the user wants JetBrains Mono in xterm, that is a follow-up.
- Settled constraint: today, the composer clears after an unknown outcome too (`AgentViewModel.kt:353-355`). This plan keeps that. A change is follow-up work.

## 8. For the implementer

- Before you start, check that `750ce5f` still matches the files and lines in section 2.
- Work the steps in order. Each step ends with its Check and a commit.
- Write an "As built" section, with the date, at the end of this file.
- These count as drift, so stop and report:
  - a guard in section 3 or 5 that you cannot keep;
  - a need for a daemon or API change;
  - a check that fails unless a decision changes.
- These are routine, so decide them yourself and record them: Ink spacing values, animation details, the names of the icons and helpers, and how to split a large file.

## 9. Verification status

- Inspected: `herdr-remote` at `750ce5f`. Every file reference in sections 2 and 5 was checked against the code.
- Checked by two agents: the draft of this plan.
- Added after their check, and not checked again by them:
  - the role tokens (decision 1);
  - the card placement (decision 12);
  - clickable stale rows (criterion 6);
  - the usage refresh (decision 6);
  - the launch scope and Back (decision 7);
  - the live view font (decision 15);
  - the step 11 safety rules.

## As built (2026-12-16)

Built on `design/19-ink` from `750ce5f`. Section 2 matched the code before step 1. After each step, the three checks passed.

### Steps

1. Done (`d49d355`): Ink tokens, role tokens, the sans and mono type scale, the 15 dp shapes, and the terminal colours in `InkTheme.kt` (then `PaneTheme.kt`) and `live.html`. The grep found no red or amber.
2. Done (`cfa452c`): `InkComponents.kt` and 31 `ic_ink_*` drawables.
3. Done (`bc0f348`): Home, Spaces, space detail, Agents, favourites in `Store`, Retry in `AgentsRepository`, and `ListsTest`. `retry()` only signals the loop.
4. Done (`aba8441`): the back stack, the bottom bar, the drawer, the Usage screen, the Create screen, and `NavTest`. `TmuxBar`, `UsageOverlay` and `LaunchSheet` are gone.
5. Done (`a848e94`): the agent screen. The reload loop runs after the "gone" return, keyed by the address, the working state and the segment.
6. Done (`44e9627`): the decision card and the question sheet. The decision and answer calls did not change.
7. Done (`d856e8c`): markdown tables and `TableTest`.
8. Done (`33b5704`): `Summary.kt` and `SummaryTest`.
9. Done (`cac2afd`): Settings, Pair and Lock. `PairingTest` passes.
10. Done (`985cd4c`): the rename from Pane to Ink, and the docs. `grep -rn "Pane" android/app/src/main` finds nothing.
11. Not run: `adb devices` listed no device.

### Assumptions

- **Tokens:** `surface2` became `well`. The role tokens are `danger` (the text colour), `warn` (blue) and `banner` (well). The pairing digits moved to `type.digits`, and `type.code` is now the mono code style.
- **Test change:** `TextsTest` now expects inline code spans in JetBrains Mono (decision 15).
- **Icons:** a script in the scratch folder made the drawables from the SVG paths. It is not in the repository. `ic_ink_star_on` and `ic_ink_folder_fill` are filled forms.
- **Drawer:** the Material 3 `ModalNavigationDrawer`, which is already a dependency. It opens only from the menu key.
- **Spaces tree:** the first space starts open. A search shows the matching agents of every space. With no search, a space with no agents still shows.
- **Agents:** an unknown state goes in the Idle group, last, so no agent is hidden.
- **Space words:** the most urgent state uses the app's urgency order (done before working), as `mostUrgent` did.
- **Request icon:** the edit icon for a question or an Edit or Write prompt, else the command icon.
- **Offline:** the full banner shows on Home, Spaces, Agents and space detail. The agent screen shows a one-line banner.
- **Saved state:** a `SaveableStateHolder` keeps the scroll, the search and the folds of each screen on the stack.
- **Reload after a start:** Create goes back, and the screen under it loads `/v1/spaces` again on its return. The reload counter is gone.
- **Header keys:** as in the prototype. Home and Agents have New tab, Spaces has New space, and Settings has the usage key.
- **Create:** from the drawer, New tab starts with no space chosen, and Start stays off until the user picks one. The pickers are rows with a radio mark.
- **Notes:** a result note shows under the segments, above the transcript, also while the agent is blocked.
- **Composer:** the count shows only above 90% of the 4000 limit. The "/" key shows for Claude Code only, because the skills endpoint is empty for other agents.
- **Card:** the title is the status `msg`, because the API has no short title. The code block is at most 205 dp or one third of the screen.
- **Question sheet:** the question shows as text, not in a code block. An option is a row that presses its key at once. Next shows as a primary button after the other options. `Approval` has an optional close key for the sheet.
- **Tables:** `markdown()` moved to `ui/Markdown.kt`, beside the parser. A cell is one line, and a column is as wide as its widest cell.
- **Summary:** the outcome is the last agent text. The latest exchange is the last user text and the first reply after it. The activity counts the tool calls after the last user text. Summary has no composer and no card. An open question's sheet shows over it.
- **Settings:** the alerts row says "Agent alerts" and "When an agent needs you or finishes". Forget this Mac is a bold button with the error icon.
- **Old icons:** `ic_bell`, `ic_key`, `ic_mac`, `ic_tail` and `ic_usage` are gone. `ic_lock` stays for the lock screen.

### Deviations

- **Docs:** the docs changed in step 10, as the plan orders, and not with each code step.
- **iOS docs:** `docs/design.md` says that the iOS app still uses Pane, and points at the Pane spec at `750ce5f`.

### Left

- **Phone check (step 11):** take the screenshots in light and dark mode at font scale 0.9 and 1.3, with probe agents for the approval, question and working states. `docs/testing.md` lists the checks.
- **By hand:** the fling, follow, the alerts, and the "Hub not connected" banner with Retry.
- **Visual check:** no screen was seen on a device or the emulator. Only the build and the JVM tests check the UI.
- **HANDOFF.md:** its dated "Usage limits" line still describes the old right panel.

## Review (2026-12-16)

The full report is `review.md` in this folder. The base was `750ce5f`, and the fixed HEAD is `5be9839`.

### Plan amendments

- **Criterion 2:** a notification opens the agent with Home under it on a warm start too. It opens after the unlock, and it waits while Create is the top screen.
- **Decision 5:** the back stack and the saved state of each screen survive a relock and a recreation. They reset on Forget and on pairing.
- **Decision 10:** the outcome is the `assistant` text after the last user item. With no reply yet, Summary shows no outcome.
- **Step 3:** one spaces state for the pairing, not one per screen. It reloads on each visit, on a change of the agent set and on reconnect.

### Known issues, accepted

Each line gives the likelihood and the severity.

- A restored draft can stay after a send that a recreation cut off: 2, 5.
- A refusal note does not show under Summary: 3, 3.
- A table cell that starts with "# " loses the mark: 2, 3.
- A spaces load error has no error icon: 3, 2.
- The agent view model is keyed by the address only, across pairings: 1, 3.
- In a very short landscape window with a refusal, the card body can shrink to nothing while the keys stay: 2, 5.
- Cached agents can show for a moment when the last agent goes away and the reload fails: 1, 3.
- Some state on a screen is not saveable (a question answer, the folds, the follow position, the space picked in Create): 3, 3.
- A failed recent-folder load replaces the "may have started" note, and Create stays off: 2, 2.

### Closing check

Criteria 1 to 16 are delivered, with the known issues above. Criterion 17, the phone check, did not run, because the phone was not on USB. No screen was seen on a device.

### Phone test (2026-12-16)

Criterion 17 ran at `5be9839`, and all eight tests passed. Fixes followed, up to `5056993`. The most important is that the working icon turns on every screen again. The phone has not seen these fixes yet. The full list is in `review.md`, section 9.
