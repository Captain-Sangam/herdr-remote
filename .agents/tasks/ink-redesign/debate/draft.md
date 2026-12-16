# Plan: build the 19 Ink design in the Android app

## 1. Outcome

The Android app gets the 19 Ink design from `design/ink.html` (ADR 0032). Ink replaces the Pane look: grouped rows with rounded corners and folder icons, a black, white and blue palette in light and dark mode, the system sans font for text and JetBrains Mono for code. The navigation changes to a bottom bar (Home, Spaces, Agents, Settings) and a drawer, with full screens for Usage and Create. The agent screen gets a third view, Summary, made from data the app already loads.

Only the Android app changes. The daemon, the API, the mod and the iOS app stay as they are. Every behaviour of the app stays: approve, deny, questions, messages, skills, launch, usage, alerts, the lock screen and pairing. The prototype's Terminal option and shell screen are not built, because the phone can start only Claude Code and Codex (ADR 0031).

## 2. Current behaviour

Revision: `herdr-remote` at `750ce5f` on `design/19-ink`. Kotlin paths are under `android/app/src/main/java/dev/herdrremote/`.

- **Theme.** `ui/theme/PaneTheme.kt` holds the colour tokens (`PaneLight` at `:64`, `PaneDark` at `:83`), the type scale (`mono()` at `:128`, `PaneTypeScale` at `:137`), spacing (`:149`), shapes (`:163`), the `Pane` object (`:175`) and `PaneTheme()` (`:253`), which follows `isSystemInDarkTheme()`. Every screen reads `Pane.colors`, `Pane.type` and `Pane.space`.
- **Components.** `ui/theme/PaneComponents.kt`: `StatusTag` (`:97`), `StatusGlyph` (`:112`), `StatusMeter` (`:170`), `PaneBox` (`:190`), `StatusRow` (`:226`), `PaneHeader` (`:275`), `PaneSubline` (`:326`), `PaneTabs` (`:343`), `TmuxBar` (`:379`), `KeyButton` (`:448`), `PromptField` (`:511`), `PaneNote` (`:591`), `PaneBanner` (`:625`), `PaneSwitch` (`:639`), `PaneField` (`:660`), `CodeBlock` (`:694`). There is no icon library (`android/app/build.gradle.kts:44-50`).
- **Navigation.** `ui/App.kt`: `Screen` (`:43`) has Home, SpaceDetail, AllAgents, AgentDetail and Settings. `TmuxBar` (`:167`) switches spaces, agents and settings, with the blocked count on agents (`:171`). Back always goes to Home (`:130`). Usage is an overlay (`UsageOverlay`, `:175`) whose state lives only while Home shows (`:132`).
- **Lists.** `ui/ListScreens.kt`: `urgency` and `rank` (`:62-65`), `counts` (`:70`), `stale` (`:79`), `StaleBanner` (`:86`), `ConnectLog` (`:104`), `AgentRow` (`:131`, title from `label`, detail from `msg` when blocked, else `title`). `SpacesScreen` (`:146`) loads `/v1/spaces` on each change of the agent set and after a launch (`:158`) and shows "needs you" and the spaces. `SpaceScreen` (`:240`) reloads the space and hides New tab for the `closed` and `other` groups (`:270`). `LaunchSheet` (`:289`): recent folders, Claude Code or Codex, an optional first message of 4000 characters, the `Gate.locked` check, a UUID request id, no retry, Start off after an unknown outcome, the sheet locked while busy. `AllAgentsScreen` (`:414`): blocked first, then by urgency.
- **Agent screen.** `ui/AgentScreen.kt`: `AgentScreen` (`:109`) shows the header, the approval pane or the question sheet (`:154-190`), the tabs transcript and live (`:192`), the skill list for a "/" draft (`:217-221`) and `PromptField`, which is off while blocked (`:223-233`). `Approval` (`:270`) draws the prompt with its keys, check boxes and text field. `Transcript` (`:486`) runs the reload loop (`:501`), follow, the message fling (`:629`) and the scroll bar. `fold()` (`:444`) puts tool steps in one row. `markdown()` (`:464`) is light markdown without tables. `ui/AgentViewModel.kt` holds the transcript (`TranscriptState`, `:29`; the newest page first, earlier pages on demand through `nextCursor`), the prompt, the turn and hash of a decision (`:146`) and sends.
- **Live view.** `ui/LiveView.kt` (xterm in a WebView, read-only). `assets/xterm/live.html:41` sets the terminal palette, background `#14161e`.
- **Usage.** `ui/UsagePanel.kt`: `SpacesUsage` (`:72`), `rememberSpacesUsage` (`:119`), the panel and meters. `ui/UsageState.kt` has the labels and the countdowns.
- **Other screens.** `ui/SettingsScreen.kt` (endpoints, device id, watch settings, Forget this Mac). `ui/PairScreen.kt`. `LockedScreen` in `ui/App.kt:63` (name and Unlock only, SR-11). `MainActivity.kt` keeps the recents card blank.
- **Connection.** `watch/AgentsRepository.kt` reconnects the event stream with a back-off from 1 s to 30 s (`:62-87`). It has no way to retry at once.
- **Store.** `net/Store.kt` keeps settings in `SharedPreferences`; `forget()` (`:49`) clears them.

