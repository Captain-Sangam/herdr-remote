# Review checklist: phone-ux-fixes

Diff: base `d27db05`, HEAD `b327ab3`, task folder excluded. For each row, say delivered, partial, missing or drifted, with evidence.

| Row | Promise (plan section) | Where to look |
| --- | --- | --- |
| Step 1 | Reload loop keyed on `working`; schedule; one mutex over refresh and "Load earlier"; turn reload kept; tests; docs (decisions 1, 2) | `ui/AgentScreen.kt` Transcript, `ui/AgentViewModel.kt`, `TranscriptLoaderTest.kt`, `docs/architecture.md` |
| Step 2 | Framed paste unwrap; whole `<hc from>` with `from`; app label; ADR 0029; tests (decisions 11, 12) | `daemon/transcript.go`, `daemon/transcript_test.go`, `net/Models.kt`, `ui/AgentScreen.kt`, `docs/adr/0029-*` |
| Step 3 | Window names and countdown; tests; FR-16; design (decision 13) | `ui/UsageState.kt`, `ui/UsagePanel.kt`, `UsageStateTest.kt`, `docs/product.md`, `design/usage.html` |
| Step 4 | Probe facts recorded | `docs/interfaces.md` |
| Step 4b | Old and new Claude Code screens are actionable; anything else view-only; Next key (decisions before resuming, 1) | `daemon/actions.go`, `daemon/testdata/screen-claude2-*`, `daemon/actions_test.go` |
| Step 5 | `checked`; "Type something" as a key; `input` per the amended markers; `text` decision with refusals and full guard; forced send only there; audit length only; fake honours force; ADR 0030 and doc amendments (decisions 3 to 5, decisions before resuming 2 to 4) | `daemon/actions.go`, `daemon/hc.go`, `daemon/fake_test.go`, `daemon/actions_test.go`, `docs/adr/0030-*`, `docs/adr/0003-*`, `docs/adr/0021-*` |
| Step 6 | Questions in a sheet; check boxes; text box; waiting bar; `approvable` excludes `input`; Chat hint (decisions 6, 7) | `ui/AgentScreen.kt`, `net/Models.kt`, `TextsTest.kt` |
| Step 7 | Three endpoints; fixed argv; fresh-ls checks; recent equality; `focus: false`; one JSON object; claim, rate limit, audit `launch`, rebuild; leading dash; `--` (decisions 8 to 10, decision on the first message) | `daemon/launch.go`, `daemon/run.go`, `daemon/api.go`, `daemon/actions.go`, `daemon/launch_test.go`, `docs/adr/0031-*`, `docs/product.md` |
| Step 8 | New tab and New space UI; recent list; agent choice; message; gate; open space screen refresh | `ui/ListScreens.kt`, `net/Api.kt`, `net/Models.kt` |
| Step 9 | Phone check over adb | (the plan's As built notes) |
| Criteria 1 to 11 | Section 4 of the plan, with the amendments | as above |
