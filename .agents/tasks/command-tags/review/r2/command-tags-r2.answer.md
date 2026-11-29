⏺ ROUND 2 command-tags-r2

  Finding 1 (two notices, my r2-2): fixed, with one residual shape
  - daemon/transcript.go:434-438 counts the notice tags in the message without its body, and refuses any count other than one.
  - Two plain notices, a plain one with a result one (either order), and a result one with an event one all show raw now.
  - Residual: two notices that both have <result> (or both <event>) still match as one. span at transcript.go:434 takes the first <result> to the last </result>, so it removes the first close tag and
    the second open tag before the count.
    - The item is summary A, then result A, the raw tags and header of notice B, and result B, cut to 2000.
    - Nothing is dropped before the cut, but raw tags show in the body.
  - This shape cannot be told apart from one report that quotes a whole notice, which the comment at transcript.go:435 allows on purpose. Likelihood 1 (0 of 452 real notices), severity 2. I would
    accept it and not raise a new finding.

  Finding 2 (command name nested in its message): fixed
  - transcript.go:415-419 reads the message before the name is removed, and refuses a name or message that contains <.
  - <command-message>see <command-name>/help</command-name> now</command-message> gives a message with < in it, so the record shows raw.
  - The reverse nesting (a message inside the name) fails the same check through the name.
  - No regression for real shapes: a real name or message holds no <.

  Finding 3 (notice body search, my r2-1): fixed
  - transcript.go:428-434 searches only the text after </summary>, and takes whichever of <result> or <event> opens first.
  - My input A (an event that quotes <result>x</result>) now gives the whole event text.
  - My input B (a summary that quotes <result>) now matches with the summary alone.

  The targeted test go test -run TestTranscriptClaude ./... passes at 9cf26da.

  END ROUND 2
