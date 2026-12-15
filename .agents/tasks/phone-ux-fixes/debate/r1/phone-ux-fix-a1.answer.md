• ROUND 1 phone-ux-fix-a1

  ## Position

  Use one lifecycle-bound transcript refresh loop with slower idle polling. Add two tightly constrained Herdr creation operations behind one daemon endpoint. Restyle usage and calculate countdowns locally. Keep one guarded action per checkbox, with a separate guarded paste for a verified Claude text field. Parse complete paste
  envelopes in the daemon, preserving surrounding text and identifying agent senders.

  ## Reasoning

  Android paths below are relative to android/app/src/main/java/dev/herdrremote/.

  1. Final reply. The recorded sequence is done, then turn (daemon/testdata/events-probe.jsonl:39-40). Polling stops on done (ui/AgentScreen.kt:385-393). The turn triggers one independent fetch with no subsequent retry (ui/AgentViewModel.kt:140-182). The daemon snapshots file size and excludes incomplete records (daemon/
     transcript.go:224-240). Its test demonstrates that another fetch recovers the completed record (daemon/transcript_test.go:311-323). Merge retains every incoming item and folding exposes every text (ui/AgentViewModel.kt:41-48,169-179, ui/AgentScreen.kt:328-337). The proven defect is the absence of recovery from a stale final
     fetch. Write timing versus overlapping responses remains unproven. All 400 sampled files ended in newline. One delayed retry still assumes a maximum write delay.

  2. Creation. Layout parsing currently discards folders and recents (daemon/state.go:287-324). herdr-app commands confirms both operations accept explicit folders and separate argv and task arguments. tab.new defaults to the focused terminal's folder, so supply the selected space's folder explicitly. Preserve the fixed subprocess
     boundary (daemon/run.go:86-106,130-134).

  3. Usage. The existing API supplies everything (daemon/usage.go:34-38,96-100). Android already maintains Mac-adjusted time and schedules expiry (ui/UsagePanel.kt:135-149). Replace the absolute formatter (ui/UsagePanel.kt:396-405).

  4. Questions. Checkbox state contributes to the hash through the entire block (daemon/actions.go:294-300,348-363). Every toggle changes that block. Batching would authorize subsequent keys against unseen states and violate SR-6 (docs/product.md:165). terminal.send pastes and submits, refuses blocked programs without force, and
     cannot condition on blocked (docs/interfaces.md:35-38). A narrowly scoped force exception requires a new ADR.

  5. Wrappers. Among 400 recent transcripts, 453 non-meta user strings contained matching four-hex-ID paste pairs. 440 stood alone, 13 had surrounding text, 437 enclosed agent messages. Another 32 agent messages were unwrapped. Paste bodies included 41 single-line messages over 500 characters and one multiline message under 81.
     Origin metadata does not distinguish phone sends (docs/interfaces.md:38). No universal length or phone-origin rule follows.

  ## Outline

  1. Record decisions first. Amend scope, SR-2, SR-6/8, FR-5/12/16 (docs/product.md:65-71,143-154,161-168). Add ADRs amending 0003/0016 for creation, 0003/0010/0021 for text, and 0028 for envelopes. Update architecture, interfaces, API, testing, operations and design alongside implementation.

  2. Replace competing refresh triggers with immediate visible refresh, every second working, then 1/2/5-second idle intervals capped at five. Serialize fetches, preserve pagination and follow state. Test delayed append, reversed responses and resume. Verify repeated short and long phone turns without another send.

  3. Extend claudeItems (daemon/transcript.go:365-379) with anchored framing and matching IDs. Remove only framing newlines, preserve prefix/body/suffix verbatim. Recognize whole hc envelopes including sender IDs with display names. Return optional sender and render it before “you” (ui/AgentScreen.kt:624-632). Ambiguity returns raw
     text. Test malformed, quoted, mixed and nested cases on phone.

  4. Reuse UsageMeter (ui/UsagePanel.kt:326-375). Map 5h/7d to Current session/week, retain unknown names, bar, percentage and stale/reset states. Schedule countdown minute boundaries. Test expiry, skew and phone screenshots.

  5. Add local recent-folder tokens and POST /v1/launch. Resolve exactly one space ID or recent token against fresh layout. Reject stale, remote, missing and synthetic targets. Map an enum to fixed single-element Claude/Codex argv. Pass sanitized optional task separately, focus:false, local machine, no shell or extra fields. Reuse
     durable request claims, rate limits and restart recovery (daemon/actions.go:62-84,132-156). Verify injection refusals, retries and both phone creation flows with refreshed membership (ui/ListScreens.kt:211-217).

  6. Probe text-field markers before enabling. Show scrollable native checkboxes and text sheet. Guard the opening digit, reload, then require explicit text submission against the verified empty field's new hash. Reapply every guard (daemon/actions.go:473-578), reject controls, use dedicated callerless forced paste only there.
     Keep /message unchanged. Fail view-only on ambiguity. Verify stale screens, concurrent input, duplicate requests and actual phone submission.

  ## Assumptions

  Live layout inspection was sandbox-blocked. Confirm recent-entry shapes before implementation.

  Forced paste retains the documented non-atomic dispatch risk (docs/architecture.md:435-441).

  ## Confidence

  85

  END ROUND 1
