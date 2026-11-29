⏺ ROUND 1 command-tags-a2

  Position. Add one pure function in the daemon, claudeWrapped(text) (kind, text string, ok bool), and call it only in the string-content branch of claudeItems for type: "user" records. It recognizes
  a record only when the whole trimmed string is one known wrapper shape. A command becomes a user text item /name args. Shell input becomes a user text item ! cmd. Command output and shell output
  become user tool_result items, so they fold. An empty output is dropped. Anything that does not match the whole string stays as it is today. No app change, no new kind or role, no ADR.

  Reasoning.
  - One place. claudeItems is the only Claude parser (daemon/transcript.go:349, selected at transcript.go:493). The leak is the string branch, which copies text unchanged (transcript.go:366-371). Both
    apps show item text as sent: Android fold (android/app/src/main/java/dev/herdrremote/ui/AgentScreen.kt:328) and the row (AgentScreen.kt:622-649); iOS fold (ios/Core/Sources/Core/Texts.swift:96).
  - Matches the live view. A user text item gets the "you ›" label (AgentScreen.kt:629), so /council review using astra and fable reads as typed.
  - Existing kinds carry every shape. fold puts any non-text item in the steps run (AgentScreen.kt:331-335), and tool_result gets the ⎿ label (AgentScreen.kt:631). StepsRow copes with a run with no
    tool_call: it counts steps.size and shows the last step's first line (AgentScreen.kt:567-570). user tool_result is already the pairing used for tool results (transcript.go:392). So the non-goal
    "no new kinds" holds.
  - Nothing lost. Only the wrapper goes. Output is cut with cut(…, resultCut) like every other tool result (transcript.go:392), matching docs/api.md:51.
  - Scope guard. Array-content text blocks (transcript.go:385-388) and assistant strings are untouched. Every shape in the brief is a string-content user record.

  Outline.

  1. daemon/transcript.go: add claudeWrapped plus three package-level regexps, all (?s). Call it at transcript.go:370, when r.Type == "user", before the plain return.

  ┌─────────────────────────────────────────┬───────────────────┬─────────────────────────────────────────────────────────────────────────┐
  │                  Shape                  │    Role, kind     │                                  Text                                   │
  ├─────────────────────────────────────────┼───────────────────┼─────────────────────────────────────────────────────────────────────────┤
  │ Skill or built-in command with args     │ user, text        │ name + " " + TrimSpace(args)                                            │
  ├─────────────────────────────────────────┼───────────────────┼─────────────────────────────────────────────────────────────────────────┤
  │ No args tag, or empty args              │ user, text        │ name alone, no trailing space                                           │
  ├─────────────────────────────────────────┼───────────────────┼─────────────────────────────────────────────────────────────────────────┤
  │ local-command-stdout                    │ user, tool_result │ inner text, cut to resultCut                                            │
  ├─────────────────────────────────────────┼───────────────────┼─────────────────────────────────────────────────────────────────────────┤
  │ bash-input                              │ user, text        │ "! " + inner                                                            │
  ├─────────────────────────────────────────┼───────────────────┼─────────────────────────────────────────────────────────────────────────┤
  │ bash-stdout + bash-stderr               │ user, tool_result │ stdout and stderr, each trimmed; non-empty parts joined with \n         │
  ├─────────────────────────────────────────┼───────────────────┼─────────────────────────────────────────────────────────────────────────┤
  │ Any output that is empty after the trim │ none              │ record returns nil, like the empty-string rule at transcript.go:367-369 │
  └─────────────────────────────────────────┴───────────────────┴─────────────────────────────────────────────────────────────────────────┘

  2. Parse.
     - Command: gate on ^<command-(name|message)> after TrimSpace. Then extract by tag name, not position: <command-name>(.*?)</command-name> and an optional <command-args>(.*)</command-args> (greedy,
       so args that contain markdown or a quoted tag survive). command-message is ignored, which covers both orders and both separators. My tag-only scan of the real transcripts showed \n, \n plus
       spaces, and no separator.
     - Accept only if name starts with / and nothing is left once the three tag spans are removed. Otherwise return ok=false.
     - Outputs and shell input: fully anchored, ^<local-command-stdout>(.*)</local-command-stdout>$, ^<bash-input>(.*)</bash-input>$,
       ^<bash-stdout>(.*?)</bash-stdout>\s*<bash-stderr>(.*)</bash-stderr>$.
     - A user message that quotes a tag in prose does not start with the tag, or leaves a remainder, so it passes through unchanged.
     - Known residual: a message that is exactly one wrapper and nothing else is rewritten. Only its wrapper is lost, so this is acceptable.
  3. Invariants and failure direction.
     - No match means today's behaviour: a raw tag is visible, nothing is lost. The parser fails open, never drops.
     - Only an empty output is dropped.
     - isMeta drop is unchanged (transcript.go:361).
     - Items keep the record ts.
     - Paging is not affected: one record still gives zero or one item.
  4. Tests. Add TestTranscriptClaudeCommandTags beside daemon/transcript_test.go:117, table-driven over: both orders, no args tag, empty args, multi-line args, stdout, empty stdout, bash-input, stdout
     with stderr, both empty, quoted tag in prose (unchanged), and an assistant string that holds a tag (unchanged). Verify with go test -run TestTranscriptClaude ./..., then the three checks, then
     one on-device look at a /council row.
  5. Docs, same commit, no ADR. This fixes parsing to meet the existing transcript intent and adds no kind, role or endpoint.
     - docs/interfaces.md:161-167: add the wrapper tag facts (shapes, both orders, isMeta caveat).
     - docs/api.md:49-53: one line saying a Claude command shows as typed, shell input as ! cmd, and their output as tool_result.

  Assumptions.
  - resultCut is 2000, inferred from the test at daemon/transcript_test.go:144 and docs/api.md:51; I did not open the constant.
  - The built-in shape with <command-args></command-args> always has a / name; my scan read tag boundaries only, not content.
  - Other leading tags I saw in user string records (task-notification, persisted-output, system-reminder, hc) are outside the brief's table and stay as they are; worth a follow-up question.
  - An output fold with no preceding tool_call reads acceptably as "1 step · first line"; I did not check on device.
  - The iOS transcript view, when built, keeps the same fold contract.

  Confidence. 86

  END ROUND 1
