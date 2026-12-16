⏺ ROUND 5 ink-redesign-r2

  Checked by reading the patch at a9102ca; I ran no tests or builds.

  - S: fixed. StateIcon turns the working icon in the pill, the fold heading and the space line.
    - Cost note, below the fix bar: Spinner reads angle in composition (ui/theme/InkComponents.kt:1156), so each spinner recomposes every frame. The list screens are plain scrolling columns, so off-screen rows animate too.
    - With a handful of working agents this is cheap. Likelihood 5, severity 2.
    - Fix if it shows on the phone: graphicsLayer { rotationZ = angle }, and skip the transition when animations are off.
  - P1: fixed.
    - The composer is an unweighted child of the screen column, so it is measured before the weighted content and always shows.
    - The skill list sits inside that weighted column and scrolls within what its heading leaves, at most a third of the screen.
    - With the keyboard open (adjustResize), the transcript shrinks first.
    - The list is off while blocked and under Summary.
  - P2: fixed. questionParts covers one paragraph and many.
  - P3: fixed. The interrupt line is also excluded from the original request.
  - P4: fixed. The launch block is untouched. Gate.locked, the UUID, the single request, unknown, the Start enabled rule and Back off while busy are all as before. The drop-down is off while busy.
    - Note, low: if the chosen space leaves the list, the field shows "Choose a space" while Start stays on, because space != null. The old radio rows had the same stale selection, and the daemon refuses a gone space.
  - P5: fixed. The outcome shows tables as tables. The exchange shows them as plain cells.
  - P6: fixed. A cut input and a call with no JSON fall back correctly.
  - P7: fixed. decisionNote returns null for an applied answer or text, as the old rule did. Both new notes map to NoteKind.Ok.

  No regression rises to a finding.

  END ROUND 5
