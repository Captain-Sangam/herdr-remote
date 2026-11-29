⏺ IMPLEMENT command-tags-impl implement

  Pre-flight: main was at 14601985, and transcript.go:349-397 matched the plan. No drift.

  Step 1, done. I added claudeWrapper(s) (kind, text, ok) to daemon/transcript.go, plus four small helpers (cutTag, takeTag, span, trimBlank). claudeItems calls it in the string branch, for user
  records only.
  - A recognized wrapper with empty text gives no item.
  - A recognized wrapper with text gives one item with role user, the returned kind and the record's ts.
  - A message that is not recognized takes today's path unchanged.
  - Files: daemon/transcript.go.
  - Check: step 2's tests pass.

  Step 2, done. I added TestTranscriptClaudeWrappers, a table of 27 rows that calls claudeItems. Every row checks role, kind, text and ts. It covers every row the plan lists:
  - 5 commands, 6 that are not recognized, 3 built-in outputs, 5 shell rows, 5 task notices.
  - 3 records that stay unchanged: an assistant string, an isMeta record and a block-content record.
  - Files: daemon/transcript_test.go.
  - Check: go test -run TestTranscriptClaude ./... passes, and so does the existing TestTranscriptClaudeParses. go test ./... passes (84 s).
  - I also ran a throwaway probe, not committed, over the real transcripts in ~/.claude/projects (counts and tag names only). Every user record that starts with a known tag matched: 115 commands, 16
    shell inputs, 16 shell outputs, 42 stdout, 458 task notices. None was missed and none gave an empty item.

  Step 3, done.
  - I wrote docs/adr/0028-command-tags.md: context, decision table, alternatives, consequences. The language linter found no problems.
  - I added one line or row each to docs/README.md (ADR table), docs/interfaces.md (the wrapper shapes, and that the caveat record and skill body are isMeta), docs/api.md (transcript item) and
    docs/architecture.md (transcript rules).
  - Check: scripts/format.sh --check passes. The Android testDebugUnitTest assembleDebug passes. The daemon suite passes.

  Deviations: none.

  Assumptions (also written under As built):
  - I used strings functions, no regexps.
  - bash-input, local-command-stdout and the shell output pair end at the first closing tag. A second closing tag in the text means the message is not recognized, so it shows raw.
  - A task notice uses <event> only when it has no <result>. A <result> or <event> with no closing tag means the notice is not recognized, so the body is never lost.
  - For shell output and task notices, each part loses its surrounding blank lines first. Then the joined text loses them once more, so an empty part leaves no stray newline.

  Notes:
  - An empty <bash-input></bash-input> would show ! . No real record has that shape, so the code does not handle it.
  - The phone check is still a manual step for the user: run scripts/install.sh (it restarts the daemon), then open a transcript that has a /council row.

  Commits (on main, not pushed):
  - 8696eb0 fix(daemon): show Claude Code commands as typed in the transcript. This holds the code, tests, ADR and docs.
  - 7483c89 docs: as-built note for command-tags. This holds only plan.md.

  The other task-folder files are still untracked and unchanged.

  STATUS: done

  END IMPLEMENT implement
