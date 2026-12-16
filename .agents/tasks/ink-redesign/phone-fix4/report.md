⏺ IMPLEMENT ink-redesign-impl phone-fix4

  Both items are done, one commit each. Before each commit, the three checks passed: daemon tests, app tests and build, and the format check.

  1. Square corners after a notification: done. Commit e89e4b1.
     - Cause: SaveableStateProvider wraps its content in ReusableContent(key). I confirmed this in the library's bytecode. When a notification replaces one agent screen with another, the screen type stays the same and only the key changes, so
       Compose reuses the old screen's layout nodes. The reused nodes lost their clip shapes.
     - Fix: a new ScreenHost puts each screen in a key(screen.key) group, so the new screen gets new nodes.
     - Test: ScreenHostTest shows the plain provider reuses the node (1 made) and ScreenHost does not (2 made). The Compose runtime calls android.os.Trace, so I turned on unitTests.isReturnDefaultValues in the build file. All 14 test classes
       pass.
     - Files: App.kt, ScreenHostTest.kt, build.gradle.kts, docs/testing.md.
     - Not yet seen on the phone.
  2. AskUserQuestion activity line: done. Commit 1f1d76f.
     - Cause: the step line took the first description anywhere in the input, and that one belonged to an option.
     - Fix: a field now counts only at the top level of the input. The scan also works on a cut input, and a key inside a string value is ignored.
     - Test: a new SummaryTest case; SummaryTest passes 14/14.
     - Files: Summary.kt, SummaryTest.kt, docs/design.md.

  Nothing was pushed, and .agents/ was not touched.

  END IMPLEMENT phone-fix4
