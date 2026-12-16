⏺ ROUND 4 ink-redesign-r2

  Checked by reading the fix patch at 5be9839; I ran no tests or builds.

  A: fixed.
  - openPending(pending, stack) returns null while Screen.Create is the top screen (ui/App.kt, openPending).
  - The effect is keyed on model.pending and model.stack, so it runs again when Create leaves the stack.
  - Create leaves only through back, either the Back key or onStarted after a start. back removes the create saved state first, so no orphan draft or unknown note stays behind.
  - A start that runs is never cancelled by the notification, and an unknown outcome stays on screen until the user leaves.
  - model.creating and its effects are gone, and rememberSpaces still uses the viewModel import.

  B: fixed.
  - The card body has weight(1f, fill = false) before the cap and the scroll (ui/AgentScreen.kt:338-342).
  - The card is an unweighted child of the screen column, so its height is bounded. The title row, view-only line, refusal and Deny/Approve are measured first, and the body gets what is left, up to the cap.
  - The sheet path is unchanged, because the weight applies only when card is true.

  No regression found in either commit.

  END ROUND 4
