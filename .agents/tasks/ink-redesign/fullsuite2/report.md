⏺ IMPLEMENT ink-redesign-impl fullsuite2

  APK at 1f1d76f; shots are in shots4/. The phone stayed connected the whole time.

  Tests
  - Test 5, notification while the app runs: pass.
    - From Settings, the intent opened the idle probe, and Back went to Home (5a-settings, 5a-intent-opened).
    - Agent to agent: from the card probe, the intent opened the idle probe, and Back went to Home (5b-agent-a, 5b-agent-to-agent).
    - The segmented control, the composer and the send key are rounded after the switch (5b-send-key). The square-corner defect is fixed.
    - With Create open, the agent waited, then opened after Back (5c-create-waits, 5c-agent-after-back).
  - Test 6, recreation: pass. Switching dark mode off and on kept the screen and the draft (6-recreate-light, 6-recreate-dark). I cleared the draft afterwards and sent nothing.
  - Test 7, looks: pass.
    - Home, Spaces, Agents, the decision card, Summary, Usage, Create and Settings, in dark and light, at font scale 0.9 and 1.3: 7-{dark,light}-{0.9,1.3}-*.
    - Corners stay rounded, and Deny and Approve stay in reach at 1.3.
  - Spinner: pass on Spaces and the agent screen.
    - Agent screen: the pill and the working row turned between two shots 250 ms apart (s-agent-a/b).
    - Spaces: the space line and the probe's row turned, 260 ms apart (s-spaces-a/b).
    - Home: not possible. herdr-remote's most urgent state was "waiting", from the card and question probes.
  - AskUserQuestion activity line: pass. It no longer shows an option's description (q-summary-activity).
    - The answers were Green and Small, each read back. No "Mac in use" refusals came this run.
    - The call has no top-level description, command, cmd, file_path or pattern, so the line shows its first line, raw JSON. That is the specified fallback, but it reads poorly (severity 1).
  - Stale favourite t220: not removed. The preferences still hold ['t220']. That agent is gone, so the app has no row to unstar, and I did not edit the preferences.
    - Defect, known (severity 1): the app never drops the star of an agent that no longer exists. It is harmless, but the key grows over time.
  - Test 8, cleanup: pass.

  Defects: only the two severity-1 items above.

  Cleanup
  - Night mode yes, font scale 0.9, stay_on_while_plugged_in 0, read back after the restore.
  - All four probes (t224 card, t225 question, t226 idle, t227 sleep) are killed and removed, and their tabs are gone. hc ls lists no hr-probe terminal.
  - No test tab was made this run.
  - The app is on Home and unlocked.
  - The probe folder still holds the ok, ok2 and ok3 files.

  END IMPLEMENT fullsuite2
