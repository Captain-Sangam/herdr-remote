# Completeness matrix (orchestrator's first opinion; not shown to reviewers in round one)

| Row | Status | Evidence |
| --- | ------ | -------- |
| Step 1 | delivered | `claudeWrapper`, `cutTag`, `takeTag`, `span`, `trimBlank` in `daemon/transcript.go`; call in `claudeItems` for `user` strings |
| Step 2 | delivered | `TestTranscriptClaudeWrappers`, 33 rows, each checks role, kind, text, ts |
| Step 3 | delivered | ADR 0028 and the four doc lines |
| AC 1 to 8, 11 | delivered | test rows per review.md section 8 |
| AC 9 | delivered, known issue | non-ASCII whitespace |
| AC 10 | delivered, known residue | nested quoted notice across two notices |
| AC 12 | to run | orchestrator |

Changes no plan step explains: none (the review fixes are explained by the plan's Review section).
