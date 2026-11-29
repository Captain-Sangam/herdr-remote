# Notes for the reviewers

- The user gave no notes beyond the task: the phone transcript must show a Claude Code command as the user typed it (`/council review using astra and fable`), with no wrapper tags, and no text the user wrote may be lost.
- No bot comments.
- Settled, not misses (from the plan's "As built" and "Review" sections):
  - The helper uses `strings` functions, no regexps.
  - `bash-input`, `local-command-stdout` and the shell output pair end at the first closing tag. A second closing tag inside makes the message not recognized (it shows raw).
  - A task notice reads its body only after the first `</summary>`, and takes whichever of `<result>` or `<event>` opens first, to its last matching close.
  - A task notice must be the only notice in the message, and its body must not close a notice before it opens one.
  - A command's name and message values must hold no `<`.
  - Output and notice text is cut to 2000 bytes, like every other tool result.
  - Code, tests, ADR and docs went in one commit on purpose (AGENTS.md); later commits are review fixes.
- Known and accepted (reported before; raise again only with new evidence that they are more likely or more costly):
  - An empty `<bash-input></bash-input>` would show `! `. No real record has it.
  - Output that holds only non-ASCII whitespace gives an empty-looking step.
  - Two result notices with user text between, where the first result also quotes a whole notice, still match as one.
  - `<hc>`, `<hc from="…">` and `<pasted_content>` wrappers are out of scope and show raw.
