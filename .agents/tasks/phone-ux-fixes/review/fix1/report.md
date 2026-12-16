⏺ IMPLEMENT phone-ux-fix-impl fix1

  All seven findings are fixed, one commit each, in order.

  1. Done (fb9d466): input now needs enter to submit on the key hint line, the cursor on an option whose label is exactly a placeholder, and a numbered list with no gap. Option keys drop when enter to submit appears after the last option line.
     - Files: daemon/actions.go, daemon/actions_test.go.
     - Check: TestTextFieldMarkers passes. "enter to submit" in the question text, typed text that starts with the label, and a gap in the numbering all give input false; the field fixture still gives true.
  2. Done (5ba6af6): the spaces screen reloads its list after a "started" result.
     - Files: ui/ListScreens.kt. Check: the app build.
  3. Done (e9eef86): while the question sheet is open, the note shows at the top of the sheet, above the loading and view-only returns, and nowhere else.
     - Files: ui/AgentScreen.kt. Check: the app build.
  4. Done (fd66978): a multi-select field also needs the cursor on another numbered option.
     - Files: daemon/actions.go, daemon/actions_test.go.
     - Check: TestMultiSelectFieldNeedsTheCursorOnAnOption passes. The cursor on Submit, on Next or on the field line gives false; on another option, true.
  5. Done (90093e3): the launch sheet can't be dismissed while busy, closes on "started", and after an unknown outcome keeps Start off. The note then reads "Outcome unknown. Check Herdr on the Mac before you start another agent."
     - Files: ui/AgentScreen.kt, ui/ListScreens.kt, ui/AgentViewModel.kt. Check: the app build.
  6. Done (a8755be): approve, deny, answer and text now send the drawn prompt's turn and hash. The answer draft is kept per turn and question.
     - Files: ui/AgentScreen.kt, ui/AgentViewModel.kt, TextsTest.kt.
     - Check: the new anActionCarriesTheDrawnPrompt test passes.
  7. Done (f2098e4): a check box is only [ ]  or [✔] , and Next appears only when every numbered option has one.
     - One exemption: the old 2.1.295 fixture has an unboxed 5. Chat about this below a rule, and the finding requires that fixture to still give boxes and Next. So I exempt exactly that label.
     - Files: daemon/actions.go, daemon/actions_test.go.
     - Check: TestOnlyBoxGlyphsMakeAMultiSelect passes. [API] Migrate and a lone [ ] Optional give no box and no Next; all five multi-select fixtures still give boxes and Next.

  Before every commit, go test ./... (about 85 s), the app unit tests and build, and scripts/format.sh --check all passed.

  Install: scripts/install.sh ran after the last commit, with no uncommitted daemon code. The LaunchAgent is running, so the installed daemon matches HEAD. Nothing pushed.

  Final commit: f2098e4

  END IMPLEMENT fix1
