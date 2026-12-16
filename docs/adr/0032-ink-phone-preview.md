# Use 19 Ink for the phone redesign (ADR 0032)

Accepted on 2026-12-16.

## Context

The review compared the same phone screens in light and dark modes. The preferred layout and colours came from two different designs.

## Decision

Use [19 Ink](../../design/ink.html) as the reference for the phone redesign.

- Keep the grouped rows, folder icons and rounded corners from 03 Folders.
- Use the black, white and blue palette from 06 By status.
- Keep one offline prototype with 24 screens. It opens directly on Home.

## Alternatives

03 Folders used a grey background. 06 By status used flat lists. Ink keeps the folder groups visible against white with a fine outline.

## Consequences

The preview runs in a browser with sample data. It simulates hub connections and terminal commands.

The Android app uses Ink since 2026-12-16 ([design](../design.md)). The iOS app still uses Pane.

- The app builds Ink from data that it already loads. The daemon and the API did not change.
- The app has no Terminal option and no shell screen, because the launch rules in [ADR 0031](0031-tabs-and-spaces-from-the-phone.md) still apply.
- The known differences from the prototype are in [design](../design.md#12-known-differences-from-the-prototype).
