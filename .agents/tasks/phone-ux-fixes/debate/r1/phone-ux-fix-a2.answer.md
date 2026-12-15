⏺ ROUND 1 phone-ux-fix-a2

  Position

  1. Final reply: app-only fix. After working ends, reload at about +1 s, +2 s and +4 s, plus one reload each time the screen starts.
  2. Tabs and spaces: two guarded POSTs that run herdr-app do tab.new or space.new. The phone sends an agent enum and a space id or a recent folder, never argv.
  3. Usage: app-only. Rename the windows and replace the clock time with a countdown.
  4. Questions: keep one guarded key per toggle. Add a checked flag and a Type-something option, show questions in a bottom sheet, and submit typed text as key plus one terminal.send with force: true.
  5. User text: the daemon unwraps one paste block and keeps the typed text around it. A whole <hc from> message becomes an item with a from field.

  Reasoning

  - Item 1, cause (inferred, not measured — I may not run an agent): the one reload at turn end reads a file that does not hold the last record yet.
    - The poll stops the moment working goes false, and a restart of the effect cancels a refresh in flight (ui/AgentScreen.kt:385-392).
    - Exactly one reload follows, on the turn change (ui/AgentViewModel.kt:143-147).
    - The daemon reads the file fresh with no cache and drops a partial last line (daemon/transcript.go:232-240, :743-748).
    - Merge and fold are ruled out: mergeTail keeps or replaces the page (AgentViewModel.kt:170-175), and every text shows (AgentScreen.kt:331-334).
    - A daemon change signal is a new API shape, and a permanent poll costs about 60 KiB each second (AgentScreen.kt:382).
  - Item 5, measured on the newest 400 transcripts: only multi-line pastes get the wrapper.
    - 453 wrapped records, all string content, one block each, 4-hex id, the id repeated in the close tag.
    - The five shortest have 5 to 8 lines (one is 30 characters). All 32 bare <hc from> messages are one line, up to 789 characters. So a phone message is wrapped when it has several lines; the exact line threshold is not established.
    - 440 are whole-message, 13 have typed text before or after, and 437 hold exactly one whole <hc from>.
    - Fix site: the string branch of claudeItems (transcript.go:366-378). Typed text shows as pre, inner, post in order, so no words are lost (ADR 0028's intent).
  - Item 4, multi-select: one key per toggle stays.
    - The hash covers the block (daemon/actions.go:363), which shows [ ] or [✔] (docs/interfaces.md:131), so each toggle gives a new hash.
    - The consumed marker and the applied check already depend on that (actions.go:513-516, :570).
    - A set of keys would press keys 2 to n on screens the user never saw, and breaks SR-6 (docs/product.md:166).
  - Item 4, text: Send hardcodes force: false (daemon/hc.go:513-517), and hc refuses a blocked program (interfaces.md:35). So text needs force: true, a new ADR.
    - The hazard is the Enter that terminal.send presses: on a permission prompt it would confirm "1. Yes".
    - So it runs inside handleDecision, under the terminal lock, after the guarded digit, and only after a fresh read shows the same turn, kind question and the text-field marker.
    - parseQuestion drops the option today (actions.go:284).
  - Item 2: hc is not used, so allowedMethods (hc.go:45-53) does not change.
    - The runner already executes herdr-app with fixed arguments (daemon/run.go:132-133).
    - recent is a list of 20 {name, folder} (checked with herdr-app ls).
    - /v1/spaces returns an array (daemon/state.go:382), so the recent list needs its own endpoint.
  - Item 3: resets_at is already in the response (daemon/usage.go:34-38). Only displayName and resetTime change (ui/UsagePanel.kt:396-405).

  Outline

  Order: 5, 1, 3 (independent), then 4, then 2. Items 4 and 2 each get an ADR.

  - Item 5: daemon/transcript.go and tests, optional from on the item, app label "t1zq ›", ADR 0028 amended.
    - Invariant: exactly one open tag and one close tag with the same id. Any miss shows raw text.
  - Item 1: AgentScreen.kt trailing reloads.
    - Fails toward a late reply, at most about 4 s, or until the screen starts again.
    - Verify with a probe agent: log the file size at the turn event and 2 s later. That also measures the cause.
  - Item 3: UsagePanel.kt, a unit test for "resets in 2 h 14 min", FR-16 and design/usage.html.
    - "5h" becomes "Current session", "7d" becomes "Current week", other names stay.
    - Stale and Reset states stay.
  - Item 4: probe first for the screen after the Type-something digit, and for whether Enter submits.
    - Daemon: checked and input on options, text on /decision (cleaned, one line, capped), valid only with the fresh input key.
    - App: ModalBottomSheet for questions. Permissions stay inline.
    - Any failed check refuses before the send. The result is outcome_unknown after it.
    - Docs: FR-12, ADR 0021, ADR 0003, a new ADR.
  - Item 2:
    - GET /v1/recent
    - POST /v1/spaces/{id}/tabs {request_id, agent, message?}
    - POST /v1/spaces {request_id, folder, agent, message?}
    - Constraints:
      - agent maps to the constant argv claude or codex.
      - The space id must be in a fresh ls and local. The daemon takes the folder from ls.
      - A new-space folder must equal a fresh recent[].folder.
      - message goes through cleanMessage with the 4000 limit (actions.go:583, :21).
      - focus is false.
    - Guard: request id, rate limit, and audit lines before and after, as handleMessage does (actions.go:621-661).
    - Fails closed to 400, 409 or 503. A timeout is outcome_unknown and is never retried.
    - Docs: SR-2, new FRs, ADR 0003 consequences, ADR 0016, a new ADR.
  - On the phone: adb screenshots of each item, with no lock or reboot.

  Assumptions

  - Claude Code flushes the transcript after it reports the status; not measured.
  - The Type-something digit leaves a detectable marker on screen; the probe decides. If not, the text answer stays on "Chat about this".
  - herdr-app do takes its arguments as documented in herdr-app commands; I did not run it.
  - Plain codex runs in daemon mode, so its tab shows terminal text (interfaces.md:190-191).
  - iOS ignores from and shows those messages as "you".

  Confidence

  72

  END ROUND 1