## 3. Decisions

| # | Decision | Why | Strongest rejected alternative |
| --- | --- | --- | --- |
| 1 | Change the Pane tokens in place first, so that every screen takes the Ink colours, type and shapes in one step. | Every screen reads `Pane.colors`, `Pane.type` and `Pane.space`, so one file re-skins the app and the build stays green. | A second theme beside Pane: two sets of tokens to keep in step until the end. |
| 2 | Put the new Ink components in a new file, `ui/theme/InkComponents.kt`. Delete each Pane component when its last caller is gone. Rename `Pane` to `Ink` in one mechanical commit at the end. | The Ink components differ in structure (groups, pills, segments, drawer), so wrappers that keep the Pane signatures would hide that. | Change the Pane components in place behind wrappers: the wrappers must be removed later and keep the old shapes alive meanwhile. |
| 3 | The icons are vector drawables made from the Ink paths (`design/ink.html:2101-2157`). No icon library. | The app has no icon dependency, and the Ink set is small. | Material icons: a new dependency and a different look. |
| 4 | Status uses Ink's rules: Waiting (blocked) in blue and bold, Error in the text colour and bold, Working in the text colour with a blue icon, Done muted with a blue icon, Idle muted. Each state has its own icon (`design/ink.html:367-386`, `:2169`). | The design gives meaning by icon and weight, not by red or amber. | Keep Pane's status colours: not the chosen design. |
| 5 | Navigation: four roots in a bottom bar (Home, Spaces, Agents, Settings), and a drawer from the menu key on Home with the same roots plus Usage limits, New tab and New space. Back follows a stack: it returns to the screen the user came from. | The user chose both. Space detail now sits between a list and an agent, so "back to Home" would lose the place. | Back always to Home (today's rule): wrong once Space detail opens agents. |
| 6 | Usage becomes a full screen. Its state (`SpacesUsage`) moves up to `HerdrRemoteUi`, so a reading stays while the app runs and a new visit refreshes it. | One line keeps today's cached reading and refresh rule. | State inside the Usage screen: each visit starts empty. |
| 7 | Create is a full screen with New tab and New space. New tab has a space picker (spaces without `closed` and `other`), New space a recent-folder picker. Open with: Claude Code or Codex. All `LaunchSheet` guards stay. Back is off while a request runs. | ADR 0031 allows only these two programs. The guards stop a second start. | The Terminal option: outside ADR 0031 and SR-2. |
| 8 | Favourites are a set of agent addresses in `Store`, cleared by `forget()`. They sort first inside their status group. | The user chose phone-only favourites. The address is the key that the API gives. | A daemon field: outside scope. |
| 9 | The offline banner has Retry, which wakes the reconnect loop at once and resets the back-off. The connecting state shows the endpoint log and no Cancel. | The repository reconnects by itself; Retry only cuts the wait. Cancel has nothing to stop. | Cancel that ends an attempt: a second state machine for no gain. |
| 10 | Summary is a pure function of the agent, the prompt and the loaded transcript, in a proposed `ui/Summary.kt`. It leaves out a part with no data. "Original request" shows only when all pages are loaded (`nextCursor` empty). Its pending button only switches to Transcript or opens the question sheet. | No new data. A decision must come from the card that shows the turn and hash. | Load all older pages for Summary: unbounded requests. |
| 11 | The transcript reload loop moves from `Transcript` up to `AgentScreen` and runs while Transcript or Summary shows. | Summary must stay current. Today the loop stops when `Transcript` leaves the screen. | A second loop for Summary: two loops on one model. |
| 12 | The composer hides while the agent is blocked, as in Ink. It stays for an agent in error and under Live, as today. | Ink hides it where nothing can be sent. Sending to an error agent and from Live work today. | Hide it for error and Live as the prototype does: a lost behaviour. |
| 13 | Markdown tables in agent replies render as a table that scrolls sideways (`design/ink.html:2738-2837`). A table needs a delimiter row, and pipes in inline code or indented lines do not split cells. | The design shows it, agent replies contain tables, and the parser is pure and testable. | Leave tables as text: a visible gap from the design. |
| 14 | The live view and the terminal tokens take Ink's terminal colours: background `#080e18`, text `#e0e6ed` (`design/ink.html:834-842`). The ANSI colours stay. | Two values; the rest of the palette works on both. | A new terminal font: xterm's monospace is enough. |
| 15 | JetBrains Mono stays for code, tool steps and terminal text. The system sans is for the rest. | The user chose it. | Mono everywhere: the Pane look. |

## 4. Scope and acceptance criteria

Delivered: the Ink look and navigation, the screens home, spaces, space, agents, usage, settings, offline, connecting, transcript, live, summary, message, skills, skillDraft, approval, editApproval, single, question, textAnswer, multiStep, review, create and newSpace, backed by real data; the pair and lock screens in Ink tokens; the docs.

Not delivered: the Terminal option and the shell screen; plain shell rows in the tree; daemon, API, mod or iOS changes; a new app or notification icon.

Acceptance criteria:

1. The app uses Ink tokens in light and dark mode, the system sans for text and JetBrains Mono for code.
2. The bottom bar has Home, Spaces, Agents and Settings, with the blocked count on Agents. The drawer opens from Home and reaches the four roots, Usage limits, New tab and New space. Back returns to the previous screen, and to Home from a root.
3. Home shows "Needs approval" with the blocked agents and "All spaces" with each space, its agent count and its most urgent state.
4. Spaces has a search box and a tree: each space opens to its agents with their state. Space detail lists its agents by urgency and has New tab (not for `closed` and `other`).
5. Agents groups agents by status (Needs approval, Errors, Working, Done, Idle) with folds, Done and Idle closed at first, a search box and a favourite star that sorts first and survives an app restart.
6. While the stream is down: a connecting state with the endpoint log before the first data, and later a "Hub not connected" banner with the age of the data and Retry; the old data stays visible, dimmed and not clickable.
7. The agent screen has a header with the state pill and the segments Transcript, Live and Summary. The transcript keeps folds, sender names, the working row, follow, the fling, the scroll bar, sensitive copy and older pages, and shows tables.
8. A permission prompt shows as a decision card with its kind, turn, text, code, Deny and Approve, and Reload; a refusal shows in the card. A question opens the sheet with the real options, check boxes and text field. A decision sends the turn and hash of the prompt shown.
9. The composer has the "/" key and the skill panel for Claude Code, hides while blocked, and clears only after a send succeeds.
10. Summary shows the outcome, a pending request with a button that opens it, the latest exchange, the activity and the original request, each only when the data exists, and stays current while it shows.
11. Usage is a full screen with a fold per provider, the meters, the countdowns and Refresh.
12. Create starts Claude Code or Codex in a space or a recent folder with an optional first message, with every guard of `LaunchSheet`.
13. Settings shows the pairing data, the alerts switch and its permission flow, Usage limits and Forget this Mac.
14. The lock screen shows no agent data, and the recents card stays blank.
15. The three checks pass. The new pure logic has unit tests.
16. `docs/design.md` describes Ink, ADR 0032 says the app uses it, and `docs/testing.md` lists the phone checks.
17. The screens are checked on the phone in light and dark mode at font scale 0.9 and 1.3, if the phone is attached.

Failure cases to handle: an agent that goes away while open ("This agent is gone"), an empty agent list, no recent folders, a failed spaces load, a stale prompt, an unknown launch outcome, a locked gate, a transcript with only terminal text.

## 5. Implementation plan

Run the three checks from `AGENTS.md` before each commit: `cd daemon && go test ./...`, `cd android && JAVA_HOME=/opt/homebrew/opt/openjdk@17 ANDROID_HOME=/opt/homebrew/share/android-commandlinetools ./gradlew testDebugUnitTest assembleDebug`, `scripts/format.sh --check`.

### Step 1: Ink tokens

- **Change.** In `PaneTheme.kt`, set `PaneLight` and `PaneDark` to the Ink values (`design/ink.html:115-129`, `:149-159`) and add the fields Ink needs (well, tint, blue, pale). Add a system-sans scale for text; keep `mono()` for code. Set the shapes to Ink's 15 dp radius. Map the status colours to decision 4. Set `terminalBg` and `terminalFg` and `live.html`'s background, foreground and cursor to decision 14.
- **Implements.** Decisions 1, 4, 14, 15.
- **Invariant.** Every screen still builds and runs; only the look changes. Fails toward an odd-looking but working screen.
- **Verified today.** Tokens at `PaneTheme.kt:64-99`, `:128-146`, `:163-170`; `live.html:41-47`.
- **Depends on.** Nothing.
- **Check.** The three checks.

### Step 2: Ink components and icons

- **Change.** Proposed `ui/theme/InkComponents.kt`: header (back or menu key, title, subtitle or "Hub connected", trailing keys), section heading with a count, group, row (leading slot, name, meta, trailing chevron or state), state pill, segmented control, bottom bar, drawer, primary and secondary buttons, search field, fold heading, sheet, composer, connection banner. Proposed vector drawables `res/drawable/ic_ink_*.xml` from `design/ink.html:2101-2157`. Keys and rows are at least 48 dp high. Reduced motion stays honoured (`PaneComponents.kt:145`).
- **Implements.** Decisions 2, 3.
- **Invariant.** No screen uses them yet; nothing changes on screen.
- **Verified today.** No icon library; drawables in `res/drawable/` are app-specific.
- **Depends on.** Step 1.
- **Check.** The three checks.

### Step 3: Home, Spaces, Space detail, Agents

- **Change.** One shared spaces loader (a proposed `rememberSpaces(app, reload)` in `ListScreens.kt`) with today's reload rule. Home: "Needs approval" and "All spaces" (`design/ink.html:2480-2523`). Spaces: search and the expandable tree (`:2530-2559`). Space detail (`:2612-2645`) keeps the `closed` and `other` guard. Agents: status groups with folds and stars (`:2561-2591`). Favourites in `Store` per decision 8. Offline and connecting per decision 9: add `retry()` to `AgentsRepository` that wakes the back-off wait. Keep the pure helpers (grouping, search, favourite order) as top-level functions.
- **Implements.** Decisions 4, 8, 9.
- **Invariant.** Blocked first, unknown states last, the row text rule of `AgentRow`, dimmed and inert old data while offline. Fails toward showing old data, never toward hiding an agent.
- **Verified today.** `ListScreens.kt:62-79`, `:131-141`, `:146-225`, `:240-277`, `:414-455`; `AgentsRepository.kt:62-87`; `Store.kt:49`.
- **Depends on.** Step 2.
- **Check.** The three checks, with proposed `ListsTest.kt` for grouping, search and favourite order.

### Step 4: Navigation, Usage and Create

- **Change.** `App.kt`: `Screen` gains Spaces, Usage and Create (space or new space). A back stack per decision 5. The bottom bar and the drawer replace `TmuxBar`. `SpacesUsage` moves up per decision 6; the Usage screen (`design/ink.html:2667-2714`) reuses the meters and `UsageState.kt`. Create (`:3196-3232`, without Terminal) takes the `LaunchSheet` body and its guards per decision 7. A notification opens the agent with Home under it. Delete `TmuxBar`, `UsageOverlay` and `LaunchSheet`.
- **Implements.** Decisions 5, 6, 7.
- **Invariant.** One start per tap, never retried; Start off after an unknown outcome; Back off while busy; `Gate.locked` refuses. Fails toward no launch.
- **Verified today.** `App.kt:43-59`, `:110-178`; `ListScreens.kt:289-406`; `UsagePanel.kt:72-151`.
- **Depends on.** Step 3.
- **Check.** The three checks, with a proposed unit test for the back stack if it is a pure function.

### Step 5: The agent screen

- **Change.** Header with the state pill; segments Transcript and Live (Summary comes in step 8). Move the reload loop up per decision 11. The transcript in Ink style (`design/ink.html:2839-2847`, `:2924-3016`). The composer with the "/" key and the skill panel (`:3041-3047`) per decision 12. Live in the Ink frame with today's footer data.
- **Implements.** Decisions 11, 12.
- **Invariant.** Follow, fling, the scroll bar, haptics, `SensitiveClipboard`, older pages and the working row stay. The composer clears only after a sent message. Fails toward a kept draft.
- **Verified today.** `AgentScreen.kt:109-233`, `:486-652`, `:681-820`; `LiveView.kt`.
- **Depends on.** Step 4.
- **Check.** The three checks; the existing `TranscriptLoaderTest` and `SentMarkTest` pass.

### Step 6: Decision card and question sheet

- **Change.** `Approval` (`AgentScreen.kt:270`) as the Ink decision card (`design/ink.html:2732-2736`) and the question sheet (`:3135-3194`), with the real options, check boxes and text field from `PromptView`. The logic at `AgentScreen.kt:154-190` and `AgentViewModel.kt:142-152`, `:312-340` does not change.
- **Implements.** Decision 10's rule that decisions come only from the card.
- **Invariant.** A decision carries the turn and hash of the prompt drawn; one action per tap; a prompt only the Mac can answer shows no keys. Fails toward refusal.
- **Verified today.** `Models.kt:84-104`; `AgentScreen.kt:270-435`.
- **Depends on.** Step 5.
- **Check.** The three checks.

### Step 7: Markdown tables

- **Change.** A pure table parser beside `markdown()` and a table view that scrolls sideways, per decision 13.
- **Implements.** Decision 13.
- **Invariant.** Text that is not a table renders as before. Fails toward plain text.
- **Verified today.** `markdown()` at `AgentScreen.kt:464` has no tables.
- **Depends on.** Step 5.
- **Check.** The three checks, with a proposed `TableTest.kt`: a table, no delimiter row, a pipe in inline code, an indented line, a shell pipeline.

### Step 8: Summary

- **Change.** Proposed `ui/Summary.kt`: `summarize(agent, prompt, items, complete)` and its view (`design/ink.html:2869-2922`), as the third segment.
- **Implements.** Decisions 10, 11.
- **Invariant.** No decision from Summary; no part from missing data. Fails toward leaving a part out.
- **Verified today.** `TranscriptState` (`AgentViewModel.kt:29-37`), `fold()` (`AgentScreen.kt:444`).
- **Depends on.** Steps 5 and 6.
- **Check.** The three checks, with a proposed `SummaryTest.kt`: no tool steps, no user item, pages left, a blocked question, a permission prompt, a terminal-text transcript.

### Step 9: Settings, Pair and Lock

- **Change.** Settings as in `design/ink.html:2716-2730`, plus Forget this Mac and the watch permission flow. Pair and Lock in Ink tokens and components.
- **Implements.** Scope.
- **Invariant.** The lock screen shows only the name and Unlock; `MainActivity.kt` recents handling does not change. Fails toward showing less.
- **Verified today.** `SettingsScreen.kt:57-188`; `PairScreen.kt`; `App.kt:63-106`.
- **Depends on.** Step 2.
- **Check.** The three checks; `PairingTest` passes.

### Step 10: Clean up and docs

- **Change.** Delete the Pane components with no callers. Rename `Pane` to `Ink` (object, theme function, files). Rewrite `docs/design.md` for Ink. Update ADR 0032's Consequences, `docs/testing.md` and the doc table in `AGENTS.md`.
- **Implements.** Decision 2; AGENTS.md doc rule.
- **Invariant.** Behaviour does not change.
- **Depends on.** Steps 1 to 9.
- **Check.** The three checks; `grep -rn "Pane\b" android/app/src/main` shows no leftover theme name.

### Step 11: The phone check

- **Change.** No code. If `adb devices` lists the phone: install the APK, save the night mode and font scale, take a screenshot of each reachable screen in light and dark mode at font scale 0.9 and 1.3, then restore both values. Keep the screenshots in the scratch folder, not in the repository, because they show real transcripts. Never lock, reboot or power off the phone, and do not stop the daemon. If no phone is attached, record that the check did not run.
- **Implements.** Criterion 17.
- **Check.** The screenshots compared with the prototype; findings under As built.

## 6. Testing strategy

- Criteria 1 to 14: steps 1 to 9, each with the three checks; criterion 17 on the phone.
- Criterion 15: the existing JVM tests plus the proposed `ListsTest`, `TableTest` and `SummaryTest`.
- The offline banner and Retry are not checked on the phone: that needs the daemon stopped, which only the user may do.

## 7. Constraints and open questions

- No blockers. All steps are ready.
- Assumption: agent addresses are stable while a terminal lives, so they are good favourite keys.
- Assumption: the phone may not be attached; step 11 then records "not run".

## 8. For the implementer

Check that `750ce5f` still matches the files in section 2. Work the steps in order. Each step ends with its Check and a commit. Write an "As built" section at the end of this file. Stop for: a guard in sections 3 or 5 that cannot be kept, a need for a daemon or API change, or a check that fails without a change to a decision.

## 9. Verification status

Draft. File references checked against `750ce5f`.
