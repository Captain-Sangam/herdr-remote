⏺ ROUND 2 ink-redesign-r2

  Paths are under android/app/src/main/java/dev/herdrremote/.

  F1: amend.
  - While locked, onNewIntent must only store the address. Apply it after unlock, or the push runs against a UI that is not composed (MainActivity.kt:40).
  - push already skips a duplicate top (ui/App.kt:91).
  - If Create is busy, defer the push. Otherwise Create leaves composition and its scope cancels the launch (ui/ListScreens.kt:645,767).

  F2: accept, with conditions.
  - SR-11 holds only if the holder is hoisted but no SaveableStateProvider is composed while locked. LockedScreen stays the sole content (MainActivity.kt:40).
  - A locked recreation must not build HerdrRemoteUi. Restored state stays in the registry, which is acceptable.
  - Forget and pairing must reset the ViewModel stack and also drop every holder key. Today the holder dies with the paired branch (ui/App.kt:186). Once hoisted, a stale agent:<address> draft would survive into the next pairing.
  - Simpler: key the holder by a pairing generation, with key(gen) { rememberSaveableStateHolder() }.
  - Screen.SpaceDetail holds a whole Space (ui/App.kt:59). In a ViewModel that is fine; do not put it in a Bundle.
  - Process death still resets the stack while the holder restores orphan keys. This is harmless.
  - "Consume once" must also survive recreation, so store the consumed flag in the ViewModel.

  F3: accept.
  - After F2, a relock disposes Create and cancels the request (ui/ListScreens.kt:645). The rule "restored busy becomes unknown" must cover that path, not only recreation.
  - I would score L3, because relock now reaches it.

  F4: accept, amend the triggers.
  - reconnected has no replay (watch/AgentsRepository.kt:36). Collect it in the paired branch, or key the reload on state.connected.
  - A failed load must keep the last list, as it does now (ui/ListScreens.kt:214).
  - Forget is covered if the state lives inside the paired branch (ui/App.kt:185). Do not move it into the F2 ViewModel without a reset.
  - "Return from Create" needs an explicit counter again. The composition-entry reload disappears with shared state.
  - Create's picker should read the same state (ui/ListScreens.kt:657).

  F5: accept.
  - The fix must keep the Reload key outside the scrolling body (ui/AgentScreen.kt:325).
  - A CodeBlock that scrolls inside a scrolling card body nests two vertical scrolls. Cap the block and scroll only the body, or the reverse, not both.

  F6: accept. Verified at watch/WatchService.kt:303-311.

  F7: accept. toggleable announces the Mac's state, which lags one refresh after a tap. That is still correct.

  F8: amend.
  - "After the last user item" hides the outcome for the whole working turn. Summary then shows only the title and the exchange. That is acceptable, since "each part only with data".
  - A user item with a non-empty from (an agent message) also starts a turn (ui/Summary.kt:54). Keep that.
  - latest.reply needs the same role rule (ui/Summary.kt:51,76), or "[record too large]" shows as the reply.

  Known issues r1-6, r1-7 and r1-9: accept.

  Dismissals: accept. The footer guard is unchanged (ui/AgentScreen.kt:221).

  END ROUND 2
