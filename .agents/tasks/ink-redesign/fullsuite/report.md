⏺ IMPLEMENT ink-redesign-impl fullsuite

  APK at 5056993; shots are in shots3/. The USB link dropped during test 4's spinner check and did not come back within two minutes, so tests 5 to 7 did not run.

  Tests
  1. Lists: pass.
     - Home, the drawer (Back closes it), Spaces (toggle a space, search "hr-probe"), space detail, and Agents with folds.
     - The star moved the question probe first and is saved as favorites: ['t220'].
     - Back went Space → Spaces → Home, and Agents → Home.
     - Shots: 01–08.
  2. Usage: pass. Open and Refresh. Shots: 10, 11.
  3. Create: pass.
     - The folder and space drop-downs show (13, 15). Create is off until a pick and on after it (16).
     - New tab → herdr-remote → Claude Code started terminal t222 in herdr-remote. The phone listed it ("11" in Idle, 17), and I removed it with hc kill and hc rm.
  4. Agent screens: pass.
     - Approve: "Approved. The agent continues.", and ok3 was created (18–22).
     - Deny: "Denied.", and no file was made (24–27).
     - Question: Green, then Small, read back as checked. The agent answered "Green and Small", and no note showed (28–34).
     - Table probe: the table shows (35–37b).
     - Skill list (23, 37b).
  5. Notification while the app runs: not run. adb lost the phone.
  6. Recreation: not run.
  7. Looks: not run.
  8. Cleanup: partial. See below.

  Fixed items
  - Spinner: partly checked.
    - Agents fold heading: pass. Two shots 256 ms apart, and the arc moved (s-agents-a/b).
    - Agent screen and Spaces: not run, because the link dropped during that check.
    - Home: not possible. herdr-remote's most urgent state was waiting, then done.
  - Skill list with the keyboard open: pass. The composer and Send stay visible (23).
  - Question heading: pass. Only "Which colour?" is large (28).
  - Summary after a Deny: pass. The latest exchange is the real request (26).
  - Create drop-downs: pass (13, 15, 16).
  - Summary markdown: pass. The outcome shows the table view, and the latest exchange shows plain cells (36).
  - Activity line: pass, with one new defect below. Examples: "Bash · Create the probe marker file" (22), "Bash · Create an empty probe file" (26).
  - Decision notes: pass (21, 25, 32).
  - Square corners after an agent-to-agent switch: not seen. I did no agent-to-agent switch before the link dropped.

  Defects
  - New, activity line (severity 2). For AskUserQuestion it reads "AskUserQuestion · Red" (33). It takes the first nested description, which is an option's, not the call's own field.
  - Earlier defect still open, filtered count (severity 2). A Spaces search shows the filtered count for a space ("4 agents" during the search, 05).

  Send taps: one send, on the first tap.

  Mac in use: no refusals this run.

  Cleanup
  - Probes: all five (t21y, t21z, t220, t221, t223) are killed and removed, and hc ls lists none.
  - Test tab: t222 is removed.
  - Not restored, phone disconnected:
    - stay_on_while_plugged_in is still 7. I set it at the start, and it should go back to 0.
    - The star on the removed probe t220 stays in the app's favourites. It is harmless, and I can remove it when the phone is back.
  - Unchanged: night mode yes and font scale 0.9. Tests 6 and 7 never ran.
  - App: last seen unlocked, on the sleep probe's agent screen.

  END IMPLEMENT fullsuite
