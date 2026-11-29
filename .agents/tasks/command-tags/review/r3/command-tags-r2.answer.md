⏺ ROUND 3 command-tags-r2

  Finding 1: fixed

  - daemon/transcript.go:438-441 refuses a notice whose body holds a </task-notification> before its first <task-notification>, or a close with no open.
  - Two notices that both carry <result> (or both <event>): the span from the first open tag to the last close tag starts inside notice A. The first notice tag in the body is then A's close. crosses
    is true, and the message shows raw.
  - The other pairs (two plain notices, plain with result in either order, result with event): the count check at transcript.go:437 still refuses them.
  - No regression for a report that quotes a whole notice: the quoted open tag comes before the quoted close tag, so crosses is false and the notice still matches as one.
  - Real shapes: a body with no notice tags gives c < 0, so crosses is false. The 452 real notices keep their result.

  One contrived shape still matches as one: result A quotes a lone <task-notification> open tag, and a second result notice follows in the same message. It needs two unseen conditions at once, so I do
  not raise it.

  The targeted test go test -run TestTranscriptClaude ./... passes at cb33497.

  END ROUND 3
