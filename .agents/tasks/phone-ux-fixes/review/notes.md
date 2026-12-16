# Review notes: phone-ux-fixes

## From the user

No notes were given with `/council review`.

## Settled deviations (do not report these as misses)

The plan file has dated sections after section 9 that amend it. They win where they differ from sections 3 to 8.

- **Decisions before implementation:** Codex tabs start with `["codex", "--no-daemon"]`.
- **Decisions before resuming:** Claude Code 2.1.346 changed its screens (`Ask · …` header, lowercase `esc to cancel`, "Type something else", no "Chat about this"). New step 4b matches the old and new screens. The text-answer markers changed: single choice needs the cursor on "Type something else" and `enter to submit` in the hint; multi-select needs the box `[✔] Type something else` ticked with its label not yet replaced. The old stop condition about a paste that can submit on another screen is replaced by these markers. The race (a Mac key press between the check and the paste) stays and is documented.
- **Decision on the first message:** `herdr-app` passes the task as one more argument (`zsh -lic '"$@"; exec "$0" -li' zsh <argv…> <task>`). The daemon refuses a task whose first non-blank character is `-` (400 `leading_dash`), and puts `--` before the task for both CLIs (a probe showed both accept it).
- **As built notes (three turns):**
  - The reload times 1, 3, 8 and 18 s are measured from the loop start, so the waits are 1, 2, 5, 10 s, then 30 s.
  - An option label keeps its check box for iOS; Android shows `name`.
  - When the hint says `enter to submit`, the prompt has no option keys (a digit would type into the field). A field that already holds text typed on the Mac is view-only.
  - Multi-select Next is still `tab`. A one-question multi-select has no review screen; the user submits it with Enter on the Mac.
  - A past reset shows "Scheduled reset passed"; a stale reading shows "Scheduled reset in …"; minutes round up.
  - The daemon trims the first message at both ends before the dash check.
  - The "closed" and "other" groups show no "+ New tab".
  - A Codex tab in a folder that Codex does not trust stops at Codex's trust dialog, answered on the Mac.
  - No phone check ran in any turn: no phone was on `adb`. The daemon is installed; the app is not.

## Out of scope (from the plan)

iOS UI; Codex questions; closing, renaming or moving tabs and spaces; remote machines; any program other than the two argv lists; new usage sources.
