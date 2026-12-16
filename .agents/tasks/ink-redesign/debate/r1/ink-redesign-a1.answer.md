• ROUND 1 ink-redesign-a1

  ## Position

  Q4. Replace Pane in place, then migrate screen by screen. Preserve component signatures until their callers migrate. Use one theme throughout. Keep the API, repository and AgentViewModel contracts unchanged.

  Q5. Derive Summary from loaded data, omitting unsupported sections.

  Q6. Capture every supported prototype state in all four appearance and font combinations.

  ## Reasoning

  Pane already centralises typography, shapes, colours and system appearance (ui/theme/PaneTheme.kt:137–175,253–275). Parallel themes would duplicate those responsibilities. Preserve NoteKind because both actions and notifications consume it (ui/AgentViewModel.kt:199, watch/WatchService.kt:26).

  Ink simulates decisions, question progression and connection recovery (design/ink.html:2358–2366,3082–3096,3711–3716). Copying those transitions could show success before the Mac confirms it.

  ## Outline

  Kotlin paths below are relative to android/app/src/main/java/dev/herdrremote/. Each numbered step must pass go test ./..., ./gradlew testDebugUnitTest assembleDebug and scripts/format.sh --check before proceeding (docs/testing.md:19–26).

  1. Foundation. Change ui/theme/PaneTheme.kt:64–185 and ui/theme/PaneComponents.kt:97–226,435–715. Implement Ink palettes, 16dp gutters, 15dp corners, grouped rows, icons, pills, buttons, fields and segments (design/ink.html:115–159,2848). Use system sans and JetBrains Mono for code and terminal output. Retain 48dp targets, reduced
     motion, selection and scrolling. Keep compatibility wrappers temporarily.

  2. Directories. In ui/ListScreens.kt:146–225,240–277,414–455, extract shared space loading and live-address merging. Build Home, searchable expandable Spaces, Space and searchable folded Agents (design/ink.html:2480–2643). Preserve blocked-first urgency, unknown-last ordering, task fallback and empty states (ui/ListScreens.kt:62–
     79,131–141). Sort favourites first within groups. Persist addresses in net/Store.kt:9–11,49–50, clearing on Forget. Derive Connecting, Offline and dimmed cached content from connection, update time and errors. Retry refreshes space data. Cancel ends that attempt without stopping background monitoring (watch/
     AgentsRepository.kt:42–52,84–88).

  3. Navigation and destinations. Replace TmuxBar in ui/App.kt:43–59,110–175 with four roots, Home drawer and origin-aware Back. Wire both navigation surfaces together with full-screen Usage and Create. Preserve notification addresses, pairing gates and blocked counts. Hoist usage state across routes. Retain refresh ordering, cached
     readings, provider folds, warnings and countdowns (ui/UsagePanel.kt:95–151,255–319, ui/UsageState.kt:20–76).

     Extract Create/New Space from ui/ListScreens.kt:272–406. Offer real spaces excluding closed/other, or recent folders only. Claude Code/Codex only. Preserve optional 4,000-character message, Gate, UUID, busy dismissal guard and success reload. Missing targets disable Start. Unknown outcomes disable resubmission. Never retry
     automatically.

  4. Conversation. Restyle ui/AgentScreen.kt:109–233,485–652,743–820 with state header and segments. Preserve paging, lifecycle polling, folds, sender attribution, sensitive copy, working timer, haptics, follow cancellation/resumption and tall-message fling. Render Markdown tables outside fences with horizontal scrolling (design/
     ink.html:2736–2837). Keep Live read-only, zoomable, reconnecting and asset-only (ui/LiveView.kt:42–69,148–178,186–213). Match terminal colours and bundle Mono for android/app/src/main/assets/xterm/live.html:33–65. Preserve messaging from Live.

  5. Actions. Restyle approval/edit cards and dismissible question sheet (ui/AgentScreen.kt:154–190,270–435). Show exact scrollable blocks, Reload and refusal notes. Only approvable prompts get decisions. Single, multiple, text, multiStep and review reflect actual options, checks and input. One guarded action per tap using the drawn
     turn/hash. Unsupported prompts remain Mac-only (net/Models.kt:84–104, ui/AgentViewModel.kt:142–152,312–340). Preserve message, skills and skillDraft filtering, insertion, focus, blocked/busy guards and successful-send clearing (ui/AgentScreen.kt:215–233,775–801, ui/theme/PaneComponents.kt:518–575).

  6. Summary. Add pure ui/AgentSummary.kt using net/Models.kt:7–25,50–65,84–104 and ui/AgentViewModel.kt:29–37,240–246. Show task, latest assistant text or state, pending request linking to existing controls, latest user/assistant exchange with sender attribution, expandable tool activity and original user request. Omit absent
     sections. Require exhausted pagination before claiming “Original request”. Terminal-only data gets state and hint. Share transcript polling while Summary is visible.

  7. Finish. Restyle Settings, Pair and Locked (ui/SettingsScreen.kt:57–90,129–188, ui/PairScreen.kt:80–142,151–233, ui/App.kt:61–106). Preserve permissions, watching, Forget, scan/paste, verification and errors. Keep lock data-free and recents blank (MainActivity.kt:30–44). Remove wrappers, rename theme files, update docs/
     design.md:1–15 and ADR 0032:23–24.

  Verification. Add JVM tests alongside TextsTest.kt:191–210 for Summary gaps, grouping, favourites, navigation, tables and launch eligibility. Exercise scratch probes, stale approvals, questions, messaging, scrolling, Live, launch, alerts and reconnection. Save settings, install with adb install -r, switch cmd uimode night yes/no
  and settings put system font_scale 0.9/1.3, capture adb exec-out screencap -p, inspect bounds and compare against Ink. Restore settings (docs/testing.md:130–135,214–228). Never lock, reboot or power off without approval.

  ## Assumptions

  Agent addresses identify favourites within one pairing. Unreachable review variants require controlled fixtures.

  ## Confidence (0 to 100)

  93

  END ROUND 1
