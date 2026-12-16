⏺ IMPLEMENT phone-ux-fix-impl implement4

  Install: done. I built the app at d971ffe with assembleDebug, and adb install -r returned "Success" on the SM-S942B (RZGL51LVVDL, USB). The phone is awake with no keyguard. The daemon at d971ffe is installed and running from the last fix turn.

  Needs the user: on the cold start, the app opened its lock screen with the system prompt "Scan your fingerprint." (screenshot 00-launch.png in phone-shots/). As the brief says, I did not wait and skipped every check that needs the unlocked app, which is all of them. The blocked alert's Approve doesn't go through the app lock, but
  background watching is off (no Herdr Remote notification), and turning it on also needs the unlocked app.

  Checks:
  - Permission prompt on the 2.1.346 screens, Approve and Deny shown, Approve applied on the Mac: not run (app locked).
  - Criterion 1, final reply with no second send: not run (app locked).
  - Criterion 3, long multi-line send with no paste wrapper: not run (app locked).
  - Criterion 4, an hc send message labelled "tXXX ›": not run (app locked).
  - Criterion 5, "Current session", "Current week" and "Resets in …": not run (app locked).
  - Criteria 6–8, single choice, multi-select boxes, the text answer in both kinds, and the sheet dismissed and reopened: not run (app locked).
  - Criterion 9, new tab, new space and the leading-dash refusal: not run (app locked).

  The results are in .agents/tasks/phone-ux-fixes/implement4/phone-check.md, not committed. Nothing was committed or pushed, and no code changed.

  Clean-up: none needed. I made no probe agent, tab or space, and the only screenshot is in phone-shots/. The app is left on its fingerprint prompt.

  To resume: once the user unlocks the app with the fingerprint, run step 2 again in the same order.

  STATUS: blocked at step 9

  END IMPLEMENT implement4
