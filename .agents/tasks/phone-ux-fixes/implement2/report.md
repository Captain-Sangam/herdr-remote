⏺ IMPLEMENT phone-ux-fix-impl implement2

  Decisions section: committed first (82ee64c).

  Step 4b: done (af6ef79). The daemon now recognises the Claude Code 2.1.346 prompt screens, so phone approvals and answers work again.
  - What changed: it knows the new Ask header and matches esc to cancel in any case. The indented hint and Submit no longer count as option descriptions. A screen that matches neither layout stays view-only.
  - Next key: tab, so no new key is needed. With two questions it moves on or opens the review screen. A one-question multi-select has no review screen, so the user presses Enter on the Mac.
  - Check: go test passes with new fixtures for each new screen. A live check through the daemon's own prompt() against a probe showed actionable keys for a permission prompt, a single choice, a multi-select and the review screen.
  - Files: daemon/actions.go, daemon/actions_test.go, five daemon/testdata/screen-claude2-*.txt fixtures, docs/interfaces.md, docs/architecture.md.

  Step 5: done (e75e27f). Check boxes, "Type something" as a key, input per rules 2 and 3, and the text decision.
  - The text decision refuses control characters, runs the full guard, then sends with force: true and no caller. The audit keeps the length, never the text. ADR 0030 is new; ADRs 0003 and 0021 are amended.
  - Check: TestTextAnswer and TestTextFieldInAMultiSelect pass. A live check showed input: true on both kinds of field screen.
  - Files: daemon/actions.go, hc.go, fake_test.go, actions_test.go, three more fixtures, docs/ (ADR 0030, 0003, 0021, README, api.md, architecture.md, product.md, testing.md).

  Step 6: done (2ac75ee). Questions open in a bottom sheet with check boxes and a text box with Send. A dismissed sheet leaves a "question waiting" key. The text field never shows Approve or Deny.
  - Check: the new unit test and the app build pass. The phone check did not run, because no phone is attached to adb.
  - Files: net/Models.kt, ui/AgentScreen.kt, ui/AgentViewModel.kt, TextsTest.kt, docs/design.md, docs/architecture.md.

  Step 7: blocked. The code is in the working tree, uncommitted: daemon/launch.go, launch_test.go, run.go, api.go, actions.go, fake_test.go. go test ./... and the format check pass.
  - The Mac check worked: the daemon's runner started Claude Code and Codex tabs, both reported as agents, and the first message arrived.
  - The finding: herdr-app passes the first message to the program as a command-line argument. A message of --version ran claude --version and left a plain login shell in the tab. So a phone message that starts with - becomes a flag, for example
    --dangerously-skip-permissions. Decision 9 ("one JSON object keeps phone text out of the flags") does not hold, and criterion 10 fails.
  - Options for the plan owner:
    a. Refuse a message that starts with -.
    b. End each fixed argv with --, once a probe confirms both CLIs accept it.
    c. Send no first message with the tab; send it on the guarded message path once the agent is idle.
  - I recommend option 1, plus option 2 if the probe confirms it.
  - All test tabs and the probe are closed.

  Steps 8 and 9: not started. adb devices listed no phone during this turn, so step 9 and the phone checks of steps 1–3 and 6 did not run.

  Deviations and assumptions
  - For the live checks I used a throwaway test with the daemon's real hc client, now deleted, not the manual harness: the harness pairs a generated phone key, and my rules forbid pairing.
  - Option labels keep their check box ([✔] Small) so iOS still shows the state; Android strips it.
  - When the hint says enter to submit, the prompt offers no option keys: the probe showed a digit types into the field there. A field that already holds text typed on the Mac is view-only.
  - Not installed: the installed daemon dates from the first turn, so phone approvals stay broken until it's reinstalled. scripts/install.sh builds the working tree, which holds the unsafe step 7 code. Install after step 7 is settled, or from a
    clean tree at 2ac75ee.

  Final commit: e9d63b5. Nothing pushed.

  STATUS: blocked at step 7

  END IMPLEMENT implement2
