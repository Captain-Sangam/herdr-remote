• ROUND 2 phone-ux-fix-r1

  ### Fix list

  • F1 — Amend. Accept L2 S5. Match the actual option and footer. Include old multi-select’s unpunctuated Type something (daemon/testdata/screen-claude-multi.txt:13). Otherwise exact matching excludes that layout.
  • F2 — Amend. Require positive evidence of the cursor on a numbered option. Excluding Submit alone misses Next (daemon/testdata/screen-claude2-multi-two.txt:14). The proposed hint excludes old layouts, appropriately failing closed pending verification. Submission from Submit remains unproven (docs/interfaces.md:156,166).
  • F3 — Accept. ui/AgentViewModel.kt:291,310-311. Binding rendered identity closes the race. Hash-keyed drafts disappear after checkbox changes (daemon/actions.go:339-345), a safe tradeoff.
  • F4 — Amend. Render warnings before the loading and view-only returns (ui/AgentScreen.kt:302-317). Otherwise a failed refresh can still hide the outcome.
  • F5 — Amend. Disable swipe, Back and scrim dismissal while busy. Rotation or leaving composition still loses the result (ui/ListScreens.kt:292,368). Retain launch state outside the sheet. Accept L3 S5.
  • F6 — Amend. Exact glyphs improve parsing, but a single-choice label [ ] Optional still produces Next (daemon/actions.go:306-316). Confirm multi-select structure too.

  ### Known issues

  • r1-7 — Amend to requirement miss. Accept low frequency. Fetch duration accumulates (ui/AgentScreen.kt:484-485), contradicting the elapsed schedule and ten-second criterion (plan.md:96,287).
  • r1-8 — Amend to requirement miss. Successful space creation lacks the expressly promised reload (plan.md:209, ui/ListScreens.kt:154,166,289).
  • r1-9 — Accept. UTF-16 truncation remains (ui/AgentScreen.kt:403, ui/ListScreens.kt:353).
  • r1-10 — Accept. Server rejection limits impact (daemon/actions.go:539).
  • r2-4 — Accept. Conservative uncertainty follows ADR 0031:24 (daemon/launch.go:169).
  • r2-5 — Accept. Cancellation reaches the generic error handler (ui/AgentViewModel.kt:83-85).
  • r2-6 — Accept. Old evidence establishes field entry only (docs/interfaces.md:139,145).

  ### Dismissal

  r1-3 — Amend to known issue, L1 S7. Visibly different instructions preceding a shared ☐ Confirm line disappear from the extracted block (daemon/actions.go:232-254). The hash consequently omits them. The defect predates this change.

  ### Completeness

  Steps 1 and 8 are partial for the requirement misses above. Criteria 1 and 9 remain partial. Accept the remaining verdicts subject to F1–F6 and pending device verification.

  END ROUND 2
