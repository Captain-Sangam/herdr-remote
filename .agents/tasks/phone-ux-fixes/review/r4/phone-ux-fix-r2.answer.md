⏺ ROUND 4 phone-ux-fix-r2

  A: fixed.
  - textField now counts the multi-select field only when parseQuestion set Checked to true on that option (daemon/actions.go:342-344).
  - parseQuestion sets Checked only in a real multi-select (daemon/actions.go:303-314).
  - So a single choice with the literal label [✔] Type something else gives no input through this branch.
  - The single-choice branch still needs an exact placeholder label, the cursor and the hint (daemon/actions.go:339).
  - The targeted question tests pass (go test -run 'TestQuestionOptions|TestTextAnswer|TestTextFieldInAMultiSelect|TestPromptActionableOnClaude2Screens').

  B: fixed.
  - action() throws UnreachableException only after every endpoint failed with no request sent. A failure after the send is rethrown as the plain IOException (android/app/src/main/java/dev/herdrremote/net/Api.kt:228-233).
  - The launch sheet now treats that exception as known: unknown stays false and Start stays on (ui/ListScreens.kt:390-391).
  - The note is "The Mac is not reachable." (ui/AgentViewModel.kt:194).
  - A failure after the send still sets unknown and shows the Herdr text (ui/ListScreens.kt:394).

  No regressions found.

  END ROUND 4
