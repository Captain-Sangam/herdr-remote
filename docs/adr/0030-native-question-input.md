# ADR 0030: Check boxes and a text answer for Claude Code questions

- **Status:** Accepted, 2026-12-15. Amends [ADR 0021](0021-answer-questions.md) and [ADR 0003](0003-allowed-hc-use.md).
- **Decision:** 30. It is not in the decision table of the technical design.

## Context

- The user wanted questions to open in a sheet, with real check boxes and a way to type an answer from the phone.
- ADR 0021 left out "Type something": only the Mac keyboard could fill its field. The phone's way to a free answer was "Chat about this" and a message. Claude Code 2.1.346 no longer shows "Chat about this".
- A probe on Claude Code 2.1.346 showed the text field ([interfaces](../interfaces.md#claude-code-21346-questions-and-the-text-field)):
  - In a single choice, the "Type something else" digit moves the cursor onto that option. The key hint then says `enter to submit`. A digit there types into the field.
  - In a multi-select, the digit only ticks the option's box. Typed text goes into that option, and Enter moves the cursor to Submit. Nothing is submitted.
  - A paste and Enter on the plain single-choice screen also submits the text as the answer. So the screen check must prove that the field is the target.
- `terminal.send` refuses a blocked program unless `force` is true.

## Decision

- **Check boxes:** each option with `[✔]` or `[ ]` gets `checked` (true or false). Other options have none. The label stays as the screen shows it. Each tap is still one guarded key (SR-6). The phone shows only the state from the last prompt read.
- **"Type something" is a key** like the others.
- **The text field:** `GET /prompt` returns `input: true` only when the fresh block shows an empty field:
  - single choice: the cursor on the "Type something" option, with its label unchanged, and `enter to submit` in the key hint
  - multi-select: `[✔] Type something…`, with its label unchanged.
- When the key hint says `enter to submit`, the prompt has no option keys, because a digit would type into the field. A field that already holds text typed on the Mac is view-only.
- **The text decision:** `POST /decision {decision: "text", text}`.
  - The daemon refuses a newline, a tab or any other control character (400) before it does anything else. It does not clean them out. A newline could submit early, and a tab is Next. It refuses more than 4000 runes (400).
  - It runs the full approval guard ([ADR 0010](0010-approval-guard.md)) on the fresh prompt: `input` must be true, and the turn and the prompt hash must be the ones that the phone sent.
  - Then `terminal.send` with `force: true` and no `caller`, under the terminal lock. hc pastes the text and presses Enter. Rule 8 and the settle loop run as for a key.
  - The audit decision is `answer:text`, with the length. The audit never has the text.
- **Allowed hc use (amends ADR 0003):** `terminal.send` with `force: true` is allowed only from the text decision, after the guard.
- **Next:** `tab` stays the Next key. With two questions, it moves from a multi-select to the next question or to the review screen. A one-question multi-select has no review screen: `tab` moves the cursor to Submit, and the user presses Enter on the Mac.

## Alternatives

| Alternative                                           | Why it lost                                                                       |
| ----------------------------------------------------- | --------------------------------------------------------------------------------- |
| The key and the text in one request                   | Two inputs from one user action, and the Enter could land on an unchecked screen. |
| Strip newlines and tabs and paste the rest            | The user's text changes without a word to them.                                   |
| A set of check box keys in one request                | It breaks SR-6, and presses keys on screens that the user did not see.            |
| Enter as the Next key for a one-question multi-select | Enter on Submit submits. It is not a step that the user can check.                |

## Consequences

- Two user actions give two inputs: the key that opens the field, then the text. SR-6 holds.
- **The race that stays:** a key that a person presses on the Mac between the daemon's screen check and the paste can move the cursor. hc waits about 3 s for a quiet Mac, and Rule 8 then reports `uncertain`, but hc does not check the screen. The Mac-in-use guard (Rule 5) makes this rare.
- hc can report `started: false` for a forced send whose text arrived. The daemon does not use `started`. The settle loop decides the result.
- A new dialog layout gives no `input`, so the text answer stays on the Mac (safe).
