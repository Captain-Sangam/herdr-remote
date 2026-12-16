⏺ IMPLEMENT ink-redesign-impl phone-fix3

  Both items are done, one commit each. Before each commit, the three checks passed: daemon tests, app tests and build, and the format check.

  1. Spinner cost: done. File: ui/theme/InkComponents.kt. Commit: 6b53cca.
     - The spinner now reads its angle only when it draws, through graphicsLayer { rotationZ = angle.value }, so it no longer recomposes each frame.
     - With animations off it draws the still icon and starts no infinite transition.
     - The 900 ms turn, colour and size are unchanged.
  2. Codex shell steps: done. Files: ui/Summary.kt, SummaryTest.kt, docs/design.md. Commit: 5056993.
     - "cmd" is accepted after "command".
     - A field that holds an array of strings is joined with spaces.
     - The new SummaryTest case covers {"cmd":"ls"}, a cmd array, and command taking priority over cmd. SummaryTest passes 13/13.

  Nothing was pushed, and .agents/ was not touched.

  END IMPLEMENT phone-fix3
