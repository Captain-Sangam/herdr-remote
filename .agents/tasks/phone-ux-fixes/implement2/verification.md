outcome: blocked at step 7

# Verification: phone-ux-fixes implement, second turn

Checked by the orchestrator on 2026-12-15. Base `87eec53`, HEAD `e9d63b5`.

## What was checked

1. `git status --porcelain`: the step 7 code is uncommitted, as the report says: `M daemon/actions.go`, `daemon/api.go`, `daemon/fake_test.go`, `daemon/run.go`; `?? daemon/launch.go`, `daemon/launch_test.go`. Also the untracked task folder files and the user's `design/directions.html`.
2. `git log 87eec53..HEAD`: five commits, conventional messages, no attribution lines.
   - `82ee64c` docs: the decisions section (only `plan.md`)
   - `af6ef79` fix(daemon): step 4b, the Claude Code 2.1.346 screens
   - `e75e27f` feat(daemon): step 5, check boxes and the guarded text answer, ADR 0030
   - `2ac75ee` feat(app): step 6, the question sheet
   - `e9d63b5` docs: the second as-built note (only `plan.md`)
3. Checks on a clean copy of `e9d63b5` (`git archive`, so the uncommitted step 7 code is not in it):
   - `go test ./...`: `ok herdr-remote/daemon 84.488s`.
   - `./gradlew testDebugUnitTest assembleDebug`: build successful, 41 tasks executed, 33 tests, 0 failures.
   - `scripts/format.sh --check` in the real checkout (it needs git): exit 0. It also covers the uncommitted step 7 files.
4. As built note: present (`### As built, second turn (2026-12-15)`). It covers steps 4b, 5 and 6, the step 7 finding, the assumptions and what is left.
5. Live checks: the report and the note describe a throwaway test with the real hc client against probe agents (4b, 5) and a `tab.new` run through the runner (7). Not re-run by the orchestrator. No phone on `adb` (checked again after the turn), so no phone checks ran.

## The stop at step 7, verified

- The note gives the command that `herdr-app` runs: `zsh -lic '"$@"; exec "$0" -li' zsh claude <task>`. The task is one quoted argument, so the shell does not read it. But a task that starts with `-` reaches the program as an option. Decision 9 says one JSON object keeps phone text out of the flags. That does not hold, so the step cannot pass criterion 10 without a new decision.

## Not installed

- The installed daemon is from the first turn, so phone approvals are still broken (the markers fix is in `af6ef79`). `scripts/install.sh` builds the working tree, which holds the unsafe step 7 code.
