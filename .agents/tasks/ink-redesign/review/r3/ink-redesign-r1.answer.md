• ROUND 3 ink-redesign-r1

  1. Not fixed completely. Shared caching and reconnect reload work (ui/ListScreens.kt:218-231). However, removing the last agent and failing the spaces refresh resurrects cached agents because liveAgents accepts every row when the map is empty
     (ui/ListScreens.kt:179-182, watch/Reducer.kt:56). Distinguish an authoritative empty snapshot using updatedAt.

  2. Regression — ink-redesign-r1-11 · implementation defect · new
     ui/App.kt:113,236-249,277 ui/ListScreens.kt:667-671
     Likelihood 3/10. Draft a first message for space A, open a notification, then open New tab from space B. Notification navigation bypasses saved-state removal. Every Create shares "create", restoring A’s message alongside B’s target.
     Severity 7/10. The user can send instructions to the wrong workspace.
     Remove abandoned Create state when replacing the stack, or scope it to a unique navigation entry.

  3. Not fixed completely. SR-11 and pairing resets hold (MainActivity.kt:52-54, ui/App.kt:81-85,229,326). Rotation still loses typed question answers and transcript folds, and forces a scrolled transcript back to the bottom (ui/
     AgentScreen.kt:509,558,575-584). Create also forgets a manually selected space (ui/ListScreens.kt:668).

  4. Not fixed completely. The restored lockout works, but an offline recent-folder refresh overwrites the required unknown-outcome warning (ui/ListScreens.kt:680-705,831). Keep launch outcomes separate from picker errors.

  5. Not fixed completely. View-only rendering is corrected. The unweighted body still consumes its height before refusals and action buttons (ui/AgentScreen.kt:302-340,422-440). In 360 dp landscape, a 120 dp body can leave the buttons
     effectively invisible. Reserve button height using a weighted body.

  6. Fixed. ui/SettingsScreen.kt:207

  7. Fixed. ui/Summary.kt:52,76-84

  8. Fixed. ui/AgentScreen.kt:379,477-488

  END ROUND 3
