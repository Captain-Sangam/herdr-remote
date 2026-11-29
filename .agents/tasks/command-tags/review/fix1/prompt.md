Your name is command-tags-impl. This is a fix turn after the review of your command-tags change.

Repo: `/Users/zeus/code/herdr-remote` (primary and only), branch `main`, HEAD `7483c89a4a1a9f292e995b3d5033dd75d1619f22`.

Apply exactly these three findings from `.agents/tasks/command-tags/review.md` and nothing else: no other change, no refactor, no doc rewrite beyond what a fix needs. Work in this order (3, then 1, then 2), because finding 1's check uses finding 3's body span.

Finding 3. A task notice picks its body by a search over the whole message.
- Where: `daemon/transcript.go:427-429` (`claudeWrapper`, the task-notification case).
- Evidence: `<task-notification><task-id>m</task-id><summary>Monitor event: log</summary><event>a <result>x</result> b</event></task-notification>` gives `Monitor event: log\nx`; the event text "a" and "b" is lost. A summary that quotes `<result>` (for example `Background command "grep "<result>" transcript.go" completed`) makes the notice show raw.
- Fix: search for the body only in the text after the first `</summary>`. Take whichever of `<result>` or `<event>` opens first there, and the span from it to the last matching close. A body with no close: not recognized, as now.
- Check: new rows in `TestTranscriptClaudeWrappers` for both inputs above (the event row keeps "a <result>x</result> b"; the summary row is recognized and shows its summary). Commit: `fix(daemon): read a task notice's body after its summary`.

Finding 1. Two task notices in one message count as one wrapper.
- Where: `daemon/transcript.go:424`.
- Evidence: `<task-notification><summary>A</summary></task-notification>Please explain these.<task-notification><summary>B</summary></task-notification>` gives one item `A`; the user's text and notice B are lost.
- Fix: once the body span is removed, the rest of the message must hold exactly one `<task-notification>` and exactly one `</task-notification>`. Otherwise not recognized (today's raw item). Removing the body first keeps a subagent report that quotes the tag from failing the check.
- Check: new rows: the input above stays unchanged; a notice whose `<result>` quotes `<task-notification>…</task-notification>` is still recognized with its body. Commit: `fix(daemon): match one task notice per message`.

Finding 2. A command name nested inside the command message matches.
- Where: `daemon/transcript.go:414-417`.
- Evidence: `<command-message>Explain <command-name>/help</command-name> please</command-message>` gives `/help`; "Explain" and "please" are lost.
- Fix: not recognized when the name value or the message value holds `<`. Real values are plain names such as `council` and `brag:brag`.
- Check: a new row: the input above stays unchanged. Commit: `fix(daemon): refuse a command name nested in its message`.

Rules:
- One commit per finding, in the order above, with the message given. No attribution lines of any kind.
- Before each commit run `cd daemon && go test -run TestTranscriptClaude ./...`. Before the last commit also run `cd daemon && go test ./...` and `scripts/format.sh --check`. The pre-commit hook formats staged files and refuses a file that also has unstaged changes.
- Stage only the files the fix changed, by path. Never `git add -A`, `git add .` or `git commit -a`. Never push. Never create or switch branches. Commit nothing in `.agents/tasks/command-tags/`.
- Never open env, credential or key files, and never quote a secret.

The report, at most 400 words. Its first line is the word IMPLEMENT, a space, your name, a space and the word fix1, alone on the line. Its last line is the words END IMPLEMENT followed by a space and the word fix1, alone on the line. Between them: for each finding, done or not, the files changed and the check run with its result. Then the commit hashes.
