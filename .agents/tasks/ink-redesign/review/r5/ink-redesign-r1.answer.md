• ROUND 5 ink-redesign-r1

  S — Regression — ink-redesign-r1-13 · implementation defect · new
  ui/ListScreens.kt:418-440,476-491 ui/theme/InkComponents.kt:137,1146-1156
  Every working icon owns an infinite transition and reads its angle during composition. An expanded tree with 50 working agents animates even offscreen rows.
  Likelihood 5/10. Large working spaces or broad searches.
  Severity 4/10. Continuous unnecessary recomposition and battery consumption.
  Share the rotation clock, read it inside graphicsLayer, and compose visible rows lazily.

  P1 — Fixed. Skills consume constrained content height before the independently measured composer (ui/AgentScreen.kt:212,244-248,272,909-912).

  P2 — Fixed. ui/AgentScreen.kt:375-378,465-471.

  P3 — Fixed. ui/Summary.kt:60-61,103-116.

  P4 — Not fixed completely. A selected space disappearing during refresh leaves the dropdown showing “Choose a space” while Create remains enabled with the stale ID (ui/ListScreens.kt:743-759,793,810,827). A restored folder missing from recent
  folders has the same problem. Require membership in the current options. Gate, UUID, unknown-outcome lockout, busy Back and retry guards remain (ui/ListScreens.kt:674-688,706,795-827, net/Api.kt:229).

  P5 — Fixed. ui/Summary.kt:137-149,182-189,228.

  P6 — Not fixed completely. Codex’s shell {"cmd":"ls"} falls back to raw JSON because cmd is absent from the field list (daemon/transcript_test.go:312, daemon/transcript.go:638, ui/Summary.kt:64-80). Include cmd.

  P7 — Fixed. Applied decisions name the action, applied answers return null, and other results retain their wording (ui/AgentViewModel.kt:157-169,208-219,346, watch/WatchService.kt:235-236).

  END ROUND 5
