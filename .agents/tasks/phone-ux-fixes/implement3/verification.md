outcome: done
Limit: step 9 (the phone checks) did not run. `adb devices` lists no phone. No criterion has been checked on the device.

# Verification: phone-ux-fixes implement, third turn

Checked by the orchestrator on 2026-12-15. Base `e9d63b5`, HEAD `38488fa`. Whole stage: base `d27db05`.

## What was checked

1. `git status --porcelain`: only untracked files: the task folder files and the user's `design/directions.html`. The step 7 code is committed.
2. `git log e9d63b5..HEAD`: four commits, conventional messages. No attribution lines in any commit since `d27db05`. From the task folder, only `plan.md` across the whole stage.
   - `8fd7ec4` docs: the first-message decision
   - `da35f16` feat(daemon): step 7, with ADR 0031, SR-2 and FR-17
   - `5897b43` feat(app): step 8
   - `38488fa` docs: the third as-built note
3. Checks on the final tree, run by the orchestrator:
   - `cd daemon && go test ./...`: `ok herdr-remote/daemon 84.919s`.
   - `./gradlew testDebugUnitTest assembleDebug --rerun-tasks`: build successful, 33 tests, 0 failures.
   - `scripts/format.sh --check`: exit 0.
4. Code spot check (`daemon/launch.go`): the two fixed argv lists; `--` before the task only when a task exists; 400 `leading_dash` after `strings.TrimSpace(cleanMessage(…))`; a space with a machine or no folder is refused; a new space's folder must equal a fresh recent entry; `focus: false`.
5. Install: `~/.local/bin/herdr-remoted` written 19:49:02, after the `da35f16` commit (19:48:58). The LaunchAgent is running. The tree held no uncommitted daemon code at install time.
6. As built note: `### As built, third turn (2026-12-15)` covers step 7, the probe result for each CLI, step 8, the install and the assumptions.
7. Probe and test tabs: none left in the herdr-remote space.

## Not verified

- No phone checks: criteria 1 and 3 to 9 on the device, for steps 1, 2, 3, 6 and 8. The app is built and not installed.
- The live probes (4b, 5, 7) were run by the implementer, not re-run by the orchestrator.
