⏺ IMPLEMENT phone-ux-fix-impl implement

  Step 1: done (e441056). The transcript reload loop now keeps running after a turn ends. One lock stops a late, older page from replacing a newer one.
  - Check: the app tests and build pass. The new overlap test fails when the lock is removed, as the plan requires. Daemon tests and the format check pass.
  - Files: ui/AgentViewModel.kt, ui/AgentScreen.kt, test/.../TranscriptLoaderTest.kt, docs/architecture.md.

  Step 2: done (f4a2afe). The daemon removes a framed paste wrapper, and a whole <hc from="X"> message shows as "X ›" in the app. ADR 0029 is new, and ADR 0028 is amended.
  - Check: TestTranscriptPasteAndAgentMessages covers every case the step names. All daemon tests, the app build and the format check pass.
  - Files: daemon/transcript.go, daemon/transcript_test.go, net/Models.kt, ui/AgentScreen.kt, docs/adr/0028, docs/adr/0029, docs/README.md, api.md, interfaces.md, architecture.md.

  Step 3: done (89596ba). The usage panel says "Current session" and "Current week", and shows "Resets in 2 h 14 min" with no clock time.
  - Check: the new unit tests in UsageStateTest pass (14 min, 2 h 14 min, 3 d 4 h, a past time), and all other checks pass.
  - Files: ui/UsageState.kt, ui/UsagePanel.kt, UsageStateTest.kt, docs/product.md, docs/design.md, design/usage.html.

  Step 4: done, and it hit a stop condition (4d0fa12). The probe facts are in docs/interfaces.md.
  - Stop condition: a forced paste with Enter submits a single-choice answer from the plain question screen, with no digit pressed first. The plan's "For the implementer" block says to stop when a
    forced paste can submit on a screen other than the text field.
  - No stable marker in a multi-select: the "Type something else" digit only ticks a box, and no text-field screen appears.
  - Drift outside the plan: Claude Code is now 2.1.346, not the 2.1.295 in the docs.
    - Questions now start with an Ask · … header, the hint says esc to cancel in lowercase, and "Chat about this" is gone.
    - Permission prompts also end with a lowercase esc to cancel.
    - So the daemon's prompt checks in daemon/actions.go match no prompt today. Every question and permission prompt is view-only on the phone. It fails safe, but it was already broken before this
      task.
  - I closed both probe agents and their tabs. No file was written.

  Steps 5–9: not started (blocked). Steps 5 and 6 depend on the question parser, which no longer matches the screen, and no decision covers new markers. Steps 7 and 8 don't depend on questions, but
  the plan says to stop and report.

  Deviations and assumptions
  - The phone checks for steps 1–3 did not run, because no phone is attached to adb (no USB or wireless device). I installed the daemon with scripts/install.sh, and it is running. The app is built but
    not installed.
  - I read the reload times "1 s, 3 s, 8 s, 18 s" as times from the end of work, so the waits are 1, 2, 5 and 10 s, then 30 s.
  - An <hc from> message that holds a second <hc from= or </hc> stays raw.
  - A past reset shows "Scheduled reset passed", and a stale reading shows "Scheduled reset in …". Minutes round up.
  - I did not touch any other uncommitted work. From the task folder I committed only plan.md.

  Left for the plan owner
  - Choose new question and permission markers for Claude Code 2.1.346. Approvals from the phone don't work until then.
  - Decide whether a safe text answer is possible. One option: the guard also requires the cursor on the "Type something else" line and enter to submit in the hint.
  - Then resume with steps 7 and 8, then 5, 6 and 9. Run the phone checks for steps 1–3 with the phone on adb.

  Final commit: 87eec53 (as-built note). Nothing pushed.

  STATUS: blocked at step 5

  END IMPLEMENT implement
