⏺ ROUND 1 command-tags-r2

  No material defect found. The three findings below are low severity, and none loses text that the user wrote. A scan of the 400 newest transcript files (tag shapes only) found no record that the
  code mishandles. The targeted test go test -run TestTranscriptClaude ./... passes.

  Findings

  command-tags-r2-1: a notice picks its body by a whole-message search
  - Path: daemon/transcript.go:427-429
  - Evidence: <result> is searched in the whole notice, including the summary and the event text.
    - Input A: <task-notification><task-id>m</task-id><summary>Monitor event: log</summary><event>a <result>x</result> b</event></task-notification>. Result: Monitor event: log\nx. The event text a
      and b is dropped.
    - Input B: the same with only <result> in the event, or a shell notice whose summary quotes a command such as grep "<result>" transcript.go. Result: ok3 is false and the notice shows raw.
  - Likelihood: 2. It needs a monitor or background command whose output or description contains the literal <result>. This repo now holds that literal in code, tests and docs. 0 of 88 real result and
    event notices have it.
  - Severity: 3. Input A silently loses part of the monitor output (harness text, not user text). Input B only shows raw tags.
  - Label: implementation defect.
  - Disposition: new.
  - Fix: search only after </summary>, and take whichever of <result> or <event> opens first.

  command-tags-r2-2: two notices in one message count as one wrapper
  - Path: daemon/transcript.go:424-427
  - Evidence: the check is only a prefix and a suffix.
    - Input: <task-notification>…<summary>A</summary></task-notification>\n<task-notification>…<summary>B</summary></task-notification>. Result: one item A. Notice B disappears.
    - With results in both, the body runs from the first <result> to the last </result>, so it includes the <usage> and header text between them.
    - Any text between the two notices is also lost. This contradicts decision 2 (plan section 3), which requires one wrapper.
  - Likelihood: 1. All 452 real notices are one per record. It needs Claude Code to batch notices into one string, which is not seen.
  - Severity: 3. A notice is silently lost.
  - Label: implementation defect.
  - Disposition: new.
  - Fix: return not recognized when strings.Count(s, "<task-notification>") != 1.

  command-tags-r2-3: <local-command-stderr> is not a known wrapper
  - Path: daemon/transcript.go:439
  - Evidence: <local-command-stderr>Error…</local-command-stderr> still shows raw in the "you ›" row. The plan's shape table (section 2) does not list it.
  - Likelihood: unknown. 0 in the 400 files scanned. That Claude Code writes this tag for a failed built-in command is from memory, not checked here.
  - Severity: 2. Raw tags, as before the change.
  - Label: plan drift.
  - Disposition: new.
  - Fix: accept local-command-stderr in the same branch as local-command-stdout.

  Edge cases checked, no finding

  - Fail-open, command: takeTag needs exactly one pair of each tag, and the rest must be whitespace (transcript.go:414-417). Text before, after or between the tags gives the raw item.
  - Args: span takes the first open to the last close (transcript.go:472-482), so quoted pairs and a quoted </command-args> stay inside the args.
  - Empty output: trimBlank("") gives "", and the call site returns no item (transcript.go:369-371).
  - Cut: cut steps back off continuation bytes (transcript.go:317-327), so the cut is on a rune boundary.
  - Paging: cursors are by record, and filePage pages back until it has an item (transcript.go:611-637). A record that now gives no item behaves like an isMeta record.
  - Callers: claudeItems has one caller (transcript.go:588).
  - Real shapes: 364 plain, 44 result and 44 event notices; 108 commands in both orders, 1 with no args tag; 42 stdout; 15 shell input and 15 output. All are string content and fit the parser. No
    block-content record that is not isMeta holds a wrapper.

  Completeness

  ┌───────────┬──────────────┬───────────────────────────────────────────────────────────────────────────────┐
  │    Row    │    Status    │                                   Evidence                                    │
  ├───────────┼──────────────┼───────────────────────────────────────────────────────────────────────────────┤
  │ Step 1    │ Delivered    │ transcript.go:367-374, 409-449; pure, user records only                       │
  ├───────────┼──────────────┼───────────────────────────────────────────────────────────────────────────────┤
  │ Step 2    │ Delivered    │ transcript_test.go:163-224; 27 rows, every row checks ts                      │
  ├───────────┼──────────────┼───────────────────────────────────────────────────────────────────────────────┤
  │ Step 3    │ Delivered    │ ADR 0028, and lines in docs/README.md, interfaces.md, api.md, architecture.md │
  ├───────────┼──────────────┼───────────────────────────────────────────────────────────────────────────────┤
  │ AC 1 to 3 │ Delivered    │ transcript.go:412-423; rows "command", "built-in command", "no args tag"      │
  ├───────────┼──────────────┼───────────────────────────────────────────────────────────────────────────────┤
  │ AC 4      │ Delivered    │ span; row "multi-line args"                                                   │
  ├───────────┼──────────────┼───────────────────────────────────────────────────────────────────────────────┤
  │ AC 5      │ Delivered    │ transcript.go:439-440; rows "stdout", "long stdout"                           │
  ├───────────┼──────────────┼───────────────────────────────────────────────────────────────────────────────┤
  │ AC 6      │ Delivered    │ transcript.go:436-437                                                         │
  ├───────────┼──────────────┼───────────────────────────────────────────────────────────────────────────────┤
  │ AC 7      │ Delivered    │ transcript.go:442-445                                                         │
  ├───────────┼──────────────┼───────────────────────────────────────────────────────────────────────────────┤
  │ AC 8      │ Partial      │ transcript.go:424-434; holds for real shapes, see r2-1 and r2-2               │
  ├───────────┼──────────────┼───────────────────────────────────────────────────────────────────────────────┤
  │ AC 9      │ Delivered    │ transcript.go:369-371; rows "empty stdout", "both empty", "empty notice"      │
  ├───────────┼──────────────┼───────────────────────────────────────────────────────────────────────────────┤
  │ AC 10     │ Delivered    │ The six not-recognized rows                                                   │
  ├───────────┼──────────────┼───────────────────────────────────────────────────────────────────────────────┤
  │ AC 11     │ Delivered    │ Rows "assistant string", "meta", "block content"                              │
  ├───────────┼──────────────┼───────────────────────────────────────────────────────────────────────────────┤
  │ AC 12     │ Not verified │ Only the targeted test was run, as the rules require                          │
  └───────────┴──────────────┴───────────────────────────────────────────────────────────────────────────────┘

  END ROUND 1
