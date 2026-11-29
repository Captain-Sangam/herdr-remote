⏺ ROUND 1 command-tags-r4

  Nothing material found. Three low findings follow; none loses user text.

  Evidence base. I ported claudeWrapper to a throwaway script outside the tree and ran it over every non-isMeta user string record in ~/.claude/projects (tag shapes only).
  - All 654 records that start with a known wrapper tag matched: 464 task notices, 116 commands, 42 local-command-stdout, 16 bash-input, 16 bash-stdout.
  - None gave an empty item.
  - The only unmatched records start with <pasted_content> or <hc>, which are out of scope.
  - No block-content record has a text block that starts with a wrapper tag.
  - 8 results exceed 2000 bytes (7 notices, 1 shell output) and are cut, as decision 4 says.
  - go test -run TestTranscriptClaude ./... passes (cached result).

  Findings

  command-tags-r4-1: daemon/transcript.go:427-428
  - Evidence: <task-notification><summary>Background command "grep '</summary>' x" completed</summary></task-notification> gives the tool_result Background command "grep '. The summary ends at the
    first </summary>, the rest falls into tail, and the count check at transcript.go:437 still passes, so the match succeeds with a truncated line.
  - The test row "summary that quotes result" (daemon/transcript_test.go, TestTranscriptClaudeWrappers) covers a quoted <result>, not a quoted </summary>.
  - Likelihood 1: needs a background command whose command line holds a literal </summary>. Plausible only when someone greps this parser in the background; 0 of 464 real notices.
  - Severity 2: a harness line is cut short on a match, instead of failing open. No user text is lost.
  - Label: implementation defect. Disposition: new.
  - Fix: return not recognized when the text outside the body holds a second </summary>.

  command-tags-r4-2: daemon/transcript.go:446-456
  - Evidence: <local-command-stderr>Error: …</local-command-stderr> matches no branch and shows raw in the "you ›" row. The plan's shape table (plan.md:33-43) and docs/interfaces.md do not list this
    tag.
  - Likelihood: unknown. No record on this Mac starts with it; the tag name appears once, quoted inside a paste. I assume it is what Claude Code writes when a built-in command fails, but did not
    confirm that.
  - Severity 2: raw tags, which is the behaviour before the change.
  - Label: plan drift. Disposition: new.
  - Fix: accept local-command-stderr in the local-command-stdout branch at transcript.go:449, after confirming the shape with a real record.

  command-tags-r4-3: android/app/src/main/java/dev/herdrremote/ui/AgentScreen.kt:646
  - Evidence: <bash-input>ls **/*.go **/*.kt</bash-input> becomes the user text item ! ls **/*.go **/*.kt (transcript.go:447). TranscriptRow sends every non-terminal text item through markdown, so the
    ** pairs go and the middle shows bold. A command with backticks loses them the same way.
  - Likelihood 2: needs shell input or command args with paired ** or backticks.
  - Severity 2: the row does not show the command as typed, which is the stated goal. The raw text got the same markdown before the change, so this is not a regression.
  - Label: implementation defect, in the app and outside this diff. Disposition: new.
  - Fix: none in this change; note it in ADR 0028 as a known limit, or defer it to the app.

  Outside-scope one-liner: ADR 0028 says "2000 characters" while cut counts bytes (transcript.go:317-326). docs/api.md:51 already uses the same wording, so the docs are consistent with each other.

  Checked and found correct

  - Fail-open on mixed messages. Notice then text, text then notice, two notices with text between, summary-only notice followed by a notice with a result, and event notice followed by a result notice
    all return not recognized (transcript.go:426, 437-441).
  - Joins. trimBlank at transcript.go:444 and 454 drops the newline when one part is empty and keeps the first line's indent.
  - Paging. A wrapper record that gives no item behaves like an isMeta record in filePage (transcript.go:629-655).
  - Fold. fold (AgentScreen.kt:328-338) puts the new tool_result items in a steps run. StepsRow (AgentScreen.kt:565-570) never sees an empty text, because claudeItems drops it at
    transcript.go:369-371.
  - Other consumers. claudeItems has one caller (transcript.go:598).

  Completeness

  ┌───────────┬─────────────┬────────────────────────────────────────────────────────────────────────────────────────┐
  │    Row    │   Status    │                                        Evidence                                        │
  ├───────────┼─────────────┼────────────────────────────────────────────────────────────────────────────────────────┤
  │ Step 1    │ Delivered   │ transcript.go:367-374, 409-501; the amended rules are at 419 and 437-441               │
  ├───────────┼─────────────┼────────────────────────────────────────────────────────────────────────────────────────┤
  │ Step 2    │ Delivered   │ TestTranscriptClaudeWrappers has every listed row; each checks role, kind, text and ts │
  ├───────────┼─────────────┼────────────────────────────────────────────────────────────────────────────────────────┤
  │ Step 3    │ Delivered   │ docs/adr/0028-command-tags.md, and the README, interfaces, api and architecture lines  │
  ├───────────┼─────────────┼────────────────────────────────────────────────────────────────────────────────────────┤
  │ AC 1 to 3 │ Delivered   │ transcript.go:412-425; rows "command", "built-in command", "no args tag"               │
  ├───────────┼─────────────┼────────────────────────────────────────────────────────────────────────────────────────┤
  │ AC 4      │ Delivered   │ span at transcript.go:483-494; row "multi-line args"                                   │
  ├───────────┼─────────────┼────────────────────────────────────────────────────────────────────────────────────────┤
  │ AC 5      │ Delivered   │ transcript.go:449-450; row "long stdout"                                               │
  ├───────────┼─────────────┼────────────────────────────────────────────────────────────────────────────────────────┤
  │ AC 6      │ Delivered   │ transcript.go:446-447, with the accepted empty-input issue                             │
  ├───────────┼─────────────┼────────────────────────────────────────────────────────────────────────────────────────┤
  │ AC 7      │ Delivered   │ transcript.go:452-455                                                                  │
  ├───────────┼─────────────┼────────────────────────────────────────────────────────────────────────────────────────┤
  │ AC 8      │ Delivered   │ transcript.go:426-444, with finding 1 as an edge                                       │
  ├───────────┼─────────────┼────────────────────────────────────────────────────────────────────────────────────────┤
  │ AC 9      │ Delivered   │ transcript.go:369-371, with the accepted non-ASCII whitespace issue                    │
  ├───────────┼─────────────┼────────────────────────────────────────────────────────────────────────────────────────┤
  │ AC 10     │ Delivered   │ transcript.go:419, 441, 457, with the accepted residue                                 │
  ├───────────┼─────────────┼────────────────────────────────────────────────────────────────────────────────────────┤
  │ AC 11     │ Delivered   │ transcript.go:361, 367; rows "assistant string", "meta", "block content"               │
  ├───────────┼─────────────┼────────────────────────────────────────────────────────────────────────────────────────┤
  │ AC 12     │ Not checked │ I ran only the targeted test, as instructed                                            │
  └───────────┴─────────────┴────────────────────────────────────────────────────────────────────────────────────────┘

  END ROUND 1
