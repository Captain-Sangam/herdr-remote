package dev.herdrremote.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.herdrremote.R
import dev.herdrremote.net.Agent
import dev.herdrremote.net.PromptView
import dev.herdrremote.net.TranscriptItem
import dev.herdrremote.ui.theme.Ink
import dev.herdrremote.ui.theme.InkButton
import dev.herdrremote.ui.theme.InkDivider
import dev.herdrremote.ui.theme.InkGroup
import dev.herdrremote.ui.theme.InkIcon
import dev.herdrremote.ui.theme.InkShape
import dev.herdrremote.ui.theme.SectionHeading
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

/** A decision the agent waits for. [question] is a question; otherwise a permission prompt. */
data class Pending(val question: Boolean, val detail: String)

/** The last message to the agent ([from] is empty for you) and the agent's reply to it. */
data class Exchange(val from: String, val text: String, val reply: String?)

/** The tool steps of the current turn: how many, and the last call. */
data class Activity(val steps: Int, val last: String)

/** What the Summary segment shows. A part with no data is null, and does not show. */
data class Summary(
    val title: String,
    val outcome: String?,
    val pending: Pending?,
    val latest: Exchange?,
    val activity: Activity?,
    val original: String?,
)

/** The agent's text. A `system` item (a record too large to show) is not a reply. */
private fun reply(it: TranscriptItem) = it.kind == "text" && it.role == "assistant"

/**
 * A message to the agent. Claude Code's "[Request interrupted by user …]" line, which a Deny or an
 * interrupt writes, is not one.
 */
private fun user(it: TranscriptItem) =
    it.kind == "text" && it.role == "user" && !it.text.startsWith("[Request interrupted")

/** The fields of a tool call's input that say best what it does, in this order. */
private val stepFields = listOf("description", "command", "cmd", "file_path", "pattern")

/**
 * How deep [end] sits in the JSON of [text]: 1 is the top level of the call's input. -1 inside a
 * string. The scan works on a cut input too.
 */
private fun depthAt(text: String, end: Int): Int {
    var depth = 0
    var inString = false
    var escape = false
    for (c in text.substring(0, end)) when {
        escape -> escape = false
        inString && c == '\\' -> escape = true
        c == '"' -> inString = !inString
        inString -> {}
        c == '{' || c == '[' -> depth++
        c == '}' || c == ']' -> depth--
    }
    return if (inString) -1 else depth
}

/**
 * A top-level field of a call's input, read from the text: a string, or an array of strings joined
 * with spaces (Codex's `{"cmd": ["bash", "-lc", "ls"]}`). A field of the same name deeper in the
 * input (an option's description) does not count.
 */
private fun stepField(text: String, key: String): String? {
    val raw =
        Regex(""""$key"\s*:\s*("(?:[^"\\]|\\.)*"|\[(?:[^\]"]|"(?:[^"\\]|\\.)*")*\])""")
            .findAll(text)
            .firstOrNull { depthAt(text, it.range.first) == 1 }
            ?.groupValues
            ?.get(1) ?: return null
    return when (val v = runCatching { Json.parseToJsonElement(raw) }.getOrNull()) {
        is JsonArray -> v.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }.joinToString(" ")
        is JsonPrimitive -> v.content
        else -> raw.removeSurrounding("\"")
    }
}

/**
 * A tool call as one short line: its name and the first of [stepFields] in its input ("Bash · Run
 * the tests"). Without one, the call's first line. The daemon may cut a long input, so this reads
 * the field from the text, not from whole JSON.
 */
fun stepLine(text: String): String {
    val name = text.substringBefore(' ').substringBefore('\n')
    for (key in stepFields) {
        val value = stepField(text, key)?.takeIf { it.isNotBlank() } ?: continue
        return "$name · ${value.lineSequence().first()}"
    }
    return text.lineSequence().first()
}

/**
 * Summary from data the app already holds: the agent, its prompt and the loaded transcript [items].
 * - The last message to the agent (from you or from another sender) starts the current turn. The
 *   outcome and the latest reply are the agent's last text after it. With no message, the outcome
 *   is the agent's last text. A turn with no reply yet has no outcome.
 * - The original request is the first message from you (an empty `from`), and only when [complete]:
 *   every page is loaded, so nothing older exists.
 */
