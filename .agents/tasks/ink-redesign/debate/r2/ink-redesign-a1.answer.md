• ROUND 2 ink-redesign-a1

  ## Position

  I concede both disputed points. I support the draft’s architecture, with one unresolved font contradiction and several implementation gaps.

  ## Reasoning

  Components. StatusRow requires a state and fixed metadata (ui/theme/PaneComponents.kt:226–234). Ink’s generic row has independent leading and trailing slots (design/ink.html:2407–2415). A separate component file avoids transitional adapters.

  Connecting. Cancel has no useful independent effect. Stopping the repository clears cached state (watch/AgentsRepository.kt:48–52). Retry should interrupt only the back-off delay (watch/AgentsRepository.kt:87–88).

  ## Outline

  1. Steps 1–2. Decisions 14 and 15 conflict (draft.md:41–42). The user chose JetBrains Mono for terminal text (brief.md:61). Set xterm’s font explicitly and load it before measuring terminal width (assets/xterm/live.html:33–65).

  2. Step 3. Preserve existing screen signatures until step 4. Keep ListPane through step 9 because Settings still calls it (ui/SettingsScreen.kt:66,160). Test Retry waking back-off without starting duplicate streams or clearing cached agents. The proposed list tests miss this (draft.md:101).

  3. Step 4. Replace both launch callers and preserve success reloads before deleting LaunchSheet (ui/ListScreens.kt:170,258,396–399). Retain PaneSheet for questions (ui/AgentScreen.kt:188). Remove overlay semantics suppression (ui/App.kt:137). Derive usage visibility from navigation, refresh on entry and preserve minute ticks (ui/
     UsagePanel.kt:95–102,134–145). Scope cached readings to the paired branch so Forget cannot expose another Mac’s readings.

  4. Step 5. Run one lifecycle-bound reload effect after the missing-agent return, only for Transcript or Summary, keyed by address and working state (ui/AgentScreen.kt:142–150,496–509). TranscriptLoaderTest.kt:22–49 cannot detect polling during Live. Verify lifecycle and segment transitions separately.

  5. Draft clearing. onSent() currently runs for every returned result (ui/AgentViewModel.kt:353–355), including outcome_unknown (docs/api.md:40). Criterion 9 requires an explicit sent check and regression test.

  6. Step 11. Target the selected USB serial, restore appearance in a cleanup trap, use scratch probes and never Forget or approve real work. Test offline transitions with controlled fixtures. Screenshots cannot establish fling, follow, guarded actions or notification delivery (docs/testing.md:154–161,176–179). Record untested
     states explicitly.

  ## Assumptions

  Phone testing preserves existing pairing and user data.

  ## Confidence

  96

  END ROUND 2
