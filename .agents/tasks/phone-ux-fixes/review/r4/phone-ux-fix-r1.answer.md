• ROUND 4 phone-ux-fix-r1

  A. Fixed. daemon/actions.go:305-314,342-348 requires a parsed, ticked checkbox. A literal [✔] Type something else in a single-choice list cannot enable input. Regression coverage added at daemon/actions_test.go:977-978.

  B. Fixed. ui/ListScreens.kt:389-395,406 excludes UnreachableException from unknown outcomes and re-enables Start. ui/AgentViewModel.kt:194 supplies the correct message. Other non-daemon failures retain the unknown-outcome protection.

  END ROUND 4
