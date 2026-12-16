# Brief: ink-redesign

## Name

`ink-redesign`

## Task

Build the 19 Ink design in the Android app. Ink is the offline prototype `design/ink.html` (commit `750ce5f`, ADR 0032). It replaces the Pane look (tmux bar, monospace everywhere, boxed panes) with grouped rows, folder icons, rounded corners and a black, white and blue palette that follows the system light or dark mode. It also changes the navigation. Done means:

- every Ink screen that the app can back with real data is built in Compose with the Ink tokens and layout;
- the app keeps every behaviour that it has today (approve, deny, questions, messages, skills, launch, usage, alerts, lock, pairing);
- the three checks pass and the screens are looked at on the phone over `adb` in light and dark mode;
- `docs/design.md` and ADR 0032 describe Ink as the current design.

## Repos

`herdr-remote`, `/Users/zeus/code/herdr-remote`, branch `design/19-ink`, HEAD `750ce5f` (main is `963854b`). Primary and only repo.

- **The reference:** `design/ink.html`. Screens (`?screen=` names, `design/ink.html:2302`): home, spaces, space, agents, usage, settings, offline, connecting, transcript, live, summary, message, skills, skillDraft, approval, editApproval, single, question, textAnswer, multiStep, review, create, terminal, newSpace. Tokens: `design/ink.html:115` (light) and `:149` (dark). UI font is the system sans (Roboto); code and terminal text are monospace.
- **Navigation today:** `android/.../ui/App.kt`. A `Screen` sealed class (Home, SpaceDetail, AllAgents, AgentDetail, Settings) and a `TmuxBar` with spaces, agents, settings. Usage is an overlay panel from a gauge key on Home (`UsagePanel.kt`). Ink has a bottom bar with Home, Spaces, Agents, Settings (`design/ink.html:2393`), a drawer (`:2603`), and Usage and Create as full screens.
- **Lists today:** `ui/ListScreens.kt`. `SpacesScreen` (Home), `SpaceScreen`, `AllAgentsScreen`, `LaunchSheet` (new tab or space), `StaleBanner` and `ConnectLog` (offline). Status order `blocked, error, done, working, idle` (`ListScreens.kt:62`). Ink Home has "Needs approval" and "All spaces" (`ink.html:2480`). Ink Spaces is a search box and a tree of spaces that open to their tabs (`:2530`). Ink Agents groups agents by status, with folds and a local favourite star (`:2561`).
- **Agent screen today:** `ui/AgentScreen.kt` (transcript, folds, approval, question sheet, answer field, skill list) and `ui/LiveView.kt` (xterm in a WebView), with `ui/AgentViewModel.kt`. Ink has a header with a state pill, a segmented control Transcript, Live, Summary (`ink.html:2924`), an approval card (`:2732`), a composer with a "/" key and a skill panel (`:3041`), and a question sheet (`:3135`). Summary is new: an outcome line, the pending request, the latest exchange, the activity and the first request, built from data the app already has.
- **Theme today:** `ui/theme/PaneTheme.kt` (tokens, light and dark from `isSystemInDarkTheme()`, `PaneTheme.kt:253`) and `ui/theme/PaneComponents.kt` (715 lines of components). JetBrains Mono fonts in `res/font/`.
- **Other screens today:** `ui/SettingsScreen.kt`, `ui/PairScreen.kt`, `LockedScreen` in `App.kt`. Ink has a Settings screen (`ink.html:2716`) but no pairing or lock screen.
- **Data:** `net/Models.kt`. An `Agent` has `space`, `tab`, `app`, `state`, `kind`, `msg`, `turn`, `title`. Ink's per-agent "task" line maps to `title`, or `msg` when blocked, as `AgentRow` does now (`ListScreens.kt:131`).

## Binding rules

- `AGENTS.md`: the three checks before each commit; commit, never push without asking; a new design decision gets an ADR, and the docs that describe the code change in the same commit; docs in the house style (`language` skill).
- `AGENTS.md`: the recents card stays blank in every build; screenshots are allowed (ADR 0024).
- ADR 0031 (`docs/adr/0031-tabs-and-spaces-from-the-phone.md`): the phone starts only Claude Code and Codex, in a space's folder or a recent folder. ADR 0032 says these launch rules still apply.
- SR-11 (`docs/product.md`): the lock screen shows no agent data.
- User memory: never lock, power off or reboot the phone in an `adb` test without asking.

## Criteria

None given. I optimise for, in order: (1) no lost behaviour or safety guard; (2) fidelity to Ink where the app has the data; (3) the smallest change that does it, reusing the view models and the API as they are; (4) a result the user can check on the phone.

## Non-goals

- **The Terminal option and the shell screen** (`ink.html:3196`, `:3252`). The phone cannot start a plain shell or run commands (ADR 0031, SR-2). The prototype itself labels the shell "Preview only".
- **Daemon, API and mod changes.** Ink adds no data that the daemon must send. If a step seems to need one, it is a question, not a step.
- **The iOS app** (`ios/`, paused at its step 6, uses Pane).
- Plain shell rows in the space tree, which the daemon does not list today.
- A new app icon or notification design.

## Known facts

- Pane already follows the system light or dark mode, so Ink needs no new theme switch.
- The question sheet, the native check boxes and the text answer exist (ADR 0030, `AgentScreen.kt:270`, `:393`, `:419`).
- The launch sheet and `GET /v1/recent` exist (ADR 0031, `ListScreens.kt:289`).
- Usage data exists (`GET /v1/usage`, `UsageState.kt`), with countdown labels (commit `89596ba`).

## Questions

Answered by the user on 2026-12-16:

1. **Drawer and bottom bar:** build both, as in the prototype.
2. **Favourites:** keep them on the phone only, in the app's local store.
3. **Fonts:** JetBrains Mono for code and terminal text, the system sans for the rest.

Open, for the agents:

4. Replace `PaneTheme` and `PaneComponents` in place, or add an Ink theme beside them and delete Pane at the end?
5. What Summary shows when the transcript has no tool steps or no first request, and whether it needs any data the app does not already load.
6. How to check the screens on the phone: screenshots per screen in both modes, at font scale 0.9 and 1.3.
