# Notes for the reviewers

The user wrote no review notes. They asked for the 19 Ink design (`design/ink.html`) to be built in the Android app, with `--autofix`.

The plan is `.agents/tasks/ink-redesign/plan.md`. Read its Decisions, Scope and acceptance criteria, Implementation plan, and the "As built (2026-12-16)" section at the end. Settled deviations and assumptions in As built are not misses: judge whether they keep the plan's decisions and invariants.

Summary of the As built note:

- Steps 1 to 10 are done, one commit each. Step 11 (the phone check) did not run: no phone was on USB. No screen was seen on a device; only the build and the JVM tests check the UI.
- The docs changed in step 10, as the plan orders.
- Assumptions worth checking against the plan: the role tokens (`danger` is the text colour, `warn` blue, `banner` well); the drawer is Material 3 `ModalNavigationDrawer`, opened only from the menu key; a `SaveableStateHolder` keeps each stacked screen's state; Create goes back on success and the screen under it reloads `/v1/spaces`, with no reload counter; New tab from the drawer starts with no space chosen; result notes show under the segments, also while blocked; the "/" key is for Claude Code only (the skills endpoint is empty for other agents, `docs/api.md`); the card title is the status `msg`; a question option presses its key at once; a table cell is one line; Summary has no composer and no card; Forget this Mac is a bold button.
- The council's own commit `35873c8` adds the task folder; the diff excludes `.agents/`.

Areas worth the hardest look: guards that the old code had and the new code may have lost (approval turn and hash, one action per tap, launch never retried, Start off after an unknown outcome, Back off while launching, `Gate.locked`, SR-11 lock screen, recents card); the reload loop's lifecycle; follow and fling in the transcript; the back stack and its resets; Retry and the reconnect loop; Summary's rules; the table parser on text that is not a table.
