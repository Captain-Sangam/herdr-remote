# herdr-remote design system: Ink

The Android app uses Ink, the 19 Ink design. [ADR 0032](adr/0032-ink-phone-preview.md) records the choice.

- **Status:** In the Android app since 16 December 2026.
- **Owner:** Ajay.
- **Prototype:** [`design/ink.html`](../design/ink.html), the reference for the Android app. It opens on Home, uses sample data and runs offline in a browser.
  - Append `?screen=connecting` or `?screen=approval` to the file URL to open one state.
  - Append `?mode=both` to compare light and dark mode. Combine the options: `?screen=usage&mode=both`.
- **Code:** `android/app/src/main/java/dev/herdrremote/ui/theme/`: `InkTheme.kt` (tokens) and `InkComponents.kt` (components).
- **Icons:** `android/app/src/main/res/drawable/ic_ink_*.xml`, made from the SVG paths in the prototype.
- **README screens:** `docs/assets/screens/` holds eight screens rendered from the prototype with `?screen=<name>&mode=dark`, each cropped to one phone at 964 x 1986.
- **iOS:** the iOS app still uses Pane: `ios/App/Pane.swift` and `ios/App/PaneComponents.swift`. The Pane spec is `docs/design.md` at commit `750ce5f`. The Pane mockups (`design/viewer.html`, `options.html`, `usage.html`, `mockups.css` and `mockups.js`) stay in the repo for iOS and for history.

## 1. Summary

- Content sits in grouped rows with 15 dp corners, on a white or black screen.
- The palette is black, white and blue. It follows the system light or dark mode.
- A state shows with an icon, a word and its weight, not with red or amber.
- Text uses the system sans. Code uses JetBrains Mono.

## 2. Rules

