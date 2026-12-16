• ROUND 1 ink-redesign-r1

  ## Findings

  Kotlin paths follow the checklist. plan.md means .agents/tasks/ink-redesign/plan.md.

  ink-redesign-r1-1 · requirement miss · new
  android/app/src/main/AndroidManifest.xml:23 MainActivity.kt:39-45 ui/App.kt:171
  Likelihood 8/10. Tap B’s notification with A open. The singleTask activity receives a new intent, but only startup reads the address.
  Severity 8/10. A remains visible, risking a decision for the wrong agent.
  Fix by handling onNewIntent, consuming each address once after unlock and resetting the stack when Create can safely leave.

  ink-redesign-r1-2 · requirement miss · new
  ui/App.kt:74,171,186,221 ui/ListScreens.kt:645-656,770,796
  Likelihood 3/10. Rotate after an unknown New space outcome. Reopening Create restores the folder and message but loses the warning and lockout.
  Severity 8/10. Start can duplicate the agent under a fresh UUID.
  Restore launch state atomically, treating interrupted requests as unknown.

  ink-redesign-r1-3 · implementation defect · new
  ui/SettingsScreen.kt:206 watch/WatchService.kt:303-311
  Likelihood 8/10. Settings promises commands never appear. Expanding an unlocked approval notification shows the prompt block.
  Severity 7/10. Users may enable alerts expecting command privacy.
  Explain what appears on locked and unlocked phones.

  ink-redesign-r1-4 · implementation defect · new
  ui/AgentScreen.kt:169,301-311,355-358,415 ui/theme/InkComponents.kt:194,441-451
  Likelihood 5/10. In 360 dp landscape, header and segments consume at least 128 dp. A long diff takes 120 dp before card padding, title and metadata.
  Severity 7/10. The unscrollable card squeezes Deny and Approve out of reach.
  Reserve action height first and scroll the remaining body.

  ink-redesign-r1-5 · requirement miss · new
  ui/ListScreens.kt:204-217,378,407-413 watch/AgentsRepository.kt:62-64
  Likelihood 6/10. Open an agent offline and return to Spaces. The local list is gone. Retry reconnects with identical agent keys, so the failed spaces fetch never reruns.
  Severity 6/10. A connected hub can still show no spaces.
  Cache spaces per pairing and refresh on reconnect.

  ink-redesign-r1-6 · implementation defect · new
  ui/AgentScreen.kt:122,269 ui/AgentViewModel.kt:351-355
  Likelihood 4/10. Rotate during a slow send. Success clears the old composition’s draft, leaving the restored copy populated.
  Severity 6/10. The sent message is ready to resend.
  Keep the draft and send completion together in the ViewModel.

  ink-redesign-r1-7 · implementation defect · new
  ui/AgentScreen.kt:180-182,198,235-241
  Likelihood 4/10. Switch to Summary during approval. A Mac-busy refusal goes exclusively to the absent card.
  Severity 6/10. The reason disappears until switching back.
  Route errors to the card only while rendered.

  ink-redesign-r1-8 · implementation defect · new
  ui/AgentScreen.kt:459-478 net/Models.kt:80
  Likelihood 6/10. Every TalkBack multi-select exposes a checkbox role without checked state and strips the check from its label.
  Severity 6/10. Users cannot verify answers before Next.
  Use toggleable with the server’s checked value and one callback.

  ink-redesign-r1-9 · implementation defect · new
  ui/Markdown.kt:44-48,107,213
  Likelihood 3/10. A table cell containing # npm publish loses its comment marker during heading formatting.
  Severity 7/10. Copying it yields an executable command.
  Disable heading parsing inside table cells.

  ink-redesign-r1-10 · implementation defect · new
  ui/Summary.kt:51-52,76,81 daemon/transcript.go:352,605
  Likelihood 2/10. An oversized transcript record produces a system message that Summary accepts as an agent reply.
  Severity 4/10. [record too large] replaces the actual outcome.
  Require role == "assistant" for replies.

  ## Completeness

  S1 delivered — ui/theme/InkTheme.kt:102-138,191-216 android/app/src/main/assets/xterm/live.html:42-44
  S2 delivered — ui/theme/InkComponents.kt:144-165,985,1128 android/app/src/main/res/drawable/ic_ink_add.xml:7
  S3 partial — ui/ListScreens.kt:206 loses cached spaces.
  S4 partial — ui/App.kt:171 ignores subsequent notifications.
  S5 partial — ui/AgentScreen.kt:221 reads dimensions absent from daemon/state.go:13-24. ui/LiveView.kt:130-134 only sizes xterm.
  S6 partial — ui/AgentScreen.kt:415 actions can disappear.
  S7 partial — ui/Markdown.kt:196,213 scrolls tables but alters cells.
  S8 partial — ui/Summary.kt:51,86 original correct, reply classification overbroad.
  S9 delivered — ui/PairScreen.kt:153 ui/SettingsScreen.kt:87-102 ui/App.kt:122
  S10 delivered — ui/theme/InkTheme.kt:313 docs/design.md:10 plan.md:388
  S11 missing — no device, plan.md:389
  C1 partial — ui/ListScreens.kt:718-721 muted load error without icon.
  C2 partial — ui/App.kt:108,171,287 startup only.
  C3 delivered — ui/ListScreens.kt:334-360
  C4 delivered — ui/ListScreens.kt:390,416,482,496-499
  C5 delivered — ui/ListScreens.kt:104,550,573,611 net/Store.kt:48
  C6 partial — ui/ListScreens.kt:190,206,244 cache lost.
  C7 partial — ui/AgentScreen.kt:555,592,638,820,903 table issue above.
  C8 partial — ui/AgentViewModel.kt:152 hash preserved, ui/AgentScreen.kt:235 hides refusals.
  C9 partial — ui/AgentScreen.kt:257-269 restored draft survives success.
  C10 partial — ui/Summary.kt:51,81 includes system messages.
  C11 delivered — ui/UsagePanel.kt:196,217,235,284,359
  C12 partial — ui/ListScreens.kt:655,764,796 volatile guard.
  C13 delivered — ui/SettingsScreen.kt:76-103,164-203
  C14 delivered — ui/App.kt:148-162 MainActivity.kt:32-40
  C15 delivered — checks reported, plan.md:375,381-386. No independent rerun.
  C16 delivered — docs/design.md:3 docs/adr/0032-ink-phone-preview.md:25 docs/testing.md:217 AGENTS.md:24
  C17 missing — conditional check skipped, plan.md:389

  END ROUND 1
