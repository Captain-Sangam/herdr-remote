⏺ IMPLEMENT ink-redesign-impl fix2

  Both items are done, one commit each. Before each commit, the three checks passed: daemon tests, app tests and build, and the format check.

  A. A notification's agent while Create is open: done.
  - Files: ui/App.kt, ui/ListScreens.kt, NavTest.kt, docs/design.md.
  - openPending(pending, stack) is now a pure rule on the stack. It returns null while Screen.Create is the top screen, idle or starting.
  - The effect is keyed on the pending address and the stack. So the agent opens only after the user leaves Create with Back, which drops Create's draft.
  - A successful start still leaves Create through Back, so the agent then opens.
  - model.creating and Create's code that set it are gone. Nothing else used them.
  - Check: a new NavTest case covers no address, a normal stack, Create on top, and after Back from Create. NavTest passes 6/6.
  - Commit: ba5af33.

  B. Decision card keys in a short window: done.
  - Files: ui/AgentScreen.kt, docs/design.md.
  - In the card, the body now has weight(1f, fill = false) and keeps its cap of 260 dp or a third of the screen.
    - The title (with Reload), the notes and Deny and Approve are measured first. The body gets only the height that is left.
    - The body is still the only part that scrolls. The sheet does not get the weight.
  - Check: the three checks only. This is a layout change, and without a device this turn nothing was rendered.
    - Expected at 360 dp tall: the title, the keys and the padding need about 154 dp. The header and segments need about 130 dp, which leaves room for the keys.
    - The offline one-line banner was not part of the finding. If it shows too, the space gets tight.
  - Commit: 5be9839.

  Final HEAD: 5be9839. Nothing was pushed, and .agents/ was not touched.

  END IMPLEMENT fix2