1. Read every colour, text style and size from `Ink.colors`, `Ink.type` and `Ink.space`. Do not hard-code a value in a screen.
2. Use an Ink component first. Use a Material 3 component only when Ink has none. `InkTheme` maps the tokens onto Material 3, so a Material component still matches.
3. Show a state with its icon and its word (`StatePill`). Never use colour alone.
4. Make every tap target 48 dp or more.
5. Keep content between the status bar and the navigation bar. The app root applies `safeDrawingPadding()`.
6. Write titles, buttons and messages in sentence case: "Forget this Mac", "Usage limits".
7. Show commands, diffs and terminal text exactly as the agent shows them, in mono. Use `CodeBlock`. The mono styles turn ligatures off.
8. Show no commands or prompts on the lock screen ([SR-11](product.md#8-security-and-privacy-requirements)). The lock screen shows only the app name and Unlock.
9. Use the result and error texts in `AgentViewModel.Texts`. Write new texts in the same plain style.

## 3. Colour tokens

| Token      | Light     | Dark      | Use                                                                |
| ---------- | --------- | --------- | ------------------------------------------------------------------ |
| `bg`       | `#FFFFFF` | `#000000` | Screen background, bottom bar.                                     |
| `surface`  | `#FFFFFF` | `#121315` | Groups, cards, the sheet, the selected segment.                    |
| `well`     | `#F3F4F6` | `#1D1F23` | Segmented control, composer, code blocks, notes, table headers.    |
| `tint`     | `#E9EDF3` | `#292C33` | Your messages, the selected drawer item, the folder fill.          |
| `line`     | `#DFE2E7` | `#2E3137` | Rules between rows, borders, the usage track.                      |
| `text`     | `#08090B` | `#FFFFFF` | Main text.                                                         |
| `muted`    | `#5B606A` | `#B0B5C0` | Meta lines, placeholders, chevrons, inactive items.                |
| `accent`   | `#090A0C` | `#FFFFFF` | Primary buttons, the send key, switches, the usage fill.           |
| `onAccent` | `#FFFFFF` | `#000000` | Text on the accent colour.                                         |
| `blue`     | `#064FCB` | `#78B2FF` | Waiting agents, requests, links, the current bar item, the cursor. |
| `pale`     | `#E5EFFF` | `#102D57` | The background of a request slot and the request count.            |

In light mode, `bg` and `surface` are both white. So a group, a card and a field draw a 1 dp `line` border in light mode.

### Roles

Ink has no red and no amber. These role tokens point other uses at the palette:

| Token    | Value  | Use                                                                               |
| -------- | ------ | --------------------------------------------------------------------------------- |
| `danger` | `text` | Error notes, Forget this Mac, a failed connect. Always bold, with the error icon. |
| `warn`   | `blue` | Warning notes, high usage (90% or more), a stale reading.                         |
| `banner` | `well` | The background of the stale banner.                                               |

### Status

| State     | Word    | Icon      | Label colour and weight | Icon colour |
| --------- | ------- | --------- | ----------------------- | ----------- |
| `blocked` | Waiting | clock     | `blue`, semibold        | `blue`      |
| `error`   | Error   | triangle  | `text`, bold            | `text`      |
| `working` | Working | open ring | `text`, medium          | `blue`      |
| `done`    | Done    | check     | `muted`, medium         | `blue`      |
| `idle`    | Idle    | ring      | `muted`, medium         | `muted`     |

- `Ink.colors.status(state)` gives the label colour, `statusIcon(state)` the icon colour, and `statusWeight(state)` the weight. An unknown state is idle.
- Urgency (Home, space detail) sorts by this order: blocked, error, done, working, idle.
- The Agents screen groups by this order: Needs approval, Errors, Working, Done, Idle. An unknown state goes in Idle, last.

### Terminal palette

The live view uses this palette in both modes. The values are in `assets/xterm/live.html`. Kotlin has the background and the text as `Ink.terminalBg` and `Ink.terminalFg`.

| Role       | Colour    |
| ---------- | --------- |
| Background | `#080E18` |
| Text       | `#E0E6ED` |
| Cursor     | `#E0E6ED` |

The ANSI colours did not change from Pane. They work on both backgrounds.

## 4. Type

- **Text:** the system sans (`FontFamily.Default`).
- **Code:** JetBrains Mono 2.304, Regular and Bold, in `res/font/`. The license (SIL Open Font License 1.1) is in `assets/licenses/JetBrainsMono-OFL.txt`, and the APK contains it.
- **Live view:** xterm keeps its own monospace font. It does not load JetBrains Mono.

| Style       | Kotlin               | Size / line (sp) | Weight   | Use                                           |
| ----------- | -------------------- | ---------------- | -------- | --------------------------------------------- |
| `display`   | `Ink.type.display`   | 32 / 38          | Semibold | Title of a root screen ("Home").              |
| `head`      | `Ink.type.head`      | 19 / 24          | Semibold | Title of a detail screen, a question.         |
| `title`     | `Ink.type.title`     | 16 / 22          | Semibold | Row names, section headings.                  |
| `body`      | `Ink.type.body`      | 15 / 22          | Regular  | Body text, messages, field input.             |
| `label`     | `Ink.type.label`     | 14 / 20          | Medium   | Buttons, segments, short labels.              |
| `caption`   | `Ink.type.caption`   | 13 / 18          | Regular  | Meta lines, state words, hints.               |
| `code`      | `Ink.type.code`      | 13 / 20          | Regular  | Commands, diffs. Mono.                        |
| `codeSmall` | `Ink.type.codeSmall` | 12 / 18          | Regular  | Tool steps, terminal text, connect log. Mono. |
| `digits`    | `Ink.type.digits`    | 44 / 52          | Bold     | The pairing code. Mono.                       |

## 5. Spacing and shape

| Token                  | Value               | Use                                     |
| ---------------------- | ------------------- | --------------------------------------- |
| `Ink.space.pad`        | 16 dp               | Screen side margin, group inner margin. |
| `Ink.space.radius`     | 15 dp               | Corners of groups, buttons and fields.  |
| `Ink.space.touch`      | 48 dp               | Minimum tap target.                     |
| `Ink.space.line`       | 1 dp                | Every border and rule.                  |
| `Ink.space.xs` to `xl` | 4, 8, 10, 12, 16 dp | Gaps and padding.                       |

- `InkShape` is the 15 dp shape. `InkShapes` gives it to Material 3.
- Nothing has elevation or a shadow.

## 6. Components

| Component                                 | Use                                                                                                         |
| ----------------------------------------- | ----------------------------------------------------------------------------------------------------------- |
| `InkHeader`, `Hub`                        | Top of a screen: back or menu key, title, subtitle or the hub line, trailing keys.                          |
| `InkKey`                                  | Round 48 dp key with one icon and a label for screen readers.                                               |
| `InkIcon`                                 | One `ic_ink_*` icon, tinted.                                                                                |
| `StatePill`                               | A state's icon and word, in its colour and weight.                                                          |
| `SectionHeading`                          | Section title with a count. A request heading is blue with a pale count.                                    |
| `InkGroup`, `InkDivider`                  | Rounded group of rows, and the rule between two rows.                                                       |
| `InkRow`, `Slot`, `FolderSlot`, `Chevron` | Row: leading slot, name, meta and sub line, trailing chevron or state.                                      |
| `Segmented`                               | Segmented control: Transcript, Live and Summary, or New tab and New space.                                  |
| `BottomBar`, `Destination`                | The four roots, with a badge for the blocked count.                                                         |
| `InkDrawer`                               | Material 3 modal drawer. It opens only from the menu key.                                                   |
| `InkButton`                               | Primary (filled) or secondary (outlined) button, 48 dp high, with an optional icon.                         |
| `InkField`                                | Text field with its label above.                                                                            |
| `ChoiceRow`                               | A row with a radio mark: the agent in Create.                                                               |
| `SelectField`, `SelectOption`             | A drop-down field: the space or the folder in Create.                                                       |
| `SearchField`                             | Search box with a clear key.                                                                                |
| `FoldHeading`                             | Fold heading: icon, label, count, chevron.                                                                  |
| `InkSheet`                                | Bottom sheet with rounded top corners. It can lock while a request runs.                                    |
| `Composer`                                | The "/" key (Claude Code only), the message field and the send key.                                         |
| `ConnectionBanner`                        | Connecting (endpoint log) or "Hub not connected" with the age and Retry.                                    |
| `InkSwitch`                               | The on and off pill. The row around it toggles.                                                             |
| `Spinner`                                 | The working icon, turning.                                                                                  |
| `InkNote`, `NoteKind`                     | Result of an action on the well colour: Ok (blue check), Warn (blue), Error (bold, error icon).             |
| `CodeBlock`                               | Command, diff or prompt text in mono. No wrap. It scrolls sideways. The card around it scrolls up and down. |
| `bottomRule()`, `topRule()`               | 1 dp rule under or over an element.                                                                         |

## 7. Navigation

The app has two ways to move: the bottom bar and the drawer.

- **Bottom bar:** Home, Spaces, Agents and Settings, the four roots. It shows on the roots only. Agents has a badge with the blocked count.
- **Drawer:** the menu key on Home opens it. It holds the four roots, Usage limits, New tab and New space.
- **Back:** a stack in `App.kt` (`push`, `pop`, `startStack`). Back returns to the previous screen. From a root, Back returns to Home. At Home, Back leaves the app.
- **Reset:** pairing and Forget this Mac reset the stack to Home.
- **Notification:** a notification opens the agent with Home under it, also when the app already runs. The agent opens after the unlock. While Create shows, the agent opens after the user leaves Create with Back.
- **Saved state:** each screen on the stack keeps its draft, scroll, search and folds. The stack and this state outlive a relock and a recreation of the activity (a rotation, a mode or font scale change). Pairing and Forget clear them.

This diagram shows the screens that each screen opens.

```mermaid
flowchart TD
  H[Home] --> A[Agent]
  H --> SD[Space detail]
  S[Spaces] --> SD
  S --> A
  G[Agents] --> A
  SD --> A
  SD --> C[Create]
  H --> C
  H --> U[Usage limits]
  T[Settings] --> U
```

## 8. Screens

- **Home:** "Needs approval" lists the blocked agents, each with a blue request slot, the space and the prompt. "All spaces" lists each space with its agent count and its most urgent state, with the state's icon. The header has the menu key, the usage key and New tab.
- **Spaces:** a search box and a tree. Each space card opens to its agents and their states. A tap on the space opens space detail. A search shows the matching agents in every space.
- **Space detail:** the agents by urgency, with the app, the task and the state. New tab shows, except for the `closed` and `other` groups.
- **Agents:** a search box and the status groups as folds. Done and Idle start closed. A star marks a favourite. Favourites sort first in their group, and `Store` keeps them until Forget.
- **Agent:** the header has the name, "space · app · model · kind" and the state pill. The segments are Transcript, Live and Summary.
  - Transcript: your messages show in a tinted card, and the agent's replies under its name. Tool steps fold into one "3 steps · Bash git status" row. The working row ends the list. Tables in a reply scroll sideways.
  - Live: the read-only xterm view on the terminal background, with the size and "pinch to zoom" under it.
  - Summary: the outcome, a pending request with a button, the latest exchange, the activity and the original request. The activity names the last tool and one short top-level field of its input (description, command, Codex's cmd, file path or pattern). A list of words shows joined with spaces. A part with no data does not show. The last message to the agent starts the current turn. Claude Code's "[Request interrupted …]" line is not a message. The outcome is the agent's last reply after it, with light markdown and its tables as tables. The latest exchange shows light markdown, and a table there as its cells' plain text. A turn with no reply yet has no outcome. The original request shows only when all pages are loaded.
- **Usage limits:** a fold for each provider with its plan, the meters, the percentage and the time to the reset. The refresh key reads usage again. A visit reads usage too.
- **Create:** the segments New tab and New space, a drop-down for the space or the recent folder, Claude Code or Codex, and an optional first message. Back is off while a start runs. After an unknown outcome, Start stays off, also after a relock or a recreation. A start that a relock or a recreation cut off shows as an unknown outcome.
- **Settings:** the pairing data, the alerts switch, Usage limits and Forget this Mac.
- **Pair and Lock:** the Ink tokens and components. The lock screen shows only the app name and Unlock.

## 9. Patterns

- **Decision card:** a permission prompt shows as a card in the composer's place, under Transcript and Live.
  - The card has the request icon, the prompt text, the kind and the turn.
  - The command always shows in a `CodeBlock`, also for a view-only prompt. The kind, the turn and the command scroll in a body of at most 260 dp or one third of the screen. The body gets only the height that the title and the keys leave, so the keys stay in reach in a short window.
  - Deny and Approve stay under the body, and the refresh key (Reload) stays in the title, so they are always in reach. A refusal shows above Deny and Approve as an Error note.
- **Question:** a question opens in `InkSheet` over any segment.
  - The sheet has the app, the question and a row for each option. The last paragraph of the question is the heading. The lines before it (the Mac's tab line, the answers so far) show in small muted text. A multi-select option is a check box, and Next ends the multi-select.
  - An empty "Type something" field on the Mac shows a text field.
  - A tap on an option presses its key at once.
  - The close key and a swipe leave an "Answer question" button in the composer's place.
- **View-only prompt:** "Answer this on the Mac." in bold with the error icon. No keys show.
- **Decisions:** every decision sends the turn and hash of the prompt on the screen. Summary and its pending button never send a decision.
- **Composer:** it shows under Transcript and Live while the agent is not blocked, also for an agent in error. It clears after a send returns a result. The "/" key and the skill list show for Claude Code only. The skill list takes its height from the transcript, at most a third of the screen, and scrolls inside it, so the composer always shows above the keyboard.
- **Result of an action:** an `InkNote` under the segments. Ok is applied or sent. An applied Approve or Deny names the action: "Approved. The agent continues." or "Denied.". An answer that landed shows no note: the question's next screen is the feedback. Warn is sent but not confirmed, uncertain or an unknown outcome. Error is a refusal.
- **Connecting:** before the first data, the `ConnectionBanner` shows `$ herdr-remote connect`, one line for each endpoint ("Wi-Fi · 192.0.2.14") and a blue block cursor. It has no Cancel, because the repository keeps trying.
- **Not connected:** after the first data, the banner says "Hub not connected" with the age of the data and Retry. Retry only wakes the reconnect loop: it starts no second stream and clears nothing. The old data stays at 45% and stays clickable. The agent screen shows a one-line banner.
- **Usage warnings:** the usage key shows a dot in the warning colour. At 90% or more, the percentage and the fill are blue. At 100%, "Limit reached" is bold with the error icon. After 30 min, the reading is stale and its values dim.
- **Motion:** the connect cursor blinks. The working icon turns wherever it shows: the state pill, the fold heading, the state of a space and the working row. Nothing moves when "Remove animations" is on.
- **Copy:** a long press on a message selects its text. Each copy is marked sensitive, so Android hides its preview.

## 10. Icons and app icon

- **UI icons:** `ic_ink_*.xml`, 24 dp stroke icons with round ends. The screen tints them. `ic_ink_star_on` and `ic_ink_folder_fill` are the filled forms.
- **Lock icon:** `ic_lock`, on the lock screen.
- **App icon:** a split terminal pane. It did not change with Ink.
  - Launcher: `res/mipmap-anydpi/ic_launcher.xml`, with `ic_launcher_foreground`, the background colour `ic_launcher_background` (`#191C26`) and the themed layer `ic_launcher_monochrome`.
  - Notifications: `res/drawable/ic_stat_herdr.xml`, the same shapes in white.

## 11. Add a screen

1. Find the screen or its pattern in `design/ink.html`. Check it in light and dark mode.
2. Start the screen with `InkHeader`.
3. Build the content from the components in section 6.
4. Check the screen in light and dark mode, at font scale 0.9 and 1.3.
5. Check that no tap target is smaller than 48 dp.

## 12. Known differences from the prototype

- **No Terminal or shell:** the phone starts only Claude Code and Codex ([ADR 0031](adr/0031-tabs-and-spaces-from-the-phone.md)). Create has no Terminal option, and the tree has no shell rows.
- **No Cancel:** the connecting state has no Cancel, because the repository reconnects by itself.
- **Composer while blocked:** the prototype ends the log with the decision card and hides the composer for an agent in error. The app puts the card in the composer's place, also under Live, and keeps the composer for an agent in error.
- **Live view font:** xterm keeps its own monospace font.
- **Question options:** a tap on an option answers at once, as on the Mac. The prototype selects first and then submits.
- **Request titles:** the API has no short title for a request. The card shows the prompt text.
- **Table cells:** a table cell is one line. A long cell makes its column wide, and the table scrolls sideways.
- **Hub animation:** the connecting banner has no animated hub drawing.
