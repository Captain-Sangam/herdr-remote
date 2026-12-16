⏺ ROUND 1 ink-redesign-a2

  Position

  Change the tokens in place, add Ink components beside the Pane ones, then migrate one screen per commit and delete Pane last. Navigation is its own step after the theme. Summary is a pure function over data the agent screen already holds.

  Reasoning

  - Q4, hybrid. Every screen reads Pane.colors, Pane.type and Pane.space (about 195 uses in ui/*.kt, object at ui/theme/PaneTheme.kt:175). Swapping the values at PaneTheme.kt:64-99, :137-146 and :162-170 re-skins the app with no screen edits, so step 1 builds. Components differ in structure (PaneBox, TmuxBar, StatusRow), so the new
    ones go in a new InkComponents.kt and the old ones are deleted when their last caller is gone. The Pane to Ink rename is one mechanical final commit.
  - Screen by screen after that. Behaviour sits in the view models and in a few composables that should be restyled, not rewritten: Approval (AgentScreen.kt:270), Transcript (:486), rememberMessageFling (:629) and LaunchSheet (ListScreens.kt:289).
  - Q5. Summary needs no new data. It uses TranscriptState.items and nextCursor (AgentViewModel.kt:29-37), PromptView (Models.kt:84), Agent.title and msg (Models.kt:15-17) and fold() (AgentScreen.kt:444).

  Outline

  Order (each step is one commit, with the three checks green):

  1. Tokens in PaneTheme.kt:
     - Ink light and dark values (ink.html:115, :149), plus new fields well, tint, blue, pale.
     - A sans() scale for UI text. mono() (:128) stays for code, transcript tool rows and CodeBlock.
     - 15 dp shapes.
     - terminalBg and terminalFg (:183) do not change.
  2. InkComponents.kt: header, group and row, state pill, segmented control, bottom bar, drawer, primary and secondary buttons, search box, fold heading, sheet. Vector icons go in res/drawable. There is no icon dependency (build.gradle.kts:44-50).
  3. Navigation in App.kt:
     - Screen (:43) gains Spaces, Usage and Create(space: Space?).
     - TmuxBar (:167) becomes the bottom bar, which keeps the blocked count (:171).
     - The drawer adds Usage, New tab and New space.
     - UsageOverlay and the semantics clear (:133-137, :175) go. Usage becomes a screen that reuses SpacesUsage (UsagePanel.kt:72) and UsageState.kt.
  4. Home (SpacesScreen, ListScreens.kt:146): "Needs approval" and "All spaces". Keeps the spaces reload (:158), ConnectLog (:104), StaleBanner and .stale (:79-86).
  5. Spaces tree and Agents:
     - SpaceScreen (:240) keeps the closed and other guard (:270).
     - AllAgentsScreen (:414) becomes status groups with folds and stars.
     - Favourites are a string set in Store (the pattern at Store.kt:17), cleared by forget() (:49).
  6. Create: the LaunchSheet body as a full screen. Keep exactly Gate.locked (:370), the unknown logic (:387-393), the enabled rule (:405) and the locked dismiss. There is no Terminal option.
  7. Agent screen (AgentScreen.kt:109):
     - Header with pill, and segments Transcript, Live, Summary (:192).
     - Approval card and question sheet restyled only. The question, dismissed, sheet and refusal logic (:156-190) is untouched.
     - Composer keeps enabled = !a.blocked (:235), the "/" query (:218), and follow set on send.
     - SensitiveClipboard stays around the transcript (:194).
  8. Summary: new ui/Summary.kt with summarize(agent, prompt, items, complete = nextCursor.isEmpty()). The Summary tab must keep the transcript poll (:500) running.
     - Outcome: the last assistant text, else title.
     - Pending: when blocked, prompt.question or msg, with a button that opens the sheet or switches to Transcript.
     - Latest exchange: the last user text and the assistant text after it.
     - Activity: the last steps Entry, expandable.
     - Original request: the first user text, only when complete.
     - A missing part is left out. A terminal-source transcript shows the outcome and the pending request only.
  9. Settings, Pair and LockedScreen (App.kt:63) restyled with the Ink tokens. The lock screen keeps only the name and Unlock.
  10. Delete PaneComponents.kt, rename, and update docs/design.md, ADR 0032 and docs/testing.md.

  Invariants, and how each one fails:

  - Stale approve: decisionRequest carries the turn and the hash (AgentViewModel.kt:146). It fails if the Summary button calls decide directly, so it must only navigate.
  - Blocked composer: fails if the new composer drops enabled.
  - Follow and fling: fails if the segmented control recreates Transcript without the hoisted follow (:120).
  - Launch: a double start if unknown resets when the screen recomposes or the user navigates. Keep it in the screen state and lock Back while busy.
  - SR-11: fails if the drawer or bar renders while locked (MainActivity.kt:41).
  - Recents: MainActivity.kt:32-38 is untouched.
  - Offline: fails if the new rows skip .stale.

  Verification:

  - Unit tests: summarize (no steps, no user item, incomplete page, blocked question, terminal source), agent grouping with favourite order, the search filter, and the Store favourites round trip. The existing tests do not change.
  - Phone (Q6): a scratch script loops cmd uimode night yes|no and font_scale 0.9|1.3 (docs/testing.md:227-228). It walks the screens with adb shell input tap and takes a screencap of each (:216). The probe agents provide approval, question and working states. It restores scale 1.0 and the original mode.
  - Offline: stop the daemon, with the user's approval.
  - Recents: KEYCODE_APP_SWITCH, then a screenshot.
  - Lock: only by the app's own background timeout, never by locking the device.

  Assumptions

  - Ink defines status colours for the five states. Not checked beyond the tokens at ink.html:115-125.
  - Agent.address is stable enough to be the favourite key.
  - "New tab" from the drawer can pick a space from /v1/spaces.
  - Back keeps going to Home (App.kt:130).
  - Step counts in Activity come from the loaded items only.

  Confidence

  78

  END ROUND 1
