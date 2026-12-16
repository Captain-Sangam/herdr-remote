⏺ IMPLEMENT ink-redesign-impl phone2

  All shots are in /private/var/folders/t4/c_98fx1d1z3_z4nxc5xnf3t40000gn/T/council.HNo5MlKakg/shots/.

  Tests
  1. Lists: pass.
     - Home, the drawer (Back closes it), Spaces (close a space, search "gesture"), space detail, and Agents with folds and a star.
     - Back went Space → Spaces → Home, and Agents → Home.
     - The star moved the probe first, and the preferences hold favorites: ['t21k'].
     - Shots: 01-home-dark to 09-agents-star.
  2. Usage: pass. Open, Refresh, and the Codex fold. Shots: 10-usage-dark, 11-usage-refresh-fold.
  3. Create: pass.
     - The New tab and New space forms show.
     - New tab → herdr-remote → Claude Code, no message: the app went back to Home. hc showed the new terminal t21n in herdr-remote, and Agents listed it.
     - Shots: 12-create-tab-dark to 17-new-tab-on-phone.
  4. Agent screens: pass, with defects.
     - Approve: the ok file appeared. Deny: no file, and the agent went idle.
     - Question: Green, then Small and Large. The check boxes report checked=true, and the agent answered "Green, Small and Large".
     - Idle probe: the message brought back a real table.
     - Transcript, Live, Summary and the "/" list work.
     - Shots: 18-approve-card-dark to 37-idle-live.
  5. Notification while the app runs: pass.
     - From Settings, the intent opened the probe, and Back went to Home.
     - With Create open, the agent waited and opened after Back.
     - Shots: 38-settings-before-intent, 39-intent-opened, 40-intent-back-home.
  6. Recreation: pass. After switching dark mode off and on, the same screen and the draft were still there. Shots: 41-recreate-light, 42-recreate-dark.
  7. Looks: pass.
     - Home, Spaces, Agents, Settings, Usage, Create, the decision card and Summary, in dark and light, at font scale 0.9 and 1.3. Deny and Approve stay in reach at 1.3.
     - Shots: 7-{dark,light}-{0.9,1.3}-{home,spaces,agents,settings,usage,create,card,summary}.
     - Heads-up notifications from other apps spoiled two shots, and I retook them. No other app came to the front.
  8. Cleanup: pass. Shot: 43-final-home.

  Defects
  1. Skill list hides the composer (severity 5). Agent screen, keyboard open: I tapped "/". The full skill list pushed the composer under the keyboard (22-skills). Expected: the composer stays visible. It shows again once a filter is typed
     (23-skills-filter).
  2. Send tap lost once (severity 4). Agent screen: I typed a message and tapped Send with the keyboard open. Nothing was sent, and a second tap sent it (34-idle-draft). Expected: one tap sends. I did not retry it.
  3. Question header looks like a title (severity 3). Question sheet: the Mac's tab line "Ask Colour ✔ Sizes Submit" shows as a large heading above the question (27-question-sheet, 29-question-checked). Expected: only the question as a heading.
  4. Interrupt shown as your message (severity 3). Summary after a Deny: "[Request interrupted by user for tool use]" shows as a message from "You" (25-deny-summary). Expected: it is not shown as your message.
  5. Long Create forms (severity 3). Create lists 10 spaces or about 20 recent folders as rows, so Create is far down (12-create-tab-dark, 13-create-space-dark). Expected: Create in easy reach.
  6. Raw markdown in Summary (severity 2). The latest reply shows **Colour:** (32-question-summary), and an outcome table shows raw pipes (36-idle-summary). Expected: formatted text.
  7. Raw JSON in Summary activity (severity 2). The activity row shows the tool call as raw JSON (32-question-summary, 7-*-summary). Expected: a short step line.
  8. Wrong wording after Deny (severity 2). The note says "Done. The agent continues." (24-deny-done). Expected: wording for a denial. This text predates Ink.
  9. Filtered count in search (severity 2). Spaces search: a 2-agent space shows "1 agent" (05-spaces-search). Expected: the space's real count.
  10. One Back ignored (severity 2). Usage: after Refresh, one Back press did nothing. Expected: Home. It did not happen again in 4 tries.
  11. Small looks issues (severity 1).
      - The "/" in the composer key sits off-centre (21-approve-done).
      - At font scale 1.3 the agent subtitle cuts the kind with "…" (7-*-1.3-card).
      - The drawer scrim cannot be seen in dark mode (02-drawer-dark).

  Not testable here: the offline banner with Retry, alerts on the lock screen, the relock after 5 minutes, and TalkBack. For TalkBack, only the check box state was read, through uiautomator.

  Cleanup
  - Settings: night mode yes, font scale 0.9, stay_on_while_plugged_in 0. I read all three back after setting them.
  - Probes: hr-probe-approve (t21h), hr-probe-deny (t21j), hr-probe-question (t21k), hr-probe-idle (t21m) and hr-probe-card (t21p) are killed and removed with hc kill and hc rm. Their tabs are gone, and hc ls lists no hr-probe terminal.
  - Test 3 tab: the Claude Code tab t21n is killed and removed, and its tab is gone.
  - Star: removed, and no favourites remain.
  - App: on Home and unlocked.
  - Probe folder: still holds the ok file.
  - One extra Back at Home closed the activity once. The app reopened unlocked, inside the 5 minutes.

  END IMPLEMENT phone2
