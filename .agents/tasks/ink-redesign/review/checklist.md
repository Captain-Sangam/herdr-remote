# Checklist

One row per implementation step and per acceptance criterion: the promise, and where to look. Paths are under `android/app/src/main/java/dev/herdrremote/` unless they start with `docs/` or `android/`.

## Steps

| Row | Promise | Where to look |
| --- | --- | --- |
| S1 | Ink tokens in place; role tokens for error, warning, banner; sans and mono scales; 15 dp shapes; state colours per decision 4; terminal colours in tokens and `live.html`. | `ui/theme/InkTheme.kt`, `android/app/src/main/assets/xterm/live.html` |
| S2 | Ink components in a new file; vector icons from the Ink paths; 48 dp targets; reduced motion honoured. | `ui/theme/InkComponents.kt`, `res/drawable/ic_ink_*.xml` |
| S3 | Shared spaces loader; Home, Spaces tree with search, Space detail with the `closed`/`other` guard, Agents with folds and stars; favourites in Store cleared by forget; Retry only signals the loop. | `ui/ListScreens.kt`, `net/Store.kt`, `watch/AgentsRepository.kt`, `ListsTest.kt` |
| S4 | Back stack with resets; bottom bar and drawer; Usage screen with show/dismiss; Create with every launch guard and Back off while busy; notification opens the agent over Home; TmuxBar, UsageOverlay, LaunchSheet removed. | `ui/App.kt`, `ui/ListScreens.kt` (`CreateScreen`), `ui/UsagePanel.kt`, `NavTest.kt` |
| S5 | Header with pill, app, model, space, kind; segments; reload loop moved up, after the gone return, keyed by segment, not under Live; composer per decision 12; Live footer data; notes kept. | `ui/AgentScreen.kt` (`AgentScreen`, `Transcript`, composer) |
| S6 | Decision card and question sheet; decision and answer logic unchanged; card in the composer's place under Transcript and Live. | `ui/AgentScreen.kt` (`Approval`) |
| S7 | Table parser and sideways table view; non-table text unchanged; sensitive copy kept. | `ui/Markdown.kt`, `ui/AgentScreen.kt` (`TranscriptRow`), `TableTest.kt` |
| S8 | `summarize()` and its view; original request rule; pending button never decides; question button reopens the sheet. | `ui/Summary.kt`, `SummaryTest.kt` |
| S9 | Settings with pairing data, alerts and permission flow, Usage, Forget; Pair and Lock in Ink; lock shows only name and Unlock; recents untouched. | `ui/SettingsScreen.kt`, `ui/PairScreen.kt`, `ui/App.kt` (`LockedScreen`), `MainActivity.kt` |
| S10 | Pane components deleted, rename to Ink, docs rewritten (design.md, ADR 0032, testing.md, AGENTS.md table). | `ui/theme/`, `docs/` |
| S11 | Phone check in both modes and two font scales. | As built note |

## Acceptance criteria

| Row | Promise | Where to look |
| --- | --- | --- |
| C1 | Ink look; no red or amber; errors bold with the error icon. | `InkTheme.kt`, `InkComponents.kt` (`InkNote`, state pill) |
| C2 | Bottom bar with blocked count on Agents; drawer from Home; Back to previous, Home from a root; notification over Home. | `App.kt` |
| C3 | Home: Needs approval and All spaces with count and most urgent state. | `ListScreens.kt` (`HomeScreen`) |
| C4 | Spaces: search and tree; Space detail by urgency with New tab except `closed`/`other`. | `ListScreens.kt` (`SpacesScreen`, `SpaceScreen`) |
| C5 | Agents: status groups with folds, Done and Idle closed at first, search, stars first and persistent. | `ListScreens.kt` (`AllAgentsScreen`), `Store.kt` |
| C6 | Offline: connecting log before data; banner with age and Retry later; old data dimmed and clickable. | `ListScreens.kt` (`StaleBanner`, `ConnectLog`, `stale`) |
| C7 | Agent screen header and segments; transcript keeps folds, senders, working row, follow, fling, scroll bar, sensitive copy, older pages; tables. | `AgentScreen.kt` |
| C8 | Decision card with kind, turn, text, code, Deny, Approve, Reload, refusal; question sheet with real options; turn and hash of the prompt shown. | `AgentScreen.kt` (`Approval`), `AgentViewModel.kt` |
| C9 | Composer with "/" and skills for Claude Code; hidden while blocked; clears after a returned result. | `AgentScreen.kt` |
| C10 | Summary parts only with data; stays current. | `Summary.kt`, `AgentScreen.kt` |
| C11 | Usage screen: fold per provider, meters, countdowns, Refresh, refresh on visit. | `UsagePanel.kt` |
| C12 | Create: Claude Code or Codex, space or recent folder, optional message, every guard, Back off while busy. | `ListScreens.kt` (`CreateScreen`) |
| C13 | Settings: pairing data, alerts switch and permission flow, Usage, Forget. | `SettingsScreen.kt` |
| C14 | Lock shows no agent data; recents blank. | `App.kt` (`LockedScreen`), `MainActivity.kt` |
| C15 | Three checks pass; new pure logic has tests. | `android/app/src/test/` |
| C16 | Docs describe Ink. | `docs/design.md`, `docs/adr/0032-ink-phone-preview.md`, `docs/testing.md`, `AGENTS.md` |
| C17 | Phone check, if attached. | As built note |
