⏺ IMPLEMENT ink-redesign-impl phone-fix2

  Done: a landed answer shows no note again, as before P7.

  - Code: a new Texts.decisionNote() returns no note for an applied answer or text answer. The question's next screen is the feedback, as before P7.
  - Kept: Approve says "Approved. The agent continues." and Deny says "Denied.", in the app and in the notification. The notification still uses Texts.result() with the decision.
  - Removed: "Answer sent." is gone. Nothing else used it.
  - Files: ui/AgentViewModel.kt, TextsTest.kt, docs/design.md.
  - Checks: daemon tests, app tests and build, and the format check all pass.
    - TextsTest passes 12/12, with new cases for the answer and text answer (no note) and an answer that did not land.
  - Commit: a9102ca. Nothing was pushed, and .agents/ was not touched.

  END IMPLEMENT phone-fix2
