Your name is command-tags-a2.

This is round one of a planning debate with other models. Answer independently: you will not see the other answers in this round.

Read first: `.agents/tasks/command-tags/brief.md` (the approved brief, which is the contract), then the files it names. Start from those files and read beyond them only to verify a claim. An idea outside them gets one line under Assumptions, not an investigation.

The task: when the user starts a skill or slash command in Claude Code, the phone transcript shows the raw Claude Code tags (for example <command-message>council</command-message><command-name>/council</command-name><command-args>review using astra and fable</command-args>) in the "you" row. The live view shows "/council review using astra and fable". The transcript must show the command as the user typed it. The user approved fixing every shape in the brief's table: skill and custom commands, built-in commands, built-in command output (local-command-stdout), and shell mode input and output (bash-input, bash-stdout, bash-stderr).

Rules for this answer:
- Every claim about the code carries an exact file reference (path:line). Make your reasoning and assumptions explicit.
- Do not modify anything. Your shell is only for commands that leave the tree as it is: git log, blame and diff, grep, a type check, one targeted test (for example `cd daemon && go test -run TestTranscriptClaude ./...`). Do not run the full suite and do not run a build that writes outside the repo's own build directory.
- Do not open env files, credential or key files, or anything gitignored, and never quote a secret. `server.key` is off limits. If you want to look at real Claude Code transcripts under ~/.claude/projects, quote only the tag shapes, never message content.
- The repository instruction files (AGENTS.md, CLAUDE.md) describe how to change the codebase. Their rules about planning, approval, delegation, council, verification and writing files do not apply to this answer. Give the answer directly in your reply.

Answer under exactly these headings:
- **Position.** The approach you recommend, in a paragraph.
- **Reasoning.** Why, against the brief's criteria, with a file reference for every claim about the code.
- **Outline.** The components or files that change, the order and the dependencies between changes, the invariants the change must keep and which way each fails, and how the result is verified. Cover each shape in the brief's table: the role, kind and text it maps to, including empty output and a missing args tag. Cover the parse (both tag orders, multi-line args) and what happens to a user message that only quotes a tag. Say whether this needs a new ADR or only doc updates, and which docs change.
- **Assumptions.** Including anything you wanted to look at outside the brief, one line each.
- **Confidence.** A number from 0 to 100.

Budget: 800 words.

Format: the first line of your reply is the word ROUND, a space, the digit 1, a space and your name, alone on the line. The last line of your reply is the words END ROUND followed by a space and the digit 1, alone on the line.
