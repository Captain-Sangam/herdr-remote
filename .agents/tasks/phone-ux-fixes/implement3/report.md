⏺ IMPLEMENT phone-ux-fix-impl implement3

  Decision section: committed first (8fd7ec4).

  End-of-options probe (run through herdr-app do tab.new in a scratch folder; all four probe tabs are closed):
  - Claude Code: passed. ["claude", "--"] plus a task started Claude Code with the task as its first prompt. With the task --version, Claude got --version as a prompt and answered it as a message.
  - Codex: passed. ["codex", "--no-daemon", "--"] first stopped at Codex's folder-trust dialog for the scratch folder, then took the task as its first prompt. --version also arrived as a prompt.
  - Both rules apply: the daemon refuses a leading dash, and both argv lists get -- before a task.

  Step 7: done (da35f16). This is the turn-2 code plus the two guards.
  - A first message whose first non-blank character is - gets 400 leading_dash, and nothing runs. With a message, -- comes before it; with no message, there is no --.
  - Check: go test ./... passes. New cases cover a leading dash, blank-then-dash, and the exact runner JSON with and without a message, for both agents. The app tests, build and format check pass.
  - Mac check: turn 2 started both agents through the daemon's runner, both reported, and the first message arrived. Today's probe confirmed the -- shape on the same herdr-app path.
  - Files: daemon/launch.go, launch_test.go, run.go, api.go, actions.go, fake_test.go, ADR 0031 (new), ADRs 0003 and 0016, docs/product.md (SR-2, FR-17), api.md, architecture.md, operations.md, README.md.

  Install: done. I ran scripts/install.sh after da35f16, with no uncommitted daemon code in the tree. The LaunchAgent is running, so the 2.1.346 prompt fix (4b), the text answer (5) and the launch endpoints (7) are live. Phone approvals should
  work again; not yet checked on the device.

  Step 8: done (5897b43).
  - "+ New space" on the spaces screen and "+ New tab" on a space open a sheet: a recent folder (new space only), Claude Code or Codex, and an optional first message.
  - The biometric gate comes first, and the request is never retried; an unknown outcome shows as such. New texts cover "started", leading_dash and not_launchable.
  - The open space screen now reloads when the agent set changes, so a new agent shows once it reports. This also closes the old known issue "an open space screen does not add new agents".
  - Check: app tests, build, daemon tests and format check pass. The phone check did not run.
  - Files: ui/ListScreens.kt, ui/AgentScreen.kt (sheet renamed to PaneSheet), ui/AgentViewModel.kt, net/Api.kt, net/Models.kt, docs/architecture.md, design.md, operations.md, ADR 0016.

  Step 9: not run. adb devices listed no phone, over USB or wireless. So the phone checks of steps 1, 2, 3, 6 and 8, and criteria 1 and 3–9 on the device, did not run either. The app is built but not installed.

  Deviations and assumptions
  - The daemon trims the message at both ends before the dash check, so a leading Unicode space also counts as blank. That is slightly stricter than "spaces, tabs, newlines".
  - The "closed" and "other" groups on the spaces screen aren't real Herdr spaces, so they show no "+ New tab".
  - The daemon doesn't name new tabs; Herdr numbers them.
  - A Codex tab in a folder that Codex doesn't trust yet stops at Codex's trust dialog, as the probe showed. On the phone it appears as a terminal that hasn't reported yet, so it must be answered on the Mac.

  Final commit: 38488fa. Nothing pushed.

  STATUS: done

  END IMPLEMENT implement3
