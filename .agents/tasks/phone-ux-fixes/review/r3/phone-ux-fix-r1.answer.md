• ROUND 3 phone-ux-fix-r1

  1. Not fixed. daemon/actions.go:305-313,342-347,421. A single-choice screen containing ❯ 1. Red, 2. [✔] Type something else, 3. Type something else and enter to select · esc to cancel still gets input: true. The parser correctly identifies a single choice, but textField independently interprets the second label as a ticked box.
     Require o.Checked != nil && *o.Checked for the multi-select branch.

  2. Fixed. Successful creation increments the reload counter observed by the spaces effect (ui/ListScreens.kt:154-169,394-396).

  3. Fixed. The sheet owns the note and renders it before both early returns (ui/AgentScreen.kt:160-171,189,318-334).

  4. Fixed. A cursor on another numbered option is required. Tests cover Submit, Next and the field itself (daemon/actions.go:342-347, daemon/actions_test.go:973-976).

  5. Regression — phone-ux-fix-r1-11. ui/ListScreens.kt:388-392,404, net/Api.kt:228-233. When every endpoint fails before transmission, UnreachableException becomes an unknown outcome and disables Start despite no request reaching the daemon. L4 — temporary network loss. S3 — unnecessary Mac verification and reopening the sheet.
     Implementation defect, new. Handle UnreachableException as a retryable connection failure.

  6. Fixed. Callbacks carry the drawn prompt, and draft state uses turn and question (ui/AgentScreen.kt:341-351,371-379,420, ui/AgentViewModel.kt:152,328).

  7. Fixed. Recognized glyphs and consistent boxing are required, preserving the old Chat action (daemon/actions.go:303-321, daemon/actions_test.go:985-1009).

  END ROUND 3