fun summarize(a: Agent, p: PromptView?, items: List<TranscriptItem>, complete: Boolean): Summary {
    val pending =
        if (!a.blocked) null
        else {
            val question = (p?.kind ?: a.kind) == "question"
            Pending(
                question,
                listOfNotNull(if (question) p?.question else null, a.msg, p?.msg)
                    .firstOrNull { it.isNotBlank() }
                    .orEmpty(),
            )
        }
    val u = items.indexOfLast(::user)
    // With no message (u is -1), the turn is the whole transcript.
    val turn = items.drop(u + 1)
    val answer = turn.lastOrNull(::reply)?.text
    val latest = items.getOrNull(u)?.let { m -> Exchange(m.from, m.text, answer) }
    val calls = turn.filter { it.kind == "tool_call" }
    return Summary(
        title = a.title.ifEmpty { a.label },
        outcome = answer,
        pending = pending,
        latest = latest,
        activity = calls.lastOrNull()?.let { Activity(calls.size, stepLine(it.text)) },
        original =
            if (complete) items.firstOrNull { user(it) && it.from.isEmpty() }?.text else null,
    )
}

/**
 * The Summary segment. The pending button only opens the decision: the question sheet, or the card
 * under Transcript. It never sends one.
 */
@Composable
fun SummaryView(s: Summary, app: String, onPending: () -> Unit, modifier: Modifier = Modifier) {
    val c = Ink.colors
    Column(
        modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Ink.space.pad)
            .padding(top = 14.dp, bottom = 18.dp)
    ) {
        Text(s.title, style = Ink.type.head, color = c.text)
        // The outcome as in the transcript: light markdown, and tables as tables.
        if (s.outcome != null)
            for (b in messageBlocks(s.outcome)) when (b) {
                is MessageBlock.Text ->
                    SelectionContainer {
                        Text(
                            markdown(b.text, c.blue),
                            Modifier.padding(top = 8.dp),
                            style = Ink.type.body,
                            color = c.text,
                            maxLines = 12,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                is MessageBlock.Table -> MessageTable(b)
            }
        s.pending?.let { p ->
            Column(
                Modifier.padding(top = 16.dp)
                    .fillMaxWidth()
                    .clip(InkShape)
                    .background(c.well)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Text(
                    if (p.question) "Your answer is needed" else "Needs approval",
                    style = Ink.type.body.copy(fontWeight = FontWeight.SemiBold),
                    color = c.text,
                )
                if (p.detail.isNotEmpty())
                    Text(
                        p.detail,
                        style = Ink.type.caption,
                        color = c.muted,
                        maxLines = 6,
                        overflow = TextOverflow.Ellipsis,
                    )
                InkButton(
                    if (p.question) "Answer question" else "Review request",
                    onPending,
                    Modifier.fillMaxWidth().padding(top = 8.dp),
                    primary = true,
                    trailingIcon = R.drawable.ic_ink_arrow,
                )
            }
        }
        s.latest?.let { e ->
            SectionHeading("Latest exchange", modifier = Modifier.padding(top = 6.dp))
            InkGroup {
                RecapRow(R.drawable.ic_ink_insert, e.from.ifEmpty { "You" }, e.text)
                if (e.reply != null) {
                    InkDivider(inset = 32.dp)
                    RecapRow(R.drawable.ic_ink_agents, appName(app).ifEmpty { "Agent" }, e.reply)
                }
            }
        }
        s.activity?.let {
            SectionHeading("Activity", modifier = Modifier.padding(top = 6.dp))
            InkGroup {
                RecapRow(
                    R.drawable.ic_ink_command,
                    "${it.steps} ${if (it.steps == 1) "step" else "steps"}",
                    it.last,
                )
            }
        }
        s.original?.let {
            SectionHeading("Original request", modifier = Modifier.padding(top = 6.dp))
            SelectionContainer { Text(it, style = Ink.type.body, color = c.muted) }
        }
        if (listOf(s.outcome, s.pending, s.latest, s.activity, s.original).all { it == null })
            EmptyNote("No summary yet. The transcript has no messages.")
    }
}

@Composable
private fun RecapRow(icon: Int, label: String, value: String) {
    val c = Ink.colors
    Row(
        Modifier.fillMaxWidth().padding(vertical = 13.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        InkIcon(icon, Modifier.padding(top = 2.dp), tint = c.blue)
        Column {
            Text(
                label,
                style = Ink.type.body.copy(fontWeight = FontWeight.SemiBold),
                color = c.text,
            )
            // Light markdown; a table shows as its cells' plain text.
            Text(
                markdown(flattenTables(value), c.blue),
                Modifier.padding(top = 3.dp),
                style = Ink.type.caption,
                color = c.muted,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
