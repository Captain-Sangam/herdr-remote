⏺ ROUND 1 phone-ux-fix-r2

  Read-only review; no tests were run.

  Findings

  phone-ux-fix-r2-1: daemon/actions.go:332
  - Evidence: in a multi-select, textField returns true for any [✔] Type something line. It checks neither the cursor nor the key hint. State: a one-question multi-select; the phone ticks "Type something else", then taps Next (tab), so the cursor is on Submit with hint enter to confirm (docs/interfaces.md:156). The block still shows
    the ticked box, so input stays true and the text box stays. The text decision then force-pastes and presses Enter on a screen where Enter submits. The probe covered the paste only with the cursor on an option (docs/interfaces.md:166).
  - Likelihood 3: reachable from the phone alone in two taps, or by an arrow key on the Mac.
  - Severity 5: if Enter acts on Submit, the dialog ends with an answer nobody reviewed. Unverified either way.
  - Label: implementation defect. Disposition: new.
  - Fix: in a multi-select, also require space to toggle in the hint and no ❯ on the Submit or Next line.

  phone-ux-fix-r2-2: android/app/src/main/java/dev/herdrremote/ui/ListScreens.kt:385-392
  - Evidence: after started or outcome_unknown, busy goes false, the sheet stays open and Start is live again. A second tap makes a new request id (:372), so a second tab or space starts. The unknown text says "Check the transcript before you send again", but a launch has no transcript.
  - Likelihood 3: an impatient tap while the new agent has not yet reported.
  - Severity 3: a duplicate agent, possibly with the same first message.
  - Label: implementation defect. Disposition: new.
  - Fix: close the sheet on started; keep Start disabled after any 200 result.

  phone-ux-fix-r2-3: android/app/src/main/java/dev/herdrremote/ui/AgentScreen.kt:182-183
  - Evidence: non-refusal notes render in the screen column behind the modal sheet. A key or text answer that returns uncertain or sent_unconfirmed shows its warning under the scrim. The user sees nothing and may tap again.
  - Likelihood 4: uncertain fires whenever the Mac is touched during the call.
  - Severity 3: the warning that says "check before you act again" is hidden.
  - Label: implementation defect. Disposition: new.
  - Fix: render the note inside the sheet content when a question is open.

  phone-ux-fix-r2-4: daemon/launch.go:168-171
  - Evidence: every herdr-app do error maps to outcome_unknown, including a fast non-zero exit (Herdr closed, space gone after the ls). On exit 0 the reply is not read, so any error body gives started.
  - Likelihood 3: Herdr not running; the exit-0 case is unknown.
  - Severity 2: a wrong status on the phone and in the audit log; no second launch.
  - Label: implementation defect. Disposition: new.
  - Fix: report a quick non-zero exit as a failure and keep outcome_unknown for a timeout.

  phone-ux-fix-r2-5: android/app/src/main/java/dev/herdrremote/ui/AgentViewModel.kt:83
  - Evidence: refresh catches Exception, which includes CancellationException. The loop now restarts on every working change and every stop (AgentScreen.kt:481). A reload cancelled in flight sets error, and a red note shows in the transcript (AgentScreen.kt:574). It stays until the next good reload, or for the whole time away if the
    screen stopped.
  - Likelihood 5: any flip or tab change during a request.
  - Severity 1: a false error flash.
  - Label: implementation defect; the catch predates the diff, the diff triggers it more often. Disposition: new.
  - Fix: rethrow CancellationException.

  phone-ux-fix-r2-6: daemon/actions.go:296-313, :399
  - Evidence: "Type something" is now a key on old screens too. Only the 2.1.346 field is recognised, by enter to submit. The 2.1.295 field screen was never recorded (plan section 5, step 4). If its hint differs, the digit keys stay live and type into the field.
  - Likelihood 1: needs an old Claude Code. Severity 3.
  - Label: plan drift. Disposition: new.
  - Fix: offer the key only under an Ask header.

  phone-ux-fix-r2-7: android/app/src/main/java/dev/herdrremote/ui/ListScreens.kt:290, :368
  - Evidence: the request runs in the sheet's rememberCoroutineScope. Dismissing during the request (up to about 25 s) cancels the call. The daemon still launches, but the phone shows no result and onStarted never runs.
  - Likelihood 2. Severity 2.
  - Label: implementation defect. Disposition: new.
  - Fix: block dismissal while busy.

  One-line notes, not investigated:
  - A single-choice label such as [WIP] Ship shows as a check box (daemon/actions.go:306-308).
  - An old app shows Approve and Deny on the field screen; the daemon refuses them (daemon/actions.go:539), so it fails closed.

  Completeness

  - Step 1: delivered. Loop AgentScreen.kt:480-487, mutex AgentViewModel.kt:76, :108, tests present.
  - Step 2: delivered. daemon/transcript.go:473-515, Models.kt from, label in TranscriptRow.
  - Step 3: delivered. ui/UsageState.kt:50-77.
  - Step 4: delivered. docs/interfaces.md:145-169.
  - Step 4b: delivered. daemon/actions.go:180-238, fixtures present.
  - Step 5: delivered, with finding 1. Refusals actions.go:493, guard :539-548, forced send only at :625, audit length only at :605, fake at fake_test.go:185.
  - Step 6: delivered, with finding 3. approvable at Models.kt:104.
  - Step 7: delivered, with finding 4. Fixed argv launch.go:18-21, dash :98, -- :134, rebuild actions.go:66, restart test launch_test.go:101-120.
  - Step 8: partial. The gate and the reload are there; finding 2 weakens "not retried".
  - Step 9: missing. Not run, as the plan's notes say.
  - Criteria 1 to 9: met in code; none checked on a device.
  - Criteria 10 and 11: delivered, with tests.

  END ROUND 1
