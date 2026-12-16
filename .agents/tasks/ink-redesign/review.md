# Review: ink-redesign

## 1. Reviewed

- **Repo:** `herdr-remote`, branch `design/19-ink`.
- **Base:** `750ce5f` (the HEAD before implementation).
- **HEAD:** `35873c8`.
- **Diff:** about 8,400 lines, without `.agents/`.
- **Plan:** `.agents/tasks/ink-redesign/plan.md`, with its As built note of 2026-12-16.

## 2. Completeness

Steps 1 to 10 are delivered: the Ink tokens and components, the four list screens, the navigation, Usage, Create, the agent screen, the decision card and question sheet, tables, Summary, Settings, Pair, Lock, the rename and the docs. The guards that the plan names are intact: the decision and answer calls, `Gate.locked`, the launch guards, `retry()`, the lock screen and the recents handling.

Partial or missing:

- **Step 4, criterion 2:** a notification opens the agent only on a cold start (fix 1).
- **Step 3, criterion 6:** the spaces list starts empty on each visit and stays empty offline after any navigation (fix 4).
- **Step 6, criterion 8:** a view-only permission prompt can fill the screen (fix 5).
- **Criterion 10:** Summary can show an earlier turn's reply as the outcome (fix 8).
- **Step 11, criterion 17:** the phone check did not run, because no phone was on USB.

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

## 4. Known issues, accepted

These score under 12, so they are logged and not fixed. Each line gives the likelihood, the severity and the trigger.

9. A recreation during a slow send leaves the restored draft in place, ready to send again. Likelihood 2, severity 5. Fix 3 makes this easier to reach. The fix would be to keep the draft in the view model.
10. Under Summary, a refusal note ("Someone is using the Mac") does not show until the user goes back to Transcript, where the card shows it. Likelihood 3, severity 3.
11. A table cell that starts with "# " loses the mark, as a text line did before. Likelihood 2, severity 3.
12. A spaces load error shows muted, without the error icon (criterion 1). Likelihood 3, severity 2.
13. The agent view model is keyed by the address only. After a new pairing, an address that was used before could reuse old transcript data. This was there before the change. Likelihood 1, severity 3.
14. In a very short window, the decision card body can shrink to nothing while Deny and Approve stay visible. The trigger: landscape at about 320 dp of usable height, with a refusal note. The user can then approve without seeing the command. Likelihood 2, severity 5. Found in the last fix check, so it is reported and not looped. A follow-up would give the body a minimum height and let the whole card scroll when the window is too short.
15. Cached agents can show again for a moment when the last agent goes away and the spaces reload fails at the same time. Likelihood 1, severity 3.
16. Some state on a screen still uses a plain `remember`, so a relock or a recreation loses it: a typed question answer, the transcript folds and the follow position, and the space picked in Create. Likelihood 3, severity 3.
17. A failed recent-folder load replaces the "may have started" note in Create. Create stays off, so no second start is possible. Likelihood 2, severity 2.

## 5. Dismissed or deferred

- **The Live footer reads sizes that the daemon does not send.** Before the change, the footer used the same guard (`cols > 0 && rows > 0`), so nothing changed.
- **Orphan saved state after the process dies.** It is harmless: nothing shows it.

## 6. Plan amendments

- **Criterion 2:** a notification opens the agent with Home under it on a warm start too, but only after the unlock, and not during a launch.
- **Decision 5:** the back stack survives a relock and a recreation, and resets on Forget and pairing.
- **Decision 10:** the outcome is the `assistant` text after the last user item.
- **Step 3:** the spaces state is shared for the pairing, not kept per screen.

## 7. Still open before release

- The phone check (step 11):
  - every screen in light and dark mode, at font scale 0.9 and 1.3;
  - with probe agents for the approval, question and working states.

  The phone was not on USB.
- These need a person: the fling, follow, alerts, the "Hub not connected" banner with Retry, TalkBack on a question, and the notification tap while the app is open.

## 8. Status

**Applied fixes.** Each fix is one commit on `design/19-ink`. None is pushed.

| Fix | Commit | Confirmed by the reviewers |
| --- | --- | --- |
| 1. Spaces list kept for the pairing | `d350a59` | Yes. A rare remaining case is known issue 15. |
| 2. Notification while the app runs | `70ad4f5`, with `ba5af33` | Yes. `ba5af33` fixes a regression: Create's draft was left behind when a notification replaced the stack. The agent now opens after the user leaves Create. |
| 3. Place kept through a relock and a recreation | `a92c75e` | Yes. SR-11 holds: while locked, only the lock screen is composed. The remaining plain state is known issue 16. |
| 4. Create stays off after a start that was cut off | `52af1cb` | Yes. A note case is known issue 17. |
| 5. Decision card keys in reach | `38883b6`, with `5be9839` | Yes in portrait. `5be9839` fixes the landscape case. A very short window is known issue 14. |
| 6. Alerts hint | `d63cc50` | Yes. |
| 7. Summary outcome | `b141526` | Yes. |
| 8. TalkBack check box | `6227a74` | Yes. |

**Tests and lint**, run by the orchestrator at `5be9839`:

- `./gradlew testDebugUnitTest --rerun assembleDebug`: BUILD SUCCESSFUL, 62 tests, 0 failures.
- `scripts/format.sh --check`: exit 0.
- `cd daemon && go test -count=1 ./...`: ok, 85.4 s.

**Closing check against the plan's acceptance criteria**, at `5be9839`:

