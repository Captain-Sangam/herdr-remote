⏺ IMPLEMENT ink-redesign-impl fix1

  I applied all eight findings, one commit each, in order. Findings 2, 3 and 4 could be separated cleanly. Before each commit, the three checks passed: daemon tests, app tests and build, and the format check.

  1. Done. ui/App.kt (new activity-scoped AppModel holding the spaces list), ui/ListScreens.kt, ListsTest.kt.
     - One spaces list per pairing, reset on pairing and on Forget.
     - It reloads on each visit, on a change of the agent set, and on state.connected. A failed load keeps the last list, and "not loaded yet" now shows apart from an empty answer.
     - Check: a new ListsTest case for the load rules passes (7/7).
  2. Done. MainActivity.kt (onNewIntent, pending), ui/App.kt, ui/ListScreens.kt, NavTest.kt, docs/design.md.
     - The address is stored and opens only after the unlock. It waits while Create runs a start.
     - The intent's address is read only when savedInstanceState is null, so a recreation does not reopen it.
     - Check: a new NavTest case for the pure rule openPending passes.
  3. Done. MainActivity.kt, ui/App.kt, NavTest.kt, docs/design.md.
     - The stack lives in AppModel.
     - The saved-state holder sits in setContent above the lock, inside key(model.gen) { rememberSaveableStateHolder() }. While locked, only LockedScreen is composed.
     - reset() clears the stack and the pending address, and raises gen.
     - Check: a new NavTest case for reset() passes (6/6).
  4. Done. ui/ListScreens.kt, docs/design.md.
     - busy, unknown and the note are saveable now.
     - A busy that comes back from saved state becomes an unknown outcome with the "may have started" note. A normal recomposition does not change a running start.
     - Check: the three checks. This logic is not pure, so it has no unit test.
  5. Done. ui/AgentScreen.kt, ui/theme/InkComponents.kt, docs/design.md.
     - The card always draws the block as code, in one body capped at 260 dp or a third of the screen.
     - Deny, Approve, the view-only line and a refusal sit under the body. Reload stays in the title.
     - CodeBlock now scrolls only sideways.
  6. Done. ui/SettingsScreen.kt. The hint now says that an expanded alert shows the command only while the phone is unlocked.
  7. Done. ui/Summary.kt, SummaryTest.kt, docs/design.md.
     - Only assistant text counts as a reply, and it must come after the last message to the agent (from you or another sender).
     - With no message, the outcome is the last assistant text. A turn with no reply yet has no outcome.
     - Check: SummaryTest passes 10/10.
  8. Done. ui/AgentScreen.kt. The check row is now toggleable(value = o.checked == true, enabled, Role.Checkbox), and the check box inside stays passive.

  Commits
  - 1: d350a59
  - 2: 70ad4f5
  - 3: a92c75e
  - 4: 52af1cb
  - 5: 38883b6
  - 6: d63cc50
  - 7: b141526
  - 8: 6227a74

  Final HEAD: 6227a74. Nothing was pushed, and .agents/ was not touched. No screen was checked on a device: the phone was off limits this turn.

  END IMPLEMENT fix1
