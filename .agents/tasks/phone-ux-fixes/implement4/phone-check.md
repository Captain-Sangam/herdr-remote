# Phone check, step 9 (2026-12-16)

- **Setup:**
  - Phone: SM-S942B (RZGL51LVVDL) on `adb` over USB, the app at `d971ffe`, unlocked by the user.
  - Daemon: at `d971ffe`.
  - Probe: Claude Code 2.1.346 in default permission mode (`probe-phone`, t211), in the council scratch folder.
  - Screenshots: `phone-shots/`.
- **Mac in use:** the user worked on the Mac during the check, so its idle time was often under 1 s. Each guarded tap waited for 11 s of idle.

| Check | Result | Evidence |
| ----- | ------ | -------- |
| Permission prompt (2.1.346): Approve and Deny show | Pass | Permission card with the block, Approve, Deny and Reload (`03-permission.png`). |
| Approve from the phone applies on the Mac | Pass | First taps refused: "Someone is using the Mac right now (idle 0 s)", as designed. At 12 s of idle, Approve gave "Done. The agent continues.", the status went to done, the turn 1 to 2, and `ok` was created (`04-approved.png`). |
| Criterion 1: final reply with no second send | Pass | Sent "Write a two line poem…" from the phone with the transcript open. The reply showed about 9 s later, when the Mac went to done (`11-final-reply.png`). |
| Criterion 3: long multi-line send shows clean | Pass | Five lines, 302 characters. The raw record held one framed `<pasted_content>` wrapper; the phone row shows the five lines with no tag (no `pasted_content` in the view tree) (`12-multiline.png`). |
| Criterion 4: `hc send` message shows its sender | Pass | Label "t201 phone-ux-fix-impl ›" (cut on screen), the body with no `<hc>` tags (`13-hc-from.png`). |
| Criterion 5: usage panel | Pass | "Current session · Resets in 4 h 47 min", "Current week · Resets in 2 d 12 h", Codex "Current week · Resets in 2 d 22 h", no clock time (`05-usage.png`). |
| Criterion 6: multi-select check boxes match the Mac, one tap toggles one box | Pass | The sheet showed four empty boxes, as on the Mac. A tap on Small ticked `[✔] Small` on the Mac and the phone box (`14-sheet-multi.png`, `15-multi-toggled.png`). Next ⇥ moved to the next question (`18-single.png`). |
| Criterion 6: single choice | Pass | A tap on "Green" answered "Which colour? → Green". Status done (`22-single-choice.png`). |
| Criterion 7: text answer in a single choice | Pass | "Type something else" opened the field on the Mac (`enter to submit`). The phone showed only "your answer" and ⏎ Send, with no options, Approve or Deny (`19-single-field.png`). "Teal" landed untagged, and the two-question dialog moved to the review screen. "Submit answers" from the phone gave "Sizes → Small", "Colour → Teal" (`20-review.png`, `21-submitted.png`). |
| Criterion 7: text answer in a multi-select | Pass | Ticking "Type something else" showed the boxes, Next, the text box and Send, with no Approve or Deny (`23-multi-field.png`). "Huge" filled `4. [✔] Huge`, and the cursor moved to Submit without submitting (`24-multi-filled.png`). The result was "uncertain", because the Mac was in use during the send (Rule 8). The dialog was ended on the Mac (one-question multi-select, as designed). |
| Criterion 8: sheet dismissed and opened again | Pass | Back closed the sheet and left "? Question waiting · open" (`16-sheet-dismissed.png`). A tap opened it again with the same state (`17-sheet-reopened.png`). |
| Criterion 9: new tab with Claude Code | Pass | "+ New tab" in herdr-remote with "Reply OK and do nothing else". The sheet closed on started, and the open space screen went from 7 to 8 agents. The Mac ran `claude -- "Reply OK…"`, done at turn 1 (`06-newtab-sheet.png`, `08-newtab-started.png`). |
| Criterion 9: new space from a recent folder | Pass | "+ New space", recent folder "Finance" (`/Users/zeus/code`). Space "code" was made with one agent (`claude -- …`, done at turn 1), and it showed on the open spaces screen ("11 spaces") (`09-newspace-sheet.png`, `10-newspace-started.png`). |
| Criterion 9: leading dash refused | Pass | First message `-x`: "A first message cannot start with -.". No tab was made, and Start stayed on (`07-leading-dash.png`). |

Observations (not failures):

- **New space sheet:** every recent entry with the chosen folder shows ● ("Bonk", "PhoneBox"…), because selection is by folder and many entries share `/Users/zeus/code`. Only the folder is sent, so it is cosmetic.
- **Check boxes:** they show their state on screen, but the view tree has no checked state: the row is clickable, not toggleable. TalkBack would not read "checked".
- **Mac-in-use guard:** while someone uses the Mac, every approval and answer waits. Messages and launches have no such guard.
- **Trust:** the Claude Code trust prompt for the council scratch probe folder was accepted on the Mac, and that choice is saved.

Clean-up: closed `probe-phone` (t211, hc kill and rm), the test tab "8" (t212, `tab.close`), and the test space "code" (t213, `space.close`). Removed the finished records t212 and t213, and the probe's `ok` file. Nothing else was touched. The app is back on `~/spaces`.
