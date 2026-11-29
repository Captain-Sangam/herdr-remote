⏺ IMPLEMENT command-tags-impl fix1

  I fixed all three findings in the order you gave: 3, then 1, then 2. Each has its own commit on main, nothing is pushed, and nothing in the task folder was committed. Each fix changed only
  daemon/transcript.go and daemon/transcript_test.go.

  Finding 3: done.
  - Change: the code now looks for the body only in the text after the first </summary>. It takes whichever of <result> or <event> opens first there, up to the last matching close tag. A body with no
    close tag is still not recognized.
  - New test rows:
    - "event that quotes result" keeps a <result>x</result> b in full.
    - "summary that quotes result" is now recognized and shows its summary.
  - Check: go test -run TestTranscriptClaude ./... passes.

  Finding 1: done.
  - Change: after the body is removed, the rest of the message must hold exactly one <task-notification> and exactly one </task-notification>. Otherwise the message shows raw, as before.
  - New test rows:
    - "two notices" (the input from the review) stays unchanged.
    - "result that quotes a notice" is still recognized with its full body.
  - Check: go test -run TestTranscriptClaude ./... passes.

  Finding 2: done.
  - Change: a command is not recognized when the name value or the message value holds <. The code reads the message value before it removes the name tag. If it read it after, the nested name would
    already be gone and the < check would miss it. The extra ok4 result confirms that the message tag is still there once the name tag is removed.
  - New test row: "name in message" stays unchanged.
  - Checks:
    - go test -run TestTranscriptClaude ./... passes.
    - go test ./... passes (84 s).
    - scripts/format.sh --check failed the first time, on the alignment of the new test table. I ran scripts/format.sh daemon/transcript_test.go, and after that the check passed and the Claude tests
      passed again.

  Commits:
  - ba75fbf fix(daemon): read a task notice's body after its summary
  - cae7ed9 fix(daemon): match one task notice per message
  - 9cf26da fix(daemon): refuse a command name nested in its message

  END IMPLEMENT fix1
