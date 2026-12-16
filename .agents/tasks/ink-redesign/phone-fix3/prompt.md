You are ink-redesign-impl. Two small items from the reviewers' check, then stop. No phone in this turn.

Repo: /Users/zeus/code/herdr-remote, branch design/19-ink, HEAD a9102ca. Leave .agents/ alone.

1. Spinner cost (ui/theme/InkComponents.kt:1146-1157). Spinner reads its angle during composition (modifier.rotate(angle)), so every spinner recomposes each frame, off-screen rows included. Fix: read the angle only in the draw phase, for example Modifier.graphicsLayer { rotationZ = angle } with the State read inside the lambda, and start no infinite transition at all when animations are off. Look and speed stay the same.

2. Codex shell steps in Summary (ui/Summary.kt:64). Codex's shell call input is {"cmd":"ls"} (daemon/transcript_test.go:312), and "cmd" is not in stepFields, so the activity line falls back to raw JSON. Fix: accept "cmd" after "command"; if a field holds an array of strings, join it with spaces. Add a SummaryTest case for {"cmd":"ls"}.

Rules: one commit per item, fix(app): ..., no attribution lines. Stage only the changed files, by path; run scripts/format.sh on them first. Never push, never create or switch branches, never commit in .agents/. Run the three checks from AGENTS.md before each commit.

The report: your reply opens with a line that contains only the words IMPLEMENT ink-redesign-impl phone-fix3, and closes with a line that contains only the words END IMPLEMENT phone-fix3. Between them: per item, done or not, files, checks and results, commit hash. At most 150 words.
