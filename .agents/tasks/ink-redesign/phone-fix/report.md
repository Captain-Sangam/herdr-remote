⏺ IMPLEMENT ink-redesign-impl phone-fix

  All eight items are done, one commit each. Before each commit, the three checks passed: daemon tests, app tests and build, and the format check. The phone recheck could not run: the phone was not attached.

  Items
  - S, working spinner: done. Files: InkComponents.kt, ListScreens.kt, docs/design.md. Commit: a150b39.
    - A new StateIcon draws "working" with the turning Spinner, in the same colour and size. It stands still when animations are off.
    - It is used in the state pill (agent header, space detail, Spaces rows) and the Agents fold headings.
    - Home and the Spaces cards had no state icon, so I added one before the space's state word. That is where the spinner shows on Home.
  - P1, skill list: done. Files: AgentScreen.kt, docs/design.md. Commit: fc36084.
    - The skill list now shares the content area with the transcript, so the composer is laid out first and always shows.
    - The list is capped at a third of the screen, or less when the keyboard leaves less room, and scrolls inside that.
  - P2, question heading: done. Files: AgentScreen.kt, TextsTest.kt, docs/design.md. Commit: b0448ba.
    - questionParts(): the last paragraph is the heading, and the lines before it are small and muted.
    - Check: TextsTest passes 11/11.
  - P3, interrupt line: done. Files: Summary.kt, SummaryTest.kt, docs/design.md. Commit: 4476769.
    - "[Request interrupted…" no longer counts as your message.
    - Check: a new SummaryTest case passes.
  - P4, Create drop-down: done. Files: InkComponents.kt, ListScreens.kt, docs/design.md. Commit: 257f5f0.
    - A new SelectField drop-down holds the space or the folder. It shows "Choose a space" or "Choose a folder" until one is picked, and Create stays off until then.
    - Every launch guard is unchanged.
  - P5, Summary markdown: done. Files: Summary.kt, Markdown.kt, TableTest.kt, docs/design.md. Commit: ffb3619.
    - The outcome goes through markdown(), with tables as the table view.
    - The latest exchange goes through markdown(), with a table as plain cells (flattenTables).
    - Check: TableTest passes 6/6.
  - P6, activity line: done. Files: Summary.kt, SummaryTest.kt, docs/design.md. Commit: ae215dd.
    - stepLine() shows the tool name and the first of description, command, file_path or pattern. Without one, it shows the first line of the call.
    - Check: SummaryTest passes 12/12. On the first run one case failed: the test's own input had a wrong escape, and I fixed the test, not the code.
  - P7, decision note: done. Files: AgentViewModel.kt, WatchService.kt, TextsTest.kt, docs/design.md. Commit: 100a36b.
    - The notes are now "Approved. The agent continues.", "Denied." and "Answer sent.". Approve and Deny from a notification use the same words.
    - An applied answer used to show no note on purpose. It now shows "Answer sent.", so every check box tap in a multi-select will show that note too.
    - Check: TextsTest passes 12/12.

  Phone recheck: not run (blocked).
  - adb devices listed no device, and the phone did not come back within two minutes of checks every 5 s.
  - The APK is not installed. The debug APK at 100a36b is built in android/app/build/outputs/apk/debug/.
  - No probes were started, and shots2 has no shots.
  - Still to check on the phone: S (the spinner on Home, Agents and an agent screen) and P1 to P7 on their screens.

  Cleanup
  - No adb command reached the phone in this turn, so night mode, font scale and stay_on_while_plugged_in are unchanged from the last restore (yes, 0.9, 0).
  - No probe or terminal was started.

  Final HEAD: 100a36b. Nothing was pushed, and .agents/ was not touched.

  END IMPLEMENT phone-fix
