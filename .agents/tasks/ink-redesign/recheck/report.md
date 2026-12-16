⏺ IMPLEMENT ink-redesign-impl recheck

  Phone RZGL51LVVDL, APK at 5056993. Shots are in shots2/.

  Items
  - S, spinner: pass, except Home (not shown). Each pair is two shots 255 to 277 ms apart, and the arc moved in each.
    - Agents fold heading: s-agents-a/b.
    - Spaces card and row: s-spaces-a/b.
    - Agent header pill and working row: s-agent-a/b.
    - Agents rows have no state icon, by design.
    - Home: herdr-remote's most urgent state was waiting and then done, so no space showed working (s-home-a/b). Home uses the same SpaceMeta as the Spaces card, which turned.
  - P1, skill list: pass. With the keyboard open, the list is capped and the composer stays above the keyboard (p1-skills-keyboard).
  - P2, question heading: pass. The tab line is small and muted, and only "Which colour?" is large (p2-question-sheet).
  - P3, interrupt line: pass. After the Deny, the latest exchange is the real request, not the interrupt line (p3-deny-summary).
  - P4, Create drop-downs: pass. "Choose a space" and "Choose a folder" drop-downs (p4-space-dropdown, p4-folder-dropdown). Create stays off until one is chosen and turns on after a pick (p4-space-picked). Nothing was started.
  - P5, markdown: pass. The outcome shows bold "Ready" and a table; the latest exchange shows bold and plain cells (p5-summary).
  - P6, activity line: pass. "Bash · Create the probe marker file" (p3-deny-summary).
  - P7, decision notes: pass.
    - Approve showed "Approved. The agent continues.", and ok2 was created (p7-approved).
    - Deny showed "Denied.", and no file was made (p7-denied).
    - The answered question showed no note (p7-answer-step2, p7-answer-done).

  New defect: square corners after a notification (severity 3). From one agent screen, opening another agent through the notification intent draws that screen with square corners. The segmented control, the composer's background and the send key
  lose their rounding (x-agent-to-agent, p1-skills-closed). Opening an agent from Home or a list keeps the corners (x-agent-again). Likely cause: the stack's state holder reuses the screen's layout, and the clips are lost.

  Mac in use: the daemon refused three answer taps with "Someone is using the Mac (idle 0 s)" while someone typed on the Mac. The fourth try landed. This is the existing guard.

  Test-script error: my retry check for Small was wrong, so it toggled Small several times and the sizes answer went in empty. This is not an app defect.

  Send taps: two sends, both on the first tap with the keyboard open.

  Cleanup
  - Night mode yes, font scale 0.9, stay_on_while_plugged_in 0. I read all three back after setting them.
  - All six probes (t21r, t21s, t21t, t21v, t21w, t21x) are killed and removed, and their tabs are gone.
  - The app is on Home and unlocked.
  - The probe folder still holds the ok and ok2 files.

  END IMPLEMENT recheck
