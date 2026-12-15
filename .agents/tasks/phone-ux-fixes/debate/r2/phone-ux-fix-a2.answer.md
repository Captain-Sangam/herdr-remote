⏺ ROUND 2 phone-ux-fix-a2

  Position

  CONSENSUS: I agree with the draft's twelve decisions and concede all three challenges. The plan check finds six gaps in the steps; none changes a decision.

  - Challenge 1: conceded. I have no evidence for a 4 s bound, and my schedule misses changes made at the Mac.
  - Challenge 2: conceded. A key and a paste from one tap are two inputs, which SR-6 forbids (docs/product.md:166).
  - Challenge 3: conceded. My sample held only wrapped and agent-sent records, so the line rule was a guess. The fix does not depend on it.

  Reasoning

  Plan-check findings, most important first:

  1. Retry after a daemon restart (step 7, criterion 11). rebuild restores request ids only for the audit actions decision and message (daemon/actions.go:66). A new audit action for tab or space creation is skipped, so a retry after a restart makes a second tab. SR-6 names the restart case. The step's check tests only a retry in one
     process.
  2. Tab character (decision 4, step 5). cleanMessage keeps tabs (daemon/actions.go:587), and tab is the dialog's Next key (docs/interfaces.md:136). The step refuses a newline only. It must refuse or strip a tab too, and test it.
  3. Limit unit (decision 4). The draft says 4000 bytes. The code counts runes (daemon/actions.go:612).
  4. Criterion 2 has no check (step 1). The only test is the wait schedule. Nothing fails if the mutex goes. Add a view-model test with two overlapping refreshes.
  5. Loop restart (step 1). A loop that does not restart when working changes sleeps up to 5 s into a new turn. Key it on working; the mutex makes the cancel safe.
  6. Doc omissions (steps 5 and 6).
     - docs/architecture.md:71 says "exactly one key … from the approval code only". Step 5 does not list that file.
     - docs/architecture.md:326 describes the inline prompt card.
     - The "pick Chat about this" hint (ui/AgentScreen.kt:285-290) becomes wrong once the text key exists.

  Decision 7's Codex argument: I agree on the merits (docs/interfaces.md:190-191), but it contradicts the default the user approved ("no extra flags", brief.md:60). Section 7 should raise it as a question for the user, not as a non-blocking note.

  Outline

  - Step 1: key the loop on working; add the overlap test.
  - Step 5:
    - Refuse a tab; count runes.
    - Add docs/architecture.md to the docs.
    - Run the settle loop and the Rule 8 idle check after the forced send, as for a key (daemon/actions.go:559-576).
  - Step 6: remove the Chat hint when input exists.
  - Step 7: extend rebuild to the new audit action; add a restart-retry test.
  - Section 7: make --no-daemon a user question.

  The references I checked match the code: daemon/api.go:16, daemon/run.go:86-106, docs/architecture.md:327.

  Assumptions

  - A new Claude Code tab in a folder it does not trust yet may stop at a trust prompt and not show as an agent; not checked.
  - A 60 KiB reload each 5 s is about 43 MB an hour with no compression. I found no gzip in the daemon. The existing ponytail: note (ui/AgentScreen.kt:382-383) should name that ceiling.

  Confidence

  80

  END ROUND 2
