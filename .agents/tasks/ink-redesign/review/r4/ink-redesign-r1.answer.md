• ROUND 4 ink-redesign-r1

  A — Fixed. Notifications wait until Create leaves the stack. Both Back and successful launch remove its saved state before opening the pending agent (ui/App.kt:136-137,234-247,317-318).

  B — Regression — ink-redesign-r1-12 · implementation defect · new
  ui/AgentScreen.kt:302-342,364-368,424-443 ui/theme/InkComponents.kt:155,194,441-451,636,1185 ui/theme/InkTheme.kt:207,216

  Evidence: With 320 dp usable landscape height and a refusal, the header and segments require 128 dp. Card padding requires 36 dp, title 48 dp, refusal 40 dp, action row 54 dp and gaps 24 dp. Together they require 330 dp before the weighted
  body. Its height collapses to zero while Approve remains enabled.

  Likelihood 3/10. Short landscape windows after a refused approval, especially at larger font scales.

  Severity 8/10. The user can approve without seeing the command or turn.

  Proposed fix: Put the refusal and expandable title inside the scrollable body. Reserve a minimum readable body height and use a full-screen scrollable decision layout when the available height cannot accommodate both body and actions.

  END ROUND 4
