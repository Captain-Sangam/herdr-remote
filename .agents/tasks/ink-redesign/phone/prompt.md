You are ink-redesign-impl. This turn is plan step 11, extended by the user to an end-to-end test on the phone. You write no code and make no commits in this turn. You test, and you report what you find.

State: HEAD 5be9839 on design/19-ink. The orchestrator installed the debug APK built at 5be9839 on the phone and opened the app. It is unlocked, on Home, with "Hub connected" and 10 spaces. The phone reaches the Mac over the local Wi-Fi.

The phone:
- adb: /opt/homebrew/share/android-commandlinetools/platform-tools/adb. Always use -s RZGL51LVVDL.
- Saved values to restore at the end, whatever happens (use a cleanup trap): night mode yes (cmd uimode night yes), font scale 0.9 (settings put system font_scale 0.9), stay_on_while_plugged_in 0 (settings put global stay_on_while_plugged_in 0). You may set stay_on_while_plugged_in 7 during the test so the screen does not sleep.
- The app locks after 5 minutes in the background, and a cold start asks for the user's fingerprint. Keep the app in the foreground. Never force-stop it. If it shows the lock screen, stop and report blocked.
- Screenshots: adb exec-out screencap -p into /private/var/folders/t4/c_98fx1d1z3_z4nxc5xnf3t40000gn/T/council.HNo5MlKakg/shots/<name>.png. Use uiautomator dump to find tap targets. Look at the screenshots yourself and compare them with design/ink.html.

Forbidden: lock, reboot or power off the phone; stop the daemon or herdr-remoted; tap Forget this Mac; pair a device; approve, deny or message any agent that you did not start; kill or close any terminal or tab that you did not start; open env or key files.

Probe agents: follow docs/testing.md, section "Probe agents", with the scratch folder /private/var/folders/t4/c_98fx1d1z3_z4nxc5xnf3t40000gn/T/council.HNo5MlKakg/probe. Remove every probe after use with hc kill and hc rm. Name them hr-probe-*.

Test, in this order, with a screenshot of each state:
1. Lists: Home, the drawer, Spaces (search, open and close a space), a space detail, Agents (folds, a star on a probe; then check that the star is saved: adb shell run-as dev.herdrremote cat shared_prefs/*.xml, and look only for the favorites key; do not print any other value). Back from each screen.
2. Usage: open it, Refresh.
3. Create: the New tab and New space forms. Then start one real Claude Code tab with no first message in the herdr-remote space with New tab. Find its terminal by comparing hc ls before and after, check that it shows on the phone, then close only that terminal with hc kill and hc rm.
4. Agent screen with probes: a Claude command probe (Approve on the card: the file appears), a second one (Deny), a Claude question probe (answer both questions in the sheet, with the multi-select), and an idle Claude probe that you message "Reply with a markdown table with two rows and two columns" (the table shows). On each: Transcript, Live and Summary, and the "/" skill list in the composer.
5. A notification while the app runs: with the app on another screen, run adb shell am start -n dev.herdrremote/.MainActivity --es address <a probe address>. The probe's agent screen opens, and Back goes to Home.
6. Recreation: type a draft in a probe's composer, switch dark mode off and on. The same screen and the draft are still there.
7. Looks: Home, Spaces, Agents, an agent with the decision card, Summary, Usage, Create and Settings in light and dark mode, at font scale 0.9 and 1.3.
8. Restore the values, remove the probes, and leave the app on Home.

Not testable here, say so in the report: the offline banner with Retry, alerts on the lock screen, the relock after 5 minutes, TalkBack.

The report: your final reply opens with a line that contains only the words IMPLEMENT ink-redesign-impl phone, and closes with a line that contains only the words END IMPLEMENT phone. Between them: per test 1 to 8, pass or fail, with the screenshot names; then the defects you found, each with the screen, what you did, what you saw, what you expected, and a severity from 1 to 10; then confirmation that the values are restored and the probes are gone. At most 600 words.
