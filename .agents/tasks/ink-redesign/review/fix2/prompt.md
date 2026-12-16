You are ink-redesign-impl. This is the second fix turn. The reviewers checked your eight fixes at 6227a74. Six are confirmed. Two items go back to you; nothing else.

Repo: /Users/zeus/code/herdr-remote, branch design/19-ink, HEAD 6227a74. The task folder .agents/tasks/ink-redesign/ has uncommitted changes: leave them alone.

A. Regression from finding 2 (notification while the app runs). Verified.
- Where: ui/App.kt:138-139 (openPending), :236-249; ui/ListScreens.kt:660-671, :690-691.
- Evidence: the pending agent waits only while Create runs a start (model.creating = busy). If a notification arrives while Create is open and idle, the stack is replaced without Back, so Create's saved state stays in the holder under the shared key "create". The next Create, for another space, restores the old message, agent and New tab or New space mode with the new target. The user can send the first message meant for space A to space B.
- Fix: the pending agent waits while Create is the top screen, not only while it runs a start, so Create is always left through Back, which drops its saved state. Make it a pure rule on the stack, for example openPending(pending, stack) that returns null when stack.last() is Screen.Create, keyed on the pending address and the stack, and drop model.creating if nothing else needs it. Add a NavTest case.

B. Finding 5 (decision card keys in reach), not fixed in landscape. Verified.
- Where: ui/AgentScreen.kt:302-340, :422-440.
- Evidence: the card's body is unweighted, capped at min(260, a third of the screen). In a 360 dp tall window, the header and segments take about 112 dp, and the card's title, body (120 dp), notes and keys need more than the rest, so Deny and Approve can be cut off.
- Fix: measure the title, the notes and the keys first, and give the body only the height left: for example the body with Modifier.weight(1f, fill = false) inside the card's column, keeping the existing max height. The keys must stay visible at a 360 dp tall window. One scroll only.

Rules: one commit per item, fix(app): ... with no attribution lines. Stage only the changed files, by path; never git add -A, git add . or git commit -a; run scripts/format.sh on the files first. Never push, never create or switch branches, never commit anything in .agents/. Before each commit, run the item's check and the three checks from AGENTS.md. No adb in this turn. Never open env, credential or key files.

The report: your final reply opens with a line that contains only the words IMPLEMENT ink-redesign-impl fix2, and closes with a line that contains only the words END IMPLEMENT fix2. Between them: for each item, done or not, the files changed, the check run and its result, the commit hash; then the final HEAD. At most 300 words.
