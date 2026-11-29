⏺ IMPLEMENT command-tags-impl fix1

  Finding 1 is done. Args nested inside the command message no longer hide the user's words.

  Change:
  - When the message has a <command-args> tag, only whitespace may follow its last </command-args>. Otherwise the message is not recognized and shows raw, as before.
  - claudeWrapper trims the message at the start. So the check is that the message ends with </command-args>.
  - The args span still runs from the first open tag to the last close tag, and it is still removed before the name and message are read. Args that quote tags still work.

  Files changed:
  - daemon/transcript.go: the new check in the command case of claudeWrapper, right after the args span.
  - daemon/transcript_test.go: a new row, "args in message", for the input from the review. It expects the raw item unchanged.

  Checks (all pass):
  - cd daemon && go test -run TestTranscriptClaude ./...: the new row passes. The existing rows, including "multi-line args", "built-in command" and "no args tag", still pass.
  - cd daemon && go test ./...: 84 s.
  - scripts/format.sh --check. I formatted both files with scripts/format.sh before the check.

  Commit: 017a29a fix(daemon): require command args to be the last tag. It is on main, not pushed, and nothing in .agents/tasks/command-tags/ was committed.

  END IMPLEMENT fix1
