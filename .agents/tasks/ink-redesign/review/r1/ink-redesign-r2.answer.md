⏺ ROUND 1 ink-redesign-r2

  Paths are under android/app/src/main/java/dev/herdrremote/ unless they start with android/. I ran no tests or builds; everything below is from reading the code.

  Findings

  ink-redesign-r2-1 — ui/App.kt:171, MainActivity.kt:28-46, android/app/src/main/AndroidManifest.xml:23
  - Evidence: the activity is singleTask, has no onNewIntent, and the stack reads initialAddress once inside remember. A notification tapped while the activity is alive brings the app forward on the screen it was on, not on the agent.
  - Likelihood 7: the watch service keeps the process alive, so most taps reach a live activity. Not checked on a device.
  - Severity 5: the user must find the blocked agent by hand.
  - Label: requirement miss (criterion 2 holds only on a cold start; the gap predates the diff).
  - Disposition: new.
  - Fix: override onNewIntent, hold the address in activity state, and set stack = startStack(address).

  ink-redesign-r2-2 — ui/App.kt:171,186, MainActivity.kt:40-45
  - Evidence: the stack and the SaveableStateHolder live inside the unlocked branch. Open from a notification for agent A, go to Spaces, a space, agent B, and type a draft. After 5 minutes in the background and an unlock, the stack is [Home, A]
    again, and B's draft, segment and every scroll, search and fold are gone.
  - Likelihood 6: every relock while the activity lives.
  - Severity 4: the place and the draft are lost, which decision 5 set out to prevent, and a stale agent reopens.
  - Label: implementation defect.
  - Disposition: new.
  - Fix: hoist the stack and the holder above the locked branch, and use the intent address once.

  ink-redesign-r2-3 — ui/AgentScreen.kt:299,350-351 (placed at :240-241)
  - Evidence: a permission prompt with actionable=false and no options gives question = !p.approvable = true. The card then draws p.block as 19 sp sans head text with no height cap. The base drew a CodeBlock capped at a third of the screen in
    every case.
  - Result: a long command or diff makes the card, an unweighted child, take the screen. The transcript shrinks to nothing and "Answer this on the Mac." is clipped.
  - Likelihood: unknown (how often the daemon returns a view-only permission prompt).
  - Severity 5.
  - Label: implementation defect.
  - Disposition: new.
  - Fix: use the plain text only in the sheet (!card); keep CodeBlock in the card.

  ink-redesign-r2-4 — ui/ListScreens.kt:206,319,354,409-412
  - Evidence: rememberSpaces keeps its list per screen instance and starts empty on each visit. After the first data loading is false, so each tab switch or return shows "All spaces 0" on Home and "No spaces yet." on Spaces until the request
    returns.
  - Offline, the request fails and the spaces never show, although criterion 6 says old data stays visible.
  - Likelihood 9: every visit online, for one round trip; permanent while offline.
  - Severity 4: a false empty state, and no space navigation offline.
  - Label: implementation defect (the base Home reloaded the same way; four roots and a back stack make it frequent).
  - Disposition: new.
  - Fix: hold one SpacesLoad in the paired branch, as usage does, and treat !loaded as loading.

  ink-redesign-r2-5 — ui/Summary.kt:81
  - Evidence: the user sends a new message and the agent works with no reply yet. outcome is still the last reply of the earlier turn, shown at the top as the result, above a "Latest exchange" that has no reply.
  - Likelihood 7: each new turn viewed in Summary.
  - Severity 3: misleading, but no action follows from it.
  - Label: implementation defect.
  - Disposition: new.
  - Fix: take the outcome only from replies after the last user item.

  Nothing else material. The decision and answer calls, Gate.locked, the launch guards, retry(), the lock screen and the recents handling are intact.

  Assumptions

  - Markdown.kt:161: a body row with more cells than the header ends the table, and the remaining rows show as raw text.
  - ui/AgentScreen.kt:180-198,235-238: a refusal note does not show under Summary.
  - net/Store.kt:47-49: favourites of gone agents are never removed.

  Completeness

  - S1 delivered (InkTheme.kt:104-136,243-244; live.html).
  - S2 delivered (InkComponents.kt:155,1158).
  - S3 drifted: the loader is a shared function with per-screen state and no reload argument (r2-4). The rest is delivered (AgentsRepository.kt:62-64,98-100; Store.kt:47-49).
  - S4 partial: the notification path works only on a cold start (r2-1). The guards are kept (ListScreens.kt:656,764,796).
  - S5 delivered (AgentScreen.kt:158-167).
  - S6 partial: r2-3. The logic is unchanged (AgentViewModel.kt is not in the diff).
  - S7 delivered (Markdown.kt:122-180).
  - S8 delivered (Summary.kt:61-88; AgentScreen.kt:211).
  - S9 delivered (App.kt:121-166; MainActivity.kt unchanged).
  - S10 delivered (no theme names with Pane are left).
  - S11 missing: not run, and recorded as such.
  - C1 delivered.
  - C2 partial (r2-1).
  - C3 delivered (ListScreens.kt:334-363).
  - C4 delivered (ListScreens.kt:482,499,529).
  - C5 delivered (ListScreens.kt:550-551,604-612).
  - C6 partial: the spaces vanish offline after any navigation (r2-4).
  - C7 delivered.
  - C8 delivered, apart from r2-3.
  - C9 delivered (AgentScreen.kt:240-273).
  - C10 partial (r2-5).
  - C11 delivered (UsagePanel.kt:187-190).
  - C12 delivered.
  - C13 delivered (SettingsScreen.kt:74-103).
  - C14 delivered.
  - C15: the tests exist (ListsTest, NavTest, SummaryTest, TableTest); I did not run them.
  - C16 delivered (docs/adr/0032-ink-phone-preview.md:25; AGENTS.md:24).
  - C17 missing: no phone was attached.

  END ROUND 1
