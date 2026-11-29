Your name is command-tags-impl. This is a second fix turn (fix2) for finding 1 of `.agents/tasks/command-tags/review.md`.

Repo: `/Users/zeus/code/herdr-remote`, branch `main`, HEAD `9cf26da8492bf0a3cf10d949eaa6e1f0e7351c12`.

Finding 1 is not fully fixed. The fix check found a remaining shape:
- Input: `<task-notification><summary>A</summary><result>x</result></task-notification>QUESTION<task-notification><summary>B</summary><result>y</result></task-notification>`
- Result today: one `tool_result` item whose text is `A`, then `x</result></task-notification>QUESTION<task-notification><summary>B</summary><result>y`. The body span (`daemon/transcript.go:434`, `span` takes the first `<result>` to the last `</result>`) removes the boundary between the two notices before the one-notice count at `transcript.go:437`, so the count passes. With a long first result, the 2000-byte cut also hides QUESTION.
- Fix: the notice is not recognized when its body holds a `</task-notification>` before its first `<task-notification>` (or holds a `</task-notification>` and no `<task-notification>`). That is a body that crosses a notice boundary. A body that quotes a whole notice (open before close) stays recognized, so the existing "result that quotes a notice" row must still pass.
- Check: a new row in `TestTranscriptClaudeWrappers`: the input above stays unchanged (today's raw item). Run `cd daemon && go test -run TestTranscriptClaude ./...`, then `cd daemon && go test ./...` and `scripts/format.sh --check`.
- Commit: `fix(daemon): refuse a notice body that crosses a notice boundary`.

Nothing else: no other change, no refactor. Rules as before: one commit, no attribution lines, stage only the changed files by path (never `git add -A`, `git add .` or `git commit -a`), never push, never create or switch branches, commit nothing in `.agents/tasks/command-tags/`, never open env, credential or key files.

The report, at most 300 words. Its first line is the word IMPLEMENT, a space, your name, a space and the word fix2, alone on the line. Its last line is the words END IMPLEMENT followed by a space and the word fix2, alone on the line. Between them: done or not, the files changed, the checks run with their results, and the commit hash.