| # | Criterion | Result |
| --- | --- | --- |
| 1 | Look | Delivered. Known issue 12: a spaces load error has no icon. |
| 2 | Navigation | Delivered, including a notification while the app runs (fix 2). |
| 3 to 5 | Home, Spaces, Agents | Delivered. |
| 6 | Offline | Delivered. The cached list stays (fix 1). The banner and Retry were not seen on a device. |
| 7 | Agent screen | Delivered. Follow and the fling were not seen on a device. |
| 8 | Decisions | Delivered. Known issue 14 covers a very short landscape window. |
| 9 | Composer | Delivered. |
| 10 | Summary | Delivered (fix 7). |
| 11 | Usage | Delivered. |
| 12 | Create | Delivered (fixes 4 and 2). |
| 13 | Settings | Delivered (fix 6). |
| 14 | Lock and recents | Delivered. SR-11 was checked after fix 3. |
| 15 | Checks and tests | Delivered. |
| 16 | Docs | Delivered. `docs/design.md` follows the fixes. |
| 17 | Phone | Not run. The phone was not on USB, so no screen was seen on a device. |

**Left to the user:**

- the phone check (section 7);
- known issues 9 to 17, which are logged and not fixed;
- a push or a pull request: nothing was pushed.

## 9. Phone test and later fixes (2026-12-16)

**Phone test** (plan step 11, extended to end to end at the user's request). The build at `5be9839` was installed on the phone (SM-S942B), connected over the local Wi-Fi. All eight tests passed:

1. lists and the drawer;
2. Usage;
3. Create, with a real Claude Code tab started and closed;
4. approve, deny, a two-question answer and a message answered with a table, each with Transcript, Live, Summary and the skill list;
5. a notification while the app runs, also with Create open;
6. a dark-mode switch that kept the screen and the draft;
7. eight screens in both modes at font scale 0.9 and 1.3;
8. the cleanup.

The phone's settings were restored, and the probes and the test tab were removed. There are 75 screenshots in the scratch folder `shots/`.

**Fixes after the phone test**, one commit each, checked by the reviewers:

| Fix | Commit |
| --- | --- |
| The working icon turns wherever a state icon shows. The user reported this. In Pane, working agents moved on every screen. | `a150b39`; `6b53cca` makes it turn without recomposing each frame |
| The skill list keeps the composer in view above the keyboard. | `fc36084` |
| Only the question is the sheet's heading. The Mac's tab line is small. | `b0448ba` |
| An interrupt line does not count as your message in Summary. | `4476769` |
| Create picks the space or the folder with one drop-down, as in the design. | `257f5f0` |
| Summary shows markdown and tables. | `ffb3619` |
| Summary's activity is a short step line. | `ae215dd`; `5056993` adds Codex's `cmd` |
| Approve and Deny name the action in the note. A landed answer shows no note, as before. | `100a36b`, `a9102ca` |

**Tests and lint** at `5056993`:

- 68 JVM tests, 0 failures;
- the build;
- the format check (exit 0);
- the daemon tests (ok, 84.8 s).

**New known issues:**

18. Spaces search shows the count of the matching agents ("1 agent" for a space with 2). Likelihood 5, severity 2.
19. One Back press was ignored once on Usage, and the test could not repeat it. Likelihood 2, severity 2.
20. Small looks:
    - the "/" in the composer key is off centre;
    - at font scale 1.3, the agent subtitle cuts the kind;
    - the drawer scrim does not show in dark mode.

    Severity 1.
21. If the chosen space leaves the list while Create is open, the field says "Choose a space" while Create stays on. The daemon refuses a space that is gone. Likelihood 1, severity 2.

**For the user to decide.** Once, with the keyboard open, a Send tap did nothing and a second tap sent the message. The test saw it once and did not try again. The likelihood is unknown. The recommendation: watch for it, and report it if it comes back.

**Still open:**

- The phone has not seen the fixes from `a150b39` onward, because it left USB before the recheck. Recheck the spinner, the skill list, the question sheet, Create, Summary and the decision notes.
- The offline banner with Retry, alerts on the lock screen, the relock after 5 minutes, and TalkBack were not tested.

### Full suite on the phone (2026-12-16, the build at `1f1d76f`)

The user asked for the full test suite. The full phone suite ran in two parts, because the USB link dropped once:

- At `5056993`: tests 1 to 4 passed (lists, Usage, Create with a real tab, approve, deny, a question, a table message).
- At `1f1d76f`: tests 5 to 8 passed.
  - A notification while the app runs, also from one agent to another, and with Create open.
  - A recreation that kept the screen and the draft.
  - Eight screens in both modes at font scale 0.9 and 1.3.
  - The cleanup.

Every fix passed on the phone:

- the turning spinner on Spaces, the Agents headings and the agent screen;
- the skill list above the keyboard;
- the question heading;
- Summary after a Deny, Summary markdown and the step line;
- the Create drop-downs;
- the decision notes.

All Send taps worked on the first tap.

**Fixed after the full suite:**

- The square corners after a notification, from one agent to another (`e89e4b1`). `SaveableStateProvider` reused the old screen's layout nodes, so each screen now has its own `key`. This commit also sets `unitTests.isReturnDefaultValues` for the unit tests.
- The step line for AskUserQuestion (`1f1d76f`). It now reads only top-level fields.

**Checks** at `1f1d76f`:

- 70 JVM tests, 0 failures;
- the build;
- the format check;
- the daemon tests.

**New known issues:**

22. A star stays in the preferences after its agent is gone. Likelihood 6, severity 1.
23. An AskUserQuestion step with no short field shows its raw first line. Likelihood 5, severity 1.
24. The Transcript's step row still shows the raw call. This was there before the change. Summary's short step line could serve it too. Likelihood 8, severity 2.

**Not tested:**

- the offline banner with Retry;
- alerts on the lock screen;
- the relock after 5 minutes;
- TalkBack;
- the emulator pairing test, which needs the emulator and the test daemon.
