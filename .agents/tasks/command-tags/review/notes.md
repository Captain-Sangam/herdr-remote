# Notes for the reviewers

- The user gave no review notes beyond the task: the phone transcript must show a Claude Code command as the user typed it, with no wrapper tags.
- No bot comments.
- As built (from the plan's As built section), settled, not misses:
  - The helper uses `strings` functions, no regexps.
  - `bash-input`, `local-command-stdout` and the shell output pair end at the first closing tag. A second closing tag inside makes the message not recognized (it shows raw).
  - A task notice reads `<event>` only when it has no `<result>`. A `<result>` or `<event>` with no closing tag makes the notice not recognized.
  - For the notice and shell joins, each part loses its blank lines first, then the joined text again.
  - Known and accepted: an empty `<bash-input></bash-input>` would show `! `. No real record has it.
- The plan puts code, tests, ADR and docs in one commit on purpose (AGENTS.md). The As built note is a second commit.
