⏺ IMPLEMENT ink-redesign-impl implement

  Section 2 matched 750ce5f before step 1. After every step, all three checks passed: daemon tests, app tests and build, and the format check.

  Steps
  1. Done (d49d355): Ink tokens, role tokens (danger, warn, banner), sans and mono type, 15 dp shapes, terminal colours. The grep found no red or amber.
     - Files: PaneTheme.kt, PaneComponents.kt, ListScreens.kt, UsagePanel.kt, PairScreen.kt, AgentScreen.kt, live.html, TextsTest.kt.
  2. Done (cfa452c): the Ink components and 31 ic_ink_* drawables made from the prototype's paths.
     - Files: InkComponents.kt, res/drawable/ic_ink_*.xml.
  3. Done (bc0f348): Home, Spaces, space detail and Agents, favourites in Store, and Retry. retry() only signals the existing loop: no start(), no launch. Added ListsTest.
     - Files: ListScreens.kt, AgentsRepository.kt, Store.kt, App.kt, ListsTest.kt.
  4. Done (aba8441): the back stack, bottom bar, drawer, Usage screen and Create screen. Create keeps every launch guard, and Back is off while a start runs. Added NavTest.
     - Files: App.kt, ListScreens.kt, UsagePanel.kt, NavTest.kt.
  5. Done (a848e94): the agent screen. The reload loop runs after the "agent is gone" return, keyed by address, working state and segment. TranscriptLoaderTest and SentMarkTest pass.
     - Files: AgentScreen.kt.
  6. Done (44e9627): the decision card and the question sheet. The decide and answer calls did not change; Deny and Approve only swapped places on screen.
     - Files: AgentScreen.kt.
  7. Done (d856e8c): markdown tables. Added TableTest.
     - Files: Markdown.kt, AgentScreen.kt, TableTest.kt.
  8. Done (33b5704): the Summary segment. Added SummaryTest with the 7 named cases.
     - Files: Summary.kt, AgentScreen.kt, SummaryTest.kt.
  9. Done (cac2afd): Settings, Pair and Lock. PairingTest passes.
     - Files: SettingsScreen.kt, PairScreen.kt, App.kt, InkComponents.kt.
  10. Done (985cd4c): renamed Pane to Ink and merged the components into one file. The grep for "Pane" in android/app/src/main finds nothing.
      - Docs: design.md (rewritten), ADR 0032, architecture.md, testing.md, product.md, docs/README.md, README.md, HANDOFF.md, AGENTS.md.
  11. Not run: adb devices listed no device, so the phone check did not run.

  Deviations
  - The docs changed in step 10 only, as the plan orders.
  - design.md says that iOS still uses Pane, and points at the old spec at 750ce5f.
  - TextsTest now expects inline code in JetBrains Mono (decision 15).

  Main assumptions (all are in the As built note)
  - An unknown agent state goes in the Idle group, last.
  - In the Spaces tree, the first space starts open, and a search opens every match.
  - When the user returns from Create, the screen under it loads the spaces again.
  - New tab from the drawer starts with no space chosen.
  - Result notes show under the segments.
  - The "/" key shows for Claude Code only.
  - The card title is the status msg, because the API has no short title.
  - A question option answers at once.
  - A table cell is one line.
  - Summary's latest exchange shows also while a question waits.
  - The drawer is Material 3's ModalNavigationDrawer.

  Left
  - The phone check, and the fling, follow, alerts, and the offline banner with Retry by hand. No screen was seen on a device or the emulator.
  - HANDOFF.md has a dated "Usage limits" line that still describes the old panel.

  Final commit: ea1fe19 (docs: as-built note for ink-redesign). Nothing was pushed.

  STATUS: done

  END IMPLEMENT implement
