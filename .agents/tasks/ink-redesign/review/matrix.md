# Completeness matrix (orchestrator's first opinion; not shown to reviewers in round one)

| Row | Status | Evidence |
| --- | --- | --- |
| S1 | delivered | `InkTheme.kt`; role tokens danger/warn/banner (As built); `live.html` colours changed. Not read line by line. |
| S2 | delivered | `InkComponents.kt` (1237 lines), 31 drawables. |
| S3 | delivered | `rememberSpaces`; favourites `Store.kt:46-49` cleared by `forget()` (`p.edit().clear()`); `retry()` sends on a conflated channel that ends `withTimeoutOrNull(backoff)`, no new loop (`AgentsRepository.kt`). Stale rows stay clickable (`ListScreens.kt:189`). |
| S4 | delivered | `push`/`pop`/`startStack` (`App.kt:83-96`); resets at pairing and Forget; drawer gestures only when open; `UsageScreen` `DisposableEffect` show/dismiss; `CreateScreen` keeps Gate, UUID, unknown, enable rule, `BackHandler(enabled = busy)` and header back off while busy. |
| S5 | delivered | Loop in `AgentScreen` after the gone return, `LaunchedEffect(address, working, tab)` only when `tab != LIVE`, under `repeatOnLifecycle(STARTED)`; header subtitle has space, app, model, kind. |
| S6 | delivered | `onDecide`/`onAnswer`/`onText` calls and `enabled = !busy` unchanged; only Deny and Approve swapped places. Card replaces the composer when blocked under Transcript and Live. |
| S7 | delivered | `Markdown.kt`, `TableTest.kt`. Not read in depth. |
| S8 | delivered | `summarize()` rules match decision 10; question button sets `dismissed = false`, else switches to Transcript. |
| S9 | delivered | Lock screen shows name, Locked and Unlock only. Not read in depth. |
| S10 | delivered | No "Pane" in `android/app/src/main`; docs updated. |
| S11 | missing | Not run: phone not on USB at the time. |
| C1-C16 | delivered | As above; visual fidelity unverified on a device. |
| C17 | missing | See S11. |

## Changes no step explains

- Comment-only edits in `ic_launcher_foreground.xml`, `ic_launcher_monochrome.xml`, `ic_stat_herdr.xml`, `colors.xml`; doc text in `README.md`, `HANDOFF.md`, `docs/product.md`, `docs/architecture.md`. All follow from step 10's doc rule.
