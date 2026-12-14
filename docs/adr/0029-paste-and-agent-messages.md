# ADR 0029: Paste wrappers and agent messages show clean

- **Status:** Accepted, 2026-12-15. Amends [ADR 0028](0028-command-tags.md).
- **Decision:** 29. It is not in the decision table of the technical design.

## Context

- Claude Code writes a long paste as `<pasted_content id="H">`, a newline, the text, a newline and `</pasted_content id="H">`. `H` is hex, and the close tag repeats it. The transcript showed the tags in the "you ›" row.
- A message from another agent comes as `<hc from="X">…</hc>`. `X` is the sender's address, sometimes with a name: `t1zq` or `t12n review-impl`. It often comes inside a paste wrapper.
- In the newest 400 transcripts on the Mac, 453 user records had a paste wrapper, all in this shape. 440 were the whole message. 13 had typed text before or after it. 437 held one whole `<hc from>` message.
- The wrapper does not depend on where the text came from: a long send from the phone can also arrive wrapped.

## Decision

- The daemon reads a Claude `user` string record that is not an ADR 0028 wrapper:
  1. **Paste:** exactly one open and one close tag, with the same hex id, a newline after the open tag and a newline before the close tag. The two tags and those two newlines go. The text is trimmed only at its ends. Typed text before or after the wrapper stays, in order.
  2. **Agent message:** if the text is then one whole `<hc from="X">body</hc>`, the item text is the body, and the item gets `from: "X"`.
- Anything else stays raw: a second wrapper, ids that differ, a pair with no framing newlines (a quote in a sentence), an `<hc from>` with text around it.
- `from` is a new optional field on a transcript item. Android labels such an item "X ›" in place of "you ›". iOS ignores it.

## Alternatives

| Alternative                                        | Why it lost                                              |
| -------------------------------------------------- | -------------------------------------------------------- |
| Remove the tags anywhere in the text               | A message that quotes a tag would lose words.            |
| Normalize blank lines inside the paste             | The user's text could change.                            |
| Put the sender into the text                       | The label and the copied text would mix.                 |
| Leave `<hc from>` raw and only drop the paste tags | The row says "you" for a message the user did not write. |

## Consequences

- A miss shows the raw text, as before. No words go.
- The API gains one optional field. Old apps ignore it.
- ADR 0028's last consequence no longer holds: paste wrappers and `<hc from>` messages now show clean. `<hc>` notes without `from` still show raw.
