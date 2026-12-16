You are ink-redesign-r2. This is round two of the council review. You keep your context from round one.

Synthesis of round one, in my words. I verified every finding against the code at HEAD 35873c8. Score = likelihood x severity; 12 or more goes on the fix list. Below 12 is a known issue, logged, not fixed.

On the fix list (verified):

- F1 (r1-1, r2-1, same finding). MainActivity has no onNewIntent and the activity is singleTask (AndroidManifest.xml:23); HerdrRemoteUi reads the address once (ui/App.kt:171). A notification tapped while the app is alive leaves the user where they were. Pre-existing in the base, but criterion 2 promises it. L7 x S5 = 35. Proposed fix: onNewIntent sets the intent and pushes AgentDetail(address) on the stack (Back returns to where the user was).
- F2 (r2-2). The stack and the SaveableStateHolder live inside the unlocked branch (ui/App.kt:171,186; MainActivity.kt:40-45), and the stack is a plain remember. After a relock, or any activity recreation (rotation, dark-mode switch, font scale), the stack resets to startStack and every draft, scroll and fold is gone, and the original notification's agent reopens. L6 x S4 = 24. Proposed fix: keep the stack in an activity-scoped ViewModel and the SaveableStateHolder in setContent above the locked branch, so both survive the lock and recreation; consume the intent address once.
- F3 (r1-2). Because of F2's fix, Create will survive recreation. CreateScreen keeps busy and unknown in plain remember (ui/ListScreens.kt:653-655) while folder and message are rememberSaveable; a recreation during or after an unknown outcome re-enables Create with the same inputs. L2 x S8 = 16. Proposed fix: busy and unknown rememberSaveable; a restored busy becomes unknown with the LAUNCH_UNKNOWN note.
- F4 (r1-5, r2-4, same finding). rememberSpaces holds its list per screen instance (ui/ListScreens.kt:204-217): each visit starts empty ("All spaces 0" flash), and offline after any navigation the spaces never show (criterion 6). L9 x S4 = 36. Proposed fix: one spaces state in the paired branch of HerdrRemoteUi, kept across visits, reloaded on agent-set change, on reconnect and on return from Create.
- F5 (r2-3, with r1-4). A view-only permission prompt (actionable false, no options) gives question = true, so the card draws p.block as head text with no height cap (ui/AgentScreen.kt:299,350-351); in landscape even the capped card can push Deny and Approve off screen (r1-4). r2-3: L4 x S5 = 20; r1-4: L2 x S7 = 14. Proposed fix: in the card, always CodeBlock (capped); head text only in the sheet; the card's body scrolls inside a max height while the keys stay visible.
- F6 (r1-3). The alerts hint says "The notification never shows the command." (ui/SettingsScreen.kt:206), but the unlocked expanded alert shows the prompt block (watch/WatchService.kt:303-311). Pre-existing text that the diff rewrote. L8 x S3 = 24. Proposed fix: say the command shows only on an unlocked phone.
- F7 (r1-8). CheckRow uses clickable with Role.Checkbox and a Checkbox with onCheckedChange null (ui/AgentScreen.kt CheckRow), so TalkBack gets no checked state. Same as base, but the diff rewrote the row. L2 x S6 = 12. Proposed fix: toggleable(value = o.checked == true, role = Role.Checkbox).
- F8 (r2-5, covers r1-10). summarize takes outcome = last reply of any turn (ui/Summary.kt:81), so a new turn with no reply yet shows the old turn's reply as the outcome; a role "system" item ("[record too large]", daemon/transcript.go:351,604) also counts as a reply. L7 x S3 = 21. Proposed fix: outcome is the last role "assistant" text after the last user item, else none.

Known issues (below 12, logged):
- r1-6: a recreation during a slow send leaves the restored draft. L2 x S5 = 10.
- r1-7: a refusal note is not visible under Summary until the user goes back to Transcript, where the card shows it. L3 x S3 = 9.
- r1-9: a table cell that starts with "# " loses the mark. L1 x S3 = 3. Same rule as text lines in the base markdown().

Dismissed:
- r1 S5 "Live footer reads cols and rows the daemon does not send": the base drew the same footer with the same `if (cols > 0 && rows > 0)` guard; no change.
- r1 C1 "muted load error without icon": style.

Completeness. My matrix (now at .agents/tasks/ink-redesign/review/matrix.md) said S3 to S8 delivered; your partial or drifted verdicts on those rows match F1 to F8 above and I accept them. S11 and C17 are missing (no phone).

Your job, only on the items above:
- For each of F1 to F8, the known issues and the dismissals: accept, reject or amend, with evidence (path:line). Scores are open to dispute like the findings.
- For each proposed fix: any new edge case or regression the fix would create, and a better fix if you have one. Look hardest at F2 (moving the stack and the state holder above the lock: SR-11 must still show nothing while locked; the ViewModel must reset on Forget and pairing) and F4 (reload triggers, offline, Forget).
- No new review of the rest of the diff.

Same rules as round one: do not modify anything, no full test suite or build, no env or key files. At most 400 words.

Your answer starts with a line that contains only the words ROUND 2 followed by your name (ink-redesign-r2), and ends with a line that contains only END ROUND 2.
