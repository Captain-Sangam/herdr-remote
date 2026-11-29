Your name is command-tags-impl. This is a fix turn after a second, fresh review of the command-tags change.

Repo: `/Users/zeus/code/herdr-remote`, branch `main`, HEAD `6847a4a4e979cc383c994bfe1d241fb220a05ed8`.

Apply exactly this finding from `.agents/tasks/command-tags/review-2.md` (section 3, finding 1) and nothing else: no other change, no refactor.

Finding 1. Args nested inside the command message hide the user's words.
- Where: `daemon/transcript.go:414-419` (`claudeWrapper`, the command case).
- Evidence: `<command-message>Explain <command-args>a</command-args> please</command-message><command-name>/help</command-name>` gives the `user` `text` item `/help a`. The words "Explain" and "please" are lost, because the args span is removed before the message value is read, so the "no `<` in the message" check never sees the nested args.
- Fix: when `<command-args>` is present, it must be the last element: only whitespace may follow the last `</command-args>`. Otherwise not recognized (today's raw item). Args that quote tags must still work, because the span still runs from the first open to the last close. Do not read the name and message before the args are removed: args that quote a full `<command-message>…</command-message>` pair would then fail the "exactly one" count.
- Check: a new row in `TestTranscriptClaudeWrappers`: the input above stays unchanged. The existing rows (including "multi-line args", "built-in command" and "no args tag") must still pass. Run `cd daemon && go test -run TestTranscriptClaude ./...`, then `cd daemon && go test ./...` and `scripts/format.sh --check`.
- Commit: `fix(daemon): require command args to be the last tag`.

Rules: one commit, no attribution lines of any kind. Stage only the changed files by path; never `git add -A`, `git add .` or `git commit -a`. Never push. Never create or switch branches. Commit nothing in `.agents/tasks/command-tags/` (it has uncommitted files that are not yours). Never open env, credential or key files.

The report, at most 300 words. Its first line is the word IMPLEMENT, a space, your name, a space and the word fix1, alone on the line. Its last line is the words END IMPLEMENT followed by a space and the word fix1, alone on the line. Between them: done or not, the files changed, the checks run with their results, and the commit hash.
