⏺ ROUND 3 ink-redesign-r2

  Checked by reading the fix patch at 6227a74; I ran no tests or builds. Paths are under android/app/src/main/java/dev/herdrremote/.

  1. Spaces list: fixed.
     - The list lives in AppModel.spaces (ui/App.kt:334) and reset() clears it on pairing and Forget (ui/App.kt:355-360).
     - A failed load keeps the last list (ui/ListScreens.kt:229).
     - It reloads on each visit, on an agent-set change and on reconnect (LaunchedEffect(state.agents.keys, state.connected) in rememberSpaces).
     - "Loading…" replaces the false empty state.
     - No reload counter was added for the return from Create. The load on composition entry still covers it, because the effect stayed per screen.
  2. Notification while the app runs: fixed.
     - onNewIntent only stores model.pending.
     - The paired branch applies it, so it opens after the unlock, and it waits while Create is busy (openPending).
     - A recreation does not reopen it (savedInstanceState == null guard in MainActivity.onCreate).
     - It replaces the stack with [Home, agent] instead of pushing. That matches criterion 2.
  3. Place kept through relock and recreation: fixed.
     - The stack is in the activity AppModel.
     - The holder sits above the lock, under key(model.gen).
     - SR-11 holds: while locked, setContent composes only LockedScreen. The holder is remembered, but no SaveableStateProvider runs.
     - reset() gives a new stack and bumps gen, so no draft passes into the next pairing.
  4. Create after a cut-off start: fixed.
     - busy, unknown and note are saveable.
     - A restored busy becomes unknown with LAUNCH_UNKNOWN. This covers the relock path too, since the holder saves Create on disposal.
  5. Decision card keys in reach: fixed.
     - The card always uses CodeBlock (ui/AgentScreen.kt:366).
     - Only the body scrolls, within a third of the screen. CodeBlock no longer scrolls vertically, and it has no other caller.
     - Reload, the view-only line, the refusal, Deny and Approve sit outside the body.
  6. Alerts hint: fixed (ui/SettingsScreen.kt:206).
  7. Summary outcome: fixed.
     - The outcome and latest.reply are the last assistant text after the last user item.
     - A message from another sender still starts a turn.
  8. TalkBack check box: fixed (toggleable with value = o.checked == true).

  No regression rises to a finding. One note, not for the fix list: if a notification arrives during a start that ends unknown, the stack is replaced as soon as busy clears. The unknown note then shows only when Create is next opened, because
  its saved state stays under the key create. Likelihood 1.

  END ROUND 3
