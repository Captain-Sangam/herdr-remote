• ROUND 1 phone-ux-fix-r1

  Android paths follow .agents/tasks/phone-ux-fixes/plan.md:17. L and S denote likelihood and severity out of 10.

  1. phone-ux-fix-r1-1 — requirement miss, new. daemon/actions.go:325-332,397-402,625. A Mac draft reading ❯ 4. Type something different passes the prefix check. A question description containing enter to submit also satisfies the hint check. Even invalid numbering can leave input true.
     L3 — uncommon wording. S9 — forced paste into an unverified field.
     Fix by requiring exact placeholders, valid option structure and the actual footer.

  2. phone-ux-fix-r1-2 — implementation defect, new. ui/AgentScreen.kt:162-164,333,399, ui/AgentViewModel.kt:291,310-313. Refresh replaces question A with B while both accept text. The remembered answer survives, and Send uses B’s current hash. A tap racing recomposition can likewise answer a question the user never saw.
     L4 — concurrent Mac changes or reloads. S9 — wrong answer submitted.
     Fix by binding callbacks and draft state to the rendered prompt hash.

  3. phone-ux-fix-r1-3 — implementation defect, new. daemon/actions.go:232-254,339-345, docs/interfaces.md:125. Two questions ending with the same standalone ☐ Confirm line and identical options produce identical blocks despite different preceding instructions. Switching between them preserves turn and status message.
     L2 — repeated checklist layouts. S8 — stale answer accepted.
     Fix by identifying the actual dialog header structurally.

  4. phone-ux-fix-r1-4 — implementation defect, new. daemon/actions.go:305-316, ui/AgentScreen.kt:323. A single-choice option [API] Migrate becomes an unchecked box with Next. Tapping it selects immediately.
     L4 — bracketed category labels. S7 — unintended submission.
     Fix by recognizing only verified checkbox glyphs and multi-select layouts.

  5. phone-ux-fix-r1-5 — implementation defect, new. ui/ListScreens.kt:292,307,368-385, daemon/launch.go:165-174. Dismiss during a slow launch. The sheet’s coroutine and result disappear while creation continues. Reopening generates another ID.
     L5 — slow responses invite dismissal. S7 — duplicate agents executing the same task.
     Fix by retaining pending launches and outcomes outside the sheet.

  6. phone-ux-fix-r1-6 — implementation defect, new. ui/AgentScreen.kt:153-154,182-184, ui/AgentViewModel.kt:192-194. An uncertain answer leaving a tall question open places its warning behind the modal.
     L4 — interrupted sends or concurrent input. S6 — user acts again without seeing uncertainty.
     Fix by displaying action warnings inside the sheet.

  7. phone-ux-fix-r1-7 — requirement miss, new. ui/AgentScreen.kt:480-485, ui/AgentViewModel.kt:54-66. With 750 ms fetches, idle polls start at 0, 1.75, 4.5 and 10.25 seconds. A reply written at six seconds misses the ten-second target.
     L5 — slower links. S5 — delayed final reply.
     Fix by scheduling against elapsed time and coalescing overdue polls.

  8. phone-ux-fix-r1-8 — requirement miss, new. ui/ListScreens.kt:154-166,241-247,289,381. New-space success has an empty callback. If its agent-set-triggered fetch fails, unchanged membership leaves the space invisible.
     L4 — transient listing failures. S5 — stale navigation.
     Fix by refreshing both screens on success and retrying failed reads.

  9. phone-ux-fix-r1-9 — implementation defect, new. ui/AgentScreen.kt:403, ui/ListScreens.kt:353. Both truncate UTF-16 units. A valid 2,001-emoji message loses its last emoji.
     L3 — long pasted Unicode. S5 — silently changed instructions.
     Fix by validating code-point counts and showing overflow.

  10. phone-ux-fix-r1-10 — implementation defect, new. daemon/actions.go:398-411, d27db05:net/Models.kt:81-82, watch/WatchService.kt:312. Old Android treats actionable empty-option fields as permissions. The daemon rejects those buttons (daemon/actions.go:539).
     L7 — daemon installed before app. S4 — misleading approvals.
     Fix by negotiating input support and returning view-only fields to older clients.

  ### Completeness

  • Step 1 partial — finding 7, mutex and turn reload ui/AgentViewModel.kt:79,108,242, TranscriptLoaderTest.kt:33.
  • Step 2 delivered — daemon/transcript.go:473, daemon/transcript_test.go:234, ui/AgentScreen.kt:727, ADR 0029:16.
  • Step 3 delivered — ui/UsageState.kt:50,63, UsageStateTest.kt:72, docs/product.md:155, design/usage.html:592.
  • Step 4 delivered — docs/interfaces.md:145-169.
  • Step 4b partial — findings 3–4, daemon/actions_test.go:244.
  • Step 5 partial — findings 1, 4, daemon/actions.go:493-648, ADR 0030:20.
  • Step 6 partial — findings 2, 6, 9–10, ui/AgentScreen.kt:171-182.
  • Step 7 delivered — daemon/launch.go:84-175, daemon/run.go:138, daemon/launch_test.go:101.
  • Step 8 partial — findings 5, 8–9, ui/ListScreens.kt:365.
  • Step 9 missing as agreed — plan.md:368.
  • Criteria 1, 6–7, 9 partial. 2–5, 8, 10–11 delivered by inspection above. Device verification outstanding.

  END ROUND 1
