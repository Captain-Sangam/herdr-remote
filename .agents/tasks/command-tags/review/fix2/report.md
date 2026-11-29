⏺ IMPLEMENT command-tags-impl fix2

  Finding 1 is now fully fixed.

  Change:
  - A task notice is not recognized if its body holds a </task-notification> before its first <task-notification>, or a </task-notification> and no <task-notification> at all. Such a body crosses from
    one notice into the next, so the message shows raw, as before.
  - A body that quotes a whole notice (open tag before close tag) is still recognized.

  Files changed:
  - daemon/transcript.go: the new check sits beside the one-notice count in the task-notice case of claudeWrapper.
  - daemon/transcript_test.go: a new row, "body across two notices", for the input from the fix check. It expects the raw item unchanged.

  Checks (all pass):
  - cd daemon && go test -run TestTranscriptClaude ./...: the new row passes, and the existing "result that quotes a notice" row still passes.
  - cd daemon && go test ./...: 84 s.
  - scripts/format.sh --check. I formatted both files with scripts/format.sh before the check.

  Commit: cb33497 fix(daemon): refuse a notice body that crosses a notice boundary. It is on main, not pushed, and nothing in .agents/tasks/command-tags/ was committed.

  END IMPLEMENT fix2
