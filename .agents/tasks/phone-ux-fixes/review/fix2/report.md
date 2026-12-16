⏺ IMPLEMENT phone-ux-fix-impl fix2

  A. Done (8ccf9d1). textField used to strip [✔]  from the raw label, so a single choice whose label was literally [✔] Type something else still gave input true. It now counts the field only when parseQuestion marked the option as a ticked box and its name is a placeholder.
  - Files: daemon/actions.go, daemon/actions_test.go.
  - Check: TestMultiSelectFieldNeedsTheCursorOnAnOption has a new case, a single choice whose fourth label is [✔] Type something else with the other options unboxed, which now gives input false. The multi-select field screens still give true (TestTextFieldInAMultiSelect and the cursor-on-another-option case). go test ./..., the app
    tests and build, and scripts/format.sh --check all pass.

  B. Done (d971ffe). In the launch sheet, a failure where no endpoint was reachable no longer counts as an unknown outcome. Start stays on, and the note reads "The Mac is not reachable." Every other failure that isn't a reply from the daemon still turns Start off with the "check Herdr on the Mac" text.
  - Files: ui/ListScreens.kt.
  - Check: the app tests and build, go test ./... and the format check pass. This is a UI branch with no unit test; I haven't seen it on a phone.

  Install: scripts/install.sh ran after the last commit, with no uncommitted daemon code. The LaunchAgent is running and matches HEAD. Nothing pushed.

  Final commit: d971ffe

  END IMPLEMENT fix2
