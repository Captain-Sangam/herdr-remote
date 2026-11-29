• ROUND 1 command-tags-a1

  Position.

  Normalize complete, recognized Claude Code command envelopes in the daemon’s user-string path, before its ordinary text return (daemon/transcript.go:366). Preserve payload bytes, use existing item
  kinds, and leave uncertain input unchanged. Commands become user text; local and shell output become tool results. Preserve full output rather than introducing truncation through reclassification.

  Reasoning.

  The leak comes from returning string content unchanged (daemon/transcript.go:370). A single normalization helper there covers the approved shapes without changing block parsing (daemon/
  transcript.go:372) or Codex parsing (daemon/transcript.go:441).

  Existing kinds suffice: Android and Swift fold non-text items (android/app/src/main/java/dev/herdrremote/ui/AgentScreen.kt:328; ios/Core/Sources/Core/Texts.swift:96). Android labels user/text as
  “you” and tool_result as output, rendering the latter literally (android/app/src/main/java/dev/herdrremote/ui/AgentScreen.kt:627, android/app/src/main/java/dev/herdrremote/ui/AgentScreen.kt:645).
  Thus these mappings need no client changes.

  There is one contract conflict: string text is currently uncut, whereas block tool results call cut (daemon/transcript.go:370, daemon/transcript.go:392). That helper counts bytes and preserves rune
  boundaries (daemon/transcript.go:317). Applying it to newly classified output would violate “nothing … is lost.” Keep these bodies complete; retain existing limits elsewhere.

  Outline.

  1. Add table-driven fixtures in daemon/transcript_test.go, alongside the existing HTTP fixture that checks role, kind, text and timestamps (daemon/transcript_test.go:116, daemon/
     transcript_test.go:149). Specify these mappings:

      Shape                        Role / kind         Text
     ━━━━━━━━━━━━━━━━━━━━━━━━━━━  ━━━━━━━━━━━━━━━━━━  ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
      Skill/custom command         user/text           Command-name plus one space plus nonempty args
     ───────────────────────────  ──────────────────  ────────────────────────────────────────────────
      Missing args tag             user/text           Command-name alone
     ───────────────────────────  ──────────────────  ────────────────────────────────────────────────
      Built-in command             user/text           Same rule; empty args adds no space
     ───────────────────────────  ──────────────────  ────────────────────────────────────────────────
      Local-command stdout         user/tool_result    Exact body
     ───────────────────────────  ──────────────────  ────────────────────────────────────────────────
      Meta caveat or skill body    No item             Existing exclusion
     ───────────────────────────  ──────────────────  ────────────────────────────────────────────────
      Bash input                   user/text           !  plus exact input body
     ───────────────────────────  ──────────────────  ────────────────────────────────────────────────
      Bash stdout/stderr           user/tool_result    One item per nonempty stream, in source order

     Empty output means no item; whitespace-only output remains intact. A system stdout record remains excluded by the existing role gate (daemon/transcript.go:361). Every emitted item retains the
     record timestamp, parsed at daemon/transcript.go:364.

  2. Implement a small whole-envelope recognizer in daemon/transcript.go. Return recognition separately from items, so recognized empty output cannot fall through to raw text. Invoke it only for non-
     meta user strings after the existing gate (daemon/transcript.go:361).

     Accept command-message then command-name, or the reverse, followed by optional command-args. Require both identifying tags and a nonempty slash-prefixed command name. Accept indentation and
     whitespace between wrappers. Treat bodies as opaque strings: preserve multiline args, markdown, whitespace, <, and &; perform no XML entity decoding or recursive stripping. Support stdout and
     stderr individually or together.

     Require complete consumption, unique expected fields and intact delimiters. Malformed, duplicate, unknown or ambiguous envelopes fall back to the original text. A message quoting <command-name>,
     a lone complete command-name element, prose containing tags, or a fenced example remains unchanged. This favors visible unfamiliar syntax over silent content loss.

  3. Keep exclusions and unrelated behavior intact: meta/system filtering (daemon/transcript.go:361), block handling (daemon/transcript.go:384), timestamps, and paging. Empty normalized records use
     existing page-back behavior; an entirely itemless file still falls back to terminal text (daemon/transcript.go:539, daemon/transcript.go:509).

  4. Verify every mapping, both orders, missing/empty/multiline args, both output streams, empty and whitespace bodies, Unicode, outputs exceeding 2,000 bytes, literal payload tags, malformed
     envelopes, and unchanged assistant/block text. Extend the endpoint fixture, then run the targeted TestTranscriptClaude tests. This round used inspection only.

  5. Add a new ADR for conservative recognition and the lossless-output exception. Update docs/interfaces.md:163, the blanket truncation statements at docs/api.md:51 and docs/architecture.md:219, and
     register the ADR in docs/README.md.

  Assumptions.

  • Exact original spacing between command name and arguments is unavailable; reconstruction uses the brief’s displayed convention.

  • A user-authored string identical to a complete recognized envelope is indistinguishable using the fields currently parsed (daemon/transcript.go:353).

  • Existing Android markdown rendering remains acceptable; literal display parity for markdown arguments is outside this daemon-only fix (android/app/src/main/java/dev/herdrremote/ui/
    AgentScreen.kt:646).

  • ADR 0009 and architecture were checked only to verify fallback and truncation policy; no real transcripts were inspected.

  Confidence.

  93

  END ROUND 1
