You are ink-redesign-impl. This turn applies review findings to the work you built.

Repo: /Users/zeus/code/herdr-remote, branch design/19-ink, HEAD 35873c84d7e907c5de7cf28ef7baef07ff4bba94 (35873c8 only adds the council task folder). The task folder .agents/tasks/ink-redesign/ has uncommitted changes (record.md and new files): leave them alone.

Apply exactly the eight findings below, from the review report .agents/tasks/ink-redesign/review.md, section 3. Each finding is verified and its fix was checked by two reviewers. Nothing else: no other change, no refactor, no work that is not one of these findings.

Rules:
- One commit per finding, in the order below, except that findings 2, 3 and 4 may share one commit if they cannot be separated cleanly (say so in the report). Use fix(app): ... or test: ... messages, with no attribution lines of any kind.
- Stage only the files the fix changed, by path. Never git add -A, git add . or git commit -a. The pre-commit hook formats staged files and refuses a file with unstaged changes: run scripts/format.sh on the files first.
- Never push. Never create or switch branches. Never commit anything in .agents/.
- Before each commit, run the check that proves the fix: a unit test where the logic is pure (Summary, the spaces state rules, the navigation and intent rules if you make them pure), and the three checks from AGENTS.md (daemon tests, app tests and build, format check). Update docs/design.md only where it describes behaviour a fix changes.
- Never open env, credential or key files. Do not touch the phone: no adb in this turn.

The findings, copied from the report:

## 3. Findings to fix

All findings are in scope. They are numbered by score.

1. **The spaces list is lost between visits.**
   - **Where:** `ui/ListScreens.kt:204-217` (`rememberSpaces`).
   - **Evidence:** each screen keeps its own list in `remember`. So every visit to Home or Spaces starts empty and shows "All spaces 0" until the request returns. Offline, the request fails, so after any navigation the spaces never show again (criterion 6).
   - **Scores:** likelihood 9, severity 4.
   - **Fix:** keep one spaces state for the pairing, in the paired branch of `HerdrRemoteUi` or in the navigation ViewModel of fix 3, with a reset on Forget and on pairing. Show the cached list at once.
     - Reload on each visit (a rename makes no event), on a change of the agent set, and on reconnect (key on `state.connected`, because `reconnected` has no replay).
     - A failed load keeps the last list.
     - Tell "not loaded yet" apart from an empty answer.
     - Create's space picker reads the same state.
2. **A notification tapped while the app is open does not open the agent.**
   - **Where:** `MainActivity.kt` (no `onNewIntent`; the activity is `singleTask`, `AndroidManifest.xml:23`), and `ui/App.kt:171`, which reads the address once.
   - **Evidence:** with agent A open, tap B's notification. The app comes forward on A. This gap was there before the change, but criterion 2 promises "a notification opens the agent with Home under it".
   - **Scores:** likelihood 7, severity 5.
   - **Fix:**
     - `onNewIntent` stores the address once, in the navigation state of fix 3.
     - After the app is unlocked, the stack becomes `startStack(address)`.
     - While locked, the address is only stored.
     - While Create runs a request, the address waits until the request ends. Leaving Create would cancel the request.
     - The "consumed" mark must survive a recreation.
   - **Rejected:** pushing the agent on top of the current stack. Criterion 2 asks for Home under the agent.
3. **A relock or a recreation loses the user's place and drafts.**
   - **Where:** `ui/App.kt:171`, `:186`; `MainActivity.kt:40-45`.
   - **Evidence:** the stack is a plain `remember`, and the `SaveableStateHolder` lives inside the unlocked branch. The manifest has no `configChanges`. So these all reset the stack to `startStack`, drop the drafts, scrolls and folds, and reopen the first notification's agent:
     - a relock after 5 minutes away;
     - a rotation;
     - a dark-mode switch;
     - a font-scale change.
   - **Scores:** likelihood 6, severity 4.
   - **Fix:**
     - Keep the stack and the pending notification address in a ViewModel scoped to the activity.
     - Keep the `SaveableStateHolder` in `setContent`, above the locked branch, keyed by a pairing generation (`key(gen) { rememberSaveableStateHolder() }`).
     - While locked, compose no screen, only `LockedScreen` (SR-11).
     - Forget and pairing reset the stack and the pending address, and change the generation, so no draft passes into the next pairing.
     - A `Screen` with a `Space` is fine in a ViewModel; do not put it in a `Bundle`.
4. **Create can start a second agent after a recreation.**
   - **Where:** `ui/ListScreens.kt:652-656`.
   - **Evidence:** `busy` and `unknown` are plain `remember`, but the folder and the message are saveable. After fix 3, Create survives a recreation or a relock. A request cut off that way, or an earlier unknown outcome, comes back with Create on and the same inputs.
   - **Scores:** likelihood 2, severity 8.
   - **Fix:** keep `busy` and `unknown` saveable. A restored `busy` becomes `unknown`, with the "may have started" note. A normal recomposition never converts a running request.
5. **The decision card can push Deny and Approve off the screen.**
   - **Where:** `ui/AgentScreen.kt:299`, `:350-351`, `:415`.
   - **Evidence:** a view-only permission prompt (not actionable, no options) counts as a question. So the card draws `p.block` as large text with no height limit, and a long command fills the screen. Before the change, the card used a capped code block. In landscape, even the capped card can push the keys out of reach.
   - **Scores:** likelihood 4, severity 5 for the view-only prompt; likelihood 2, severity 7 for landscape.
   - **Fix:**
     - In the card, always draw the block as a code block. Use the large text only in the question sheet.
     - Keep the keys (Deny, Approve, Reload) outside a body that scrolls within a maximum height.
     - Use one scroll only, never a scrolling block inside a scrolling body.
6. **The alerts hint is false.**
   - **Where:** `ui/SettingsScreen.kt:206`.
   - **Evidence:** it says "The notification never shows the command." But the expanded alert on an unlocked phone shows the prompt block (`watch/WatchService.kt:303-311`). The text was there before; the change rewrote the line.
   - **Scores:** likelihood 8, severity 3.
   - **Fix:** say that an expanded alert shows the command only while the phone is unlocked.
7. **Summary shows an older turn's reply as the outcome.**
   - **Where:** `ui/Summary.kt:51-52`, `:76`, `:81`.
   - **Evidence:** after a new message, while the agent works, the outcome is still the reply to the previous message. A `system` item, such as "[record too large]" (`daemon/transcript.go:351`, `:604`), also counts as a reply.
   - **Scores:** likelihood 7, severity 3.
   - **Fix:**
     - The outcome and the latest exchange's reply are `assistant` text after the last user item. A user item with a `from` also starts a turn.
     - With no user item, use the last `assistant` text.
     - With no reply yet, leave the outcome out.
8. **TalkBack does not hear whether a check box is ticked.**
   - **Where:** `ui/AgentScreen.kt` (`CheckRow`, `:459-478`).
   - **Evidence:** the row uses `clickable` with `Role.Checkbox`, and a `Checkbox` with no handler. So the row has no checked state for accessibility. It was the same before, but the change rewrote the row.
   - **Scores:** likelihood 2, severity 6.
   - **Fix:** use `toggleable(value = o.checked == true, enabled = !busy, role = Role.Checkbox)`. Keep the child check box passive, so one tap gives one call.


The report: your final reply opens with a line that contains only the words IMPLEMENT ink-redesign-impl fix1, and closes with a line that contains only the words END IMPLEMENT fix1. Between them: for each finding, done or not, the files changed, the check run and its result; then the commit hash per finding; then the final HEAD. At most 400 words.
