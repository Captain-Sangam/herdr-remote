⏺ ROUND 2 ink-redesign-a2

  Position

  Not consensus. I concede points 1, 2 and 4 and accept 3. The draft has six defects that a step must carry.

  Reasoning

  Disputed points

  1. Back: conceded. The stack must reset where screen resets today (App.kt:125, :159).
  2. Order: conceded. Step 3 builds alone. Until step 4, Home must keep UsageKey and the New space key (ListScreens.kt:173, :225), or launch and usage are unreachable for one commit.
  3. Tables: accepted. The cost is that TranscriptRow draws one Text in one SelectionContainer (AgentScreen.kt:764-769), so a message becomes several blocks. That is contained.
  4. Composer: agreed. The field sits outside the tab branch today (:223).

  Plan check

  - Step 1 turns errors blue. blocked and error also colour notes (PaneComponents.kt:596-597), the Stop key (:463), the banner (:630), connect errors (ListScreens.kt:116) and usage signals (UsagePanel.kt:157-160). Decision 4 needs separate danger and warning tokens.
  - Card placement is missing. Today the approval sits above the tabs, so it shows under Live (AgentScreen.kt:178, :192). If step 6 moves it into Transcript, a blocked agent under Live shows no card and no composer (decision 12).
  - Criterion 6 contradicts today. stale only dims (ListScreens.kt:79); the rows stay clickable. "Not clickable" is a lost behaviour.
  - Create can cancel a launch. The request runs in rememberCoroutineScope (ListScreens.kt:299). Leaving the screen cancels it, and the outcome is never shown. While busy, the header key, the bar and the drawer must be off too, not only Back. Step 4's Check does not catch this.
  - Decision 6 changes the usage load. rememberSpacesUsage fetches when composed (UsagePanel.kt:119-131), today only on Home (App.kt:133). Hoisted, it fetches once per app start. Say what refreshes it on a visit.
  - Retry has no check. The wait is a plain delay(backoff) (AgentsRepository.kt:85). There is no unit test and no phone check for retry().

  Outline

  Further changes to the draft

  - Step 9 depends on step 4, because Settings links to Usage.
  - Step 5 drops the model and the kind from the header (AgentScreen.kt:134). Keep them in the subtitle.
  - Step 5 names no home for notes (:189-190). Step 2 lists no note, field, switch or code block, so say they stay.
  - Step 8 labels agent messages by from (Models.kt:55, AgentScreen.kt:748). "Original request" is the first user item with an empty from.
  - Step 8 pending button for a question sets dismissed = false (AgentScreen.kt:157).

  Assumptions

  - Ink has no red token. I saw only .notice and .high (ink.html:368, :1016).

  Confidence

  80

  END ROUND 2
