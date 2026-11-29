# Checklist

Plan: `.agents/tasks/command-tags/plan.md`. Diff: base 14601985 to HEAD 7483c89.

| Row | Promise | Where to look |
| --- | ------- | ------------- |
| Step 1 | A pure helper `(kind, text, ok)`, called in the string branch of `claudeItems` for `user` records only, with the parse rules of step 1 | `daemon/transcript.go` `claudeItems`, `claudeWrapper` and its helpers |
| Step 2 | Table-driven test with the rows step 2 lists, role, kind, text and at least one ts check | `daemon/transcript_test.go` `TestTranscriptClaudeWrappers` |
| Step 3 | ADR 0028, README row, interfaces.md, api.md, architecture.md lines | `docs/` |
| AC 1 | Skill command gives `user` `text` `/name args` | helper, command case |
| AC 2 | No args tag or empty args gives `/name`, no trailing space | helper, command case |
| AC 3 | Built-in command order and indentation gives the same | helper, command case |
| AC 4 | Multi-line args kept as written; args that quote a full name pair still recognized | helper, `span` |
| AC 5 | Non-empty local-command-stdout gives `user` `tool_result`, cut to 2000 | helper |
| AC 6 | bash-input gives `user` `text` `! <command>`, trimmed | helper |
| AC 7 | bash-stdout then bash-stderr gives one `tool_result`, non-empty parts joined, cut | helper |
| AC 8 | task-notification with summary gives summary then result or event text, cut | helper, notice case |
| AC 9 | Empty output or empty notice gives no item | `claudeItems` call site |
| AC 10 | Quoted tags, text before or after, broken wrapper, lone command-name: unchanged | helper fallthrough |
| AC 11 | Assistant strings, block content unchanged; isMeta dropped; ts kept | `claudeItems` |
| AC 12 | The three checks pass | orchestrator runs them |
