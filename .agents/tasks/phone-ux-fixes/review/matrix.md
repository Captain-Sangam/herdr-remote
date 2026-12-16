# Completeness matrix (orchestrator, private until round two)

Base `d27db05`, HEAD `b327ab3` (code HEAD `38488fa`).

| Row | Promise | Where | Status |
| --- | --- | --- | --- |
| Step 1 | Reload loop keyed on `working`, schedule 1 s working / 1,3,8,18 s then 30 s, mutex over refresh and loadOlder, turn reload kept, tests, docs | `ui/AgentScreen.kt` (Transcript loop), `ui/AgentViewModel.kt` (`reloadWait`, `TranscriptLoader`), `TranscriptLoaderTest.kt`, `docs/architecture.md` | delivered (no phone check) |
| Step 2 | Framed paste unwrap, whole `<hc from>` with `from`, app label, ADR 0029, tests | `daemon/transcript.go` (`userText`, `unwrapPaste`, `hcMessage`), `transcript_test.go:234`, `net/Models.kt`, `ui/AgentScreen.kt` TranscriptRow, ADR 0029 | delivered |
| Step 3 | "Current session"/"Current week", "Resets in …", tests, FR-16, design | `ui/UsageState.kt`, `ui/UsagePanel.kt`, `UsageStateTest.kt`, `docs/product.md`, `design/usage.html` | delivered |
| Step 4 | Probe facts in interfaces.md | `docs/interfaces.md` 2.1.346 section | delivered (with stop) |
| Step 4b | Old and new screens match; Next key probed | `daemon/actions.go` (`questionHeader`, `escToCancel`, `dialogEnds`), fixtures, `TestQuestionOptions`, `TestPromptActionableOnClaude2Screens` | delivered |
| Step 5 | `checked`, Type something key, `input` per amended rules, `text` decision, refusals, forced send only there, audit length only, fake force, ADR 0030, docs | `daemon/actions.go` (`textField`, handleDecision), `daemon/hc.go` (`SendForce`), `fake_test.go`, `TestTextAnswer`, `TestTextFieldInAMultiSelect`, ADR 0030 | delivered |
| Step 6 | Sheet for questions, check boxes, text box, waiting bar, `approvable` excludes input, Chat hint gated | `ui/AgentScreen.kt` (`PaneSheet`, `CheckRow`, `AnswerField`), `net/Models.kt`, `TextsTest.kt` | delivered (no phone check) |
| Step 7 | Three endpoints, fixed argv, fresh-ls checks, recent equality, focus false, one JSON object, claim/rate/audit `launch`, rebuild, leading dash, `--`, ADR 0031, SR-2 | `daemon/launch.go`, `run.go` (`herdrAppNew`), `api.go`, `actions.go` rebuild, `launch_test.go`, ADR 0031, `docs/product.md` | delivered; drift: `herdr-app do <verb> <json>` (verb then one JSON object) |
| Step 8 | New tab / New space UI, recent list, agent choice, message, gate, refresh open space | `ui/ListScreens.kt` (`LaunchSheet`, `SpaceScreen`), `net/Api.kt`, `net/Models.kt` | delivered (no phone check) |
| Step 9 | Phone check over adb | none | missing (no phone on adb) |
| C1 | Last reply within 10 s, Mac work within 3 s | Step 1 | delivered in code, not device-checked |
| C2 | No concurrent reloads, no older page wins | `TranscriptLoader`, overlap test | delivered |
| C3 | Paste unwrap, broken/second/unframed raw | `unwrapPaste`, tests | delivered |
| C4 | `<hc from>` as "X › body" | `hcMessage`, TranscriptRow | delivered |
| C5 | Usage names and countdown, no negative | `UsageState.kt`, tests | delivered |
| C6 | Check boxes match Mac, one key per tap | `checked`, `CheckRow` | delivered in code, not device-checked |
| C7 | Text answer lands, refusals, no Approve/Deny on field | `textField`, handleDecision, `approvable` | delivered per amended markers |
| C8 | Sheet scrolls, reopens | `PaneSheet`, waiting key | delivered in code, not device-checked |
| C9 | Tab and space from phone, agent shows | Steps 7 and 8, implementer's Mac check | delivered in code, not device-checked |
| C10 | Refusals incl. leading dash, two argv only | `launch.go`, `TestLaunchRefusals`, `herdrAppNew` verb check | delivered |
| C11 | Retry, restart: no second tab | `TestLaunchRetryMakesOneTab` (restart inside), rebuild | delivered |

## Changes no step explains

- `docs/README.md` (63 lines): ADR table rows 0029 to 0031, and reformatting.
- `docs/operations.md`: known issue "an open space screen does not add new agents" closed (side effect of step 8, stated in As built).

## Orchestrator's own suspicions (not shown to reviewers)

- After the "Type something" digit in a single choice, the phone shows only the text field: no option keys (digits would type), and `esc` cancels the whole dialog. No way back to the options from the phone.
- `LaunchSheet` stays open after "started" with Start enabled; a second tap makes a second tab (a second user action, so SR-6 holds).
- `AnswerField` relies on `PaneField`'s default for single line; the daemon refuses a newline anyway.
