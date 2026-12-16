• ROUND 2 ink-redesign-r1

  F1 — Amend (35). Criterion 2 requires Home underneath the agent (plan.md:116). Replace the stack using startStack(address) (ui/App.kt:83-84). Consume notifications once, deferring navigation while locked or launching. Pushing onto Create risks
  cancelling its request.

  F2 — Amend (24). Recreation loses the stack, but saveable drafts can survive (ui/App.kt:171,186,221, ui/AgentScreen.kt:122). Retain navigation in the ViewModel and the holder above the gate. Keep all screen composition below authentication
  (MainActivity.kt:39-45). Reset navigation, pending intents and holder generation on Forget and pairing. Scope agent ViewModels by pairing too (ui/AgentScreen.kt:113). After process death, discard orphaned screen state.

  F3 — Accept (16). Use a custom Saver mapping restored busy to unknown, restoring the warning for both states (ui/ListScreens.kt:652-656,787-796). Never convert a freshly started request during ordinary recomposition.

  F4 — Amend (36). Keep the cache pairing-scoped. Preserve refresh on each visit because renames produce no event (ui/ListScreens.kt:199-207). Refresh on successful reconnect, changed addresses and launch success. Distinguish an authoritative
  empty snapshot from initial loading, otherwise cached agents resurrect after the last removal (ui/ListScreens.kt:176-179, watch/Reducer.kt:48-56).

  F5 — Accept (20/14). Reserve keys before measuring the scrollable body against available height, including refusal notes (ui/AgentScreen.kt:350-373,415).

  F6 — Accept (24). Say expanded alerts can include commands while unlocked (watch/WatchService.kt:303-311).

  F7 — Accept (12). Preserve enabled = !busy and the passive child checkbox to avoid duplicate callbacks (ui/AgentScreen.kt:386,462-468).

  F8 — Amend (21). Filter both reply selectors to assistant text after the latest user. Preserve assistant-only pages when no user exists (ui/Summary.kt:51-52,73-81, SummaryTest.kt:43-48).

  Known issues

  • r1-6 — Accept (10). F2 makes stale drafts directly visible after recreation (ui/AgentScreen.kt:122,269).
  • r1-7 — Accept (9). Summary suppresses the refusal (ui/AgentScreen.kt:180-199,235-237).
  • r1-9 — Amend (6). Newly parsed cells expose previously pipe-prefixed text to heading stripping (ui/Markdown.kt:47,107,213).

  Dismissals

  • S5 — Accept. Existing dimensions guard remains (ui/AgentScreen.kt:221).
  • C1 — Amend. Explicit acceptance miss (plan.md:115, ui/ListScreens.kt:718-721), low priority, L3 × S2 = 6.

  END ROUND 2
