You are ink-redesign-impl. This turn fixes what the user and your phone test found, then rechecks those screens on the phone.

Repo: /Users/zeus/code/herdr-remote, branch design/19-ink, HEAD 5be9839. The task folder .agents/tasks/ink-redesign/ has uncommitted changes: leave them alone.

Apply exactly these eight items, one commit each, in this order. Nothing else.

S. The working spinner (reported by the user: "in progress circles are static and not spinning").
- Where: StatePill (ui/theme/InkComponents.kt:125-132) and the Agents fold heading (ui/ListScreens.kt:602) draw stateIcon("working") as a still icon. Only the transcript's working row (ui/AgentScreen.kt:781) and PairScreen use the turning Spinner (InkComponents.kt:1127).
- Why: in Pane, working agents moved on every screen. This is a lost behaviour.
- Fix: wherever the working state's icon shows (pills, rows, fold headings, Home and Spaces), draw it with Spinner, in the same colour and size. It still stands still when animations are off.

P1. The skill list hides the composer (your defect 1). With the keyboard open, tapping "/" lists every skill and pushes the composer under the keyboard (shot 22-skills). Fix: cap the skill list's height so it scrolls inside the cap, and the composer stays visible above the keyboard.

P2. The question header looks like a title (your defect 3). The Mac's tab line ("Ask Colour ✔ Sizes Submit") shows in the large heading style above the question (27-question-sheet). Fix: in the question sheet, the last paragraph of p.question is the heading; any lines before it show in the small muted style.

P3. An interrupt shows as your message (your defect 4). In Summary, "[Request interrupted by user for tool use]" shows as the latest message from "You" (25-deny-summary). Fix: in summarize(), a user text that starts with "[Request interrupted" does not count as a message to the agent. Add a SummaryTest case.

P4. Long Create forms (your defect 5). Create lists every space or recent folder as a row, so the Create button is far down. The Ink design uses one dropdown select for "Space" and "Recent folder" (design/ink.html create(), around line 3196). Fix: one dropdown field for the space or the folder, as in the design. Keep every launch guard and the rule that Create stays off until a space or folder is chosen.

P5. Raw markdown in Summary (your defect 6). The latest reply shows **Colour:** and a table shows raw pipes (32-question-summary, 36-idle-summary). Fix: draw Summary's outcome and the latest exchange through markdown(); a table may show as its cells' plain text or as the table view.

P6. Raw JSON in Summary's activity (your defect 7). Fix: the activity line shows the tool name and one short field from the call's input (description, command, file_path or pattern, in that order), else the raw text cut to one line. Pure, with a SummaryTest case.

P7. The wording after a decision (your defect 8). Texts.result("applied") (ui/AgentViewModel.kt:158) says "Done. The agent continues." for a Deny too. Fix: the note names the action: Approve "Approved. The agent continues.", Deny "Denied.", an answer "Answer sent." Update TextsTest.

Rules: fix(app): ... messages, no attribution lines. Stage only the changed files, by path; never git add -A, git add . or git commit -a; run scripts/format.sh on the files first. Never push, never create or switch branches, never commit anything in .agents/. Before each commit, run the item's check and the three checks from AGENTS.md. Update docs/design.md only where it describes behaviour an item changes. Never open env, credential or key files.

Then recheck on the phone, with the same rules as your phone test: adb -s RZGL51LVVDL at /opt/homebrew/share/android-commandlinetools/platform-tools/adb; build and install the debug APK with adb install -r (never uninstall, never force-stop); the app may ask for the user's fingerprint after the install: if it shows the lock screen, wait up to 3 minutes for the user, then report blocked; save and restore night mode yes, font scale 0.9 and stay_on_while_plugged_in 0 in a cleanup trap; never lock, reboot or power off the phone, stop the daemon, tap Forget, pair, or act on any agent or terminal you did not start. Use probe agents in /private/var/folders/t4/c_98fx1d1z3_z4nxc5xnf3t40000gn/T/council.HNo5MlKakg/probe (docs/testing.md), removed after use. Screenshots go to /private/var/folders/t4/c_98fx1d1z3_z4nxc5xnf3t40000gn/T/council.HNo5MlKakg/shots2. Recheck: a working probe's spinner turning on Home, Agents and its agent screen (two shots a second apart, or a short screenrecord); P1 to P7 on their screens.

The report: your final reply opens with a line that contains only the words IMPLEMENT ink-redesign-impl phone-fix, and closes with a line that contains only the words END IMPLEMENT phone-fix. Between them: per item, done or not, files, check and result, commit hash; then the phone recheck per item, pass or fail, with shot names; then cleanup (values restored, probes gone); then the final HEAD. At most 500 words.
