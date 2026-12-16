⏺ ROUND 3 phone-ux-fix-r2

  Checked against the diff b327ab3..f2098e4. The targeted question tests pass (go test -run 'TestQuestionOptions|TestTextAnswer|TestTextFieldInAMultiSelect|TestPromptActionableOnClaude2Screens'). I ran no app tests.

  1. Fixed.
     - textField reads enter to submit only from the last line.
     - The label must equal a placeholder.
     - It works from the parsed options, so a list with a gap gives no input (daemon/actions.go:326-348).
     - The options drop stays broad through afterOptions, so a wrapped hint still removes the digit keys (daemon/actions.go:350-359, :422-425).
  2. Fixed. SpacesScreen reloads on a reload counter, and the launch sheet raises it on started (android/app/src/main/java/dev/herdrremote/ui/ListScreens.kt:154-157, :169).
  3. Fixed. An open sheet passes every note into Approval, which draws it above the early returns. The column copy and the refusal copy are off while the sheet is open, so the note shows once (ui/AgentScreen.kt:158-163, :171, :189, :317-318).
  4. Fixed. A multi-select gives input only with the placeholder box ticked and the cursor on another numbered option. With the cursor on Submit, or on the field line itself, input is false (daemon/actions.go:338-347).
  5. Fixed.
     - The sheet cannot be dismissed while busy (ui/AgentScreen.kt:243-251, ui/ListScreens.kt:312).
     - started closes the sheet (ui/ListScreens.kt:395-398).
     - An unknown outcome keeps Start off and shows the Herdr text (ui/ListScreens.kt:391, :404; ui/AgentViewModel.kt:219-220).
     - A refusal from the daemon leaves Start on, which is right.
  6. Fixed. Each key, Approve, Deny and Send carries the PromptView that was drawn, and act no longer reads _prompt.value (ui/AgentScreen.kt:340-351, :371, :379; ui/AgentViewModel.kt:312, :328). The draft is keyed on the turn and the question text, so it survives a check box tap (ui/AgentScreen.kt:420).
  7. Fixed. A multi-select needs [ ]  or [✔]  on every option, apart from the old "Chat about this". checked is set only then (daemon/actions.go:303-314). The old fixtures still parse in the tests above.

  No regressions found.

  END ROUND 3
