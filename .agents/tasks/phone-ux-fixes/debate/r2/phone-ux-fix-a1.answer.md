• ROUND 2 phone-ux-fix-a1

  ## Position

  I concede the three endpoints and fresh folder equality. Tokens add no demonstrated safety here. Keep the reload loop, guarded toggles, two-action text entry and question sheet. Decision 7 is technically correct but needs an explicit exception to the approved brief. Decisions 4 and 9 need corrections.

  ## Reasoning

  Android paths below start at android/app/src/main/java/dev/herdrremote/.

  • Removing turn reloads leaves the Live header’s model stale until Transcript reopens (ui/AgentScreen.kt:106,124,160-167). Live itself remains independent. Accept that tradeoff. A mutex covering fetch through publication suffices for tail ordering. Rejecting shorter pages could discard legitimate source changes (ui/
    AgentViewModel.kt:161-182). Serialize pagination too, reading its cursor inside the lock (:186-203).

  • hc --skill:378-379 requires --no-daemon for containment. It also enables reliable transcript binding (docs/interfaces.md:176-191). The daemon’s bare environment applies to its CLI subprocess (daemon/run.go:94-102). The running core retains its login environment (hc --skill:254-266,277-281).

  • Decision 4 says bytes. Messages count Unicode code points and preserve tabs and newlines (daemon/actions.go:583-617). Specify code points and reject line breaks and tabs before cleaning.

  • Decision 9’s blank-line normalization changes typed whitespace. Require observed envelope framing, remove only framing newlines and preserve surrounding text. Test literal quoted pairs outside commands (docs/adr/0028-command-tags.md:18,38).

  ## Outline

  1. Step 1 needs overlapping-request, delayed-write, resume and Live-return tests. A schedule test cannot prove criterion 2.
  2. Step 4 must probe actual forced paste, including submission and changed-field behavior. Document the remaining dispatch race (docs/interfaces.md:35-37).
  3. Step 5 must update the fake, which ignores force and refuses every blocked send (daemon/fake_test.go:136-143,174-184). Update architecture and testing (docs/architecture.md:70, docs/testing.md:43).
  4. Step 6 must require permission kind for approvable. Otherwise an actionable empty-option field exposes notification approval buttons (net/Models.kt:81-82, watch/WatchService.kt:312).
  5. Step 7 must extend restart recovery beyond decisions/messages (daemon/actions.go:64-67). Test restart, timeout, both launchers and first-message delivery.
  6. Step 8 must refresh selected-space membership after agent registration (ui/ListScreens.kt:211-216).

  ## Assumptions

  The six-second target assumes timely file writes and successful requests.

  SR-6 is docs/product.md:165, not 166.

  ## Confidence

  94

  END ROUND 2
