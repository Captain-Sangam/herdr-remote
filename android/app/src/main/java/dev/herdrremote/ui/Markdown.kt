package dev.herdrremote.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import dev.herdrremote.ui.theme.Ink
import dev.herdrremote.ui.theme.JetBrainsMono
import dev.herdrremote.ui.theme.topRule

private val heading = Regex("^#{1,6} ")
// A code span opens and closes with the same one or two backticks; three start a fence.
private val inline = Regex("""\*\*(.+?)\*\*|(?<!`)(`{1,2})(?!`)(.+?)(?<!`)\2(?!`)""")

/**
 * Light markdown for a message: `# heading` and `**bold**` show bold, `` `code` `` shows in the
 * [code] colour, and their marks go. The rest (lists, fences) stays as written; [messageBlocks]
 * takes the tables out first.
 */
fun markdown(text: String, code: Color): AnnotatedString = buildAnnotatedString {
    text.split('\n').forEachIndexed { i, raw ->
        if (i > 0) append('\n')
        val h = heading.find(raw)
        val line = if (h == null) raw else raw.substring(h.range.last + 1)
        val start = length
        var at = 0
        for (m in inline.findAll(line)) {
            append(line, at, m.range.first)
            val (bold, _, mono) = m.destructured
            if (m.groups[1] != null)
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(bold) }
            // "`` `x` ``" shows "`x`": the spaces only keep the inner backticks apart.
            else
                withStyle(SpanStyle(color = code, fontFamily = JetBrainsMono)) {
                    append(mono.removeSurrounding(" "))
                }
            at = m.range.last + 1
        }
        append(line, at, line.length)
        if (h != null) addStyle(SpanStyle(fontWeight = FontWeight.Bold), start, length)
    }
}

/** A part of a message: text, or a markdown table. */
sealed class MessageBlock {
    data class Text(val text: String) : MessageBlock()

    data class Table(
        val head: List<String>,
        val align: List<TextAlign>,
        val rows: List<List<String>>,
    ) : MessageBlock()
}

private val indented = Regex("^( {4}|\t)")
private val fenceMark = Regex("^ {0,3}(`{3,}|~{3,})(.*)$")
private val delimiter = Regex("^:?-+:?$")

/**
 * The cells of a table line, or null when it has none. A pipe in inline code or after a backslash
 * does not split a cell. An indented line is code, not a table.
 */
fun tableCells(line: String?): List<String>? {
    if (line == null || '|' !in line || indented.containsMatchIn(line)) return null
    val text = line.trim()
    val cells = mutableListOf<String>()
    val value = StringBuilder()
    var boundary = false
    var i = 0
    while (i < text.length) {
        val ch = text[i]
        if (ch == '\\' && text.getOrNull(i + 1).let { it == '|' || it == '\\' }) {
            value.append(text[++i])
        } else if (ch == '`') {
            var end = i + 1
            while (end < text.length && text[end] == '`') end++
            val ticks = text.substring(i, end)
            val close = text.indexOf(ticks, end)
            val stop = if (close == -1) end else close + ticks.length
            value.append(text.substring(i, stop).replace("\\|", "|"))
            i = stop - 1
        } else if (ch == '|') {
            boundary = true
            if (i > 0) cells += value.toString().trim()
            value.setLength(0)
        } else value.append(ch)
        i++
    }
    if (value.isNotEmpty() || !text.endsWith("|")) cells += value.toString().trim()
    return if (boundary && cells.isNotEmpty()) cells else null
}

/**
 * Splits a message into text and tables (design/ink.html, messageContent). A table needs a header
 * line and a delimiter row ("| --- | :-: |") with as many cells; a body row with more cells ends
 * it. Lines in a code fence stay text, so a shell pipeline or terminal output never becomes a
 * table.
 */
fun messageBlocks(raw: String): List<MessageBlock> {
    if ('|' !in raw) return listOf(MessageBlock.Text(raw))
    val lines = raw.replace(Regex("\r\n?"), "\n").split('\n')
    val out = mutableListOf<MessageBlock>()
    val plain = mutableListOf<String>()
    fun flush() {
        val text = plain.joinToString("\n").trim('\n')
        if (text.isNotEmpty()) out += MessageBlock.Text(text)
        plain.clear()
    }
    var fence = ""
    var i = 0
    while (i < lines.size) {
        val line = lines[i]
        val marker = fenceMark.find(line)
        if (marker != null || fence.isNotEmpty()) {
            if (fence.isEmpty()) fence = marker!!.groupValues[1]
            else if (
                marker != null &&
                    marker.groupValues[1].startsWith(fence) &&
                    marker.groupValues[2].isBlank()
            )
                fence = ""
            plain += line
            i++
            continue
        }
        val head = tableCells(line)
        val rules = head?.let { tableCells(lines.getOrNull(i + 1)) }
        if (rules == null || rules.size != head.size || !rules.all(delimiter::matches)) {
            plain += line
            i++
            continue
        }
        flush()
        i += 2
        val rows = mutableListOf<List<String>>()
        while (i < lines.size) {
            val row = tableCells(lines[i]) ?: break
            if (row.size > rules.size) break
            rows += row
            i++
        }
        out +=
            MessageBlock.Table(
                head,
                rules.map {
                    when {
                        !it.endsWith(":") -> TextAlign.Start
                        it.startsWith(":") -> TextAlign.Center
                        else -> TextAlign.End
                    }
                },
                rows,
            )
    }
    flush()
    return out
}

/** A message with each table as plain lines of its cells ("A · B"), for a short preview. */
fun flattenTables(raw: String): String =
    messageBlocks(raw).joinToString("\n") { b ->
        when (b) {
            is MessageBlock.Text -> b.text
            is MessageBlock.Table ->
                (listOf(b.head) + b.rows).joinToString("\n") { it.joinToString(" · ") }
        }
    }

/**
 * A table in a message: it scrolls sideways on its own, so the transcript stays vertical. Each cell
 * is one line; a long cell makes its column wide.
 */
@Composable
fun MessageTable(t: MessageBlock.Table) {
    val c = Ink.colors
    val shape = RoundedCornerShape(12.dp)
    SelectionContainer {
        Row(
            Modifier.padding(vertical = 6.dp)
                .clip(shape)
                .border(Ink.space.line, c.line, shape)
                .background(c.surface)
                .horizontalScroll(rememberScrollState())
                .semantics { contentDescription = "Message table" }
        ) {
            t.head.indices.forEach { col ->
                Column(Modifier.width(IntrinsicSize.Max)) {
                    TableCell(t.head[col], t.align[col], header = true)
                    t.rows.forEach { TableCell(it.getOrElse(col) { "" }, t.align[col]) }
                }
            }
        }
    }
}

@Composable
private fun TableCell(text: String, align: TextAlign, header: Boolean = false) {
    val c = Ink.colors
    Text(
        markdown(text, c.blue),
        Modifier.fillMaxWidth()
            .widthIn(min = 72.dp)
            .then(if (header) Modifier.background(c.well) else Modifier.topRule(c.line))
            .padding(horizontal = 11.dp, vertical = 8.dp),
        style =
            Ink.type.caption.copy(
                fontWeight = if (header) FontWeight.SemiBold else FontWeight.Normal
            ),
        color = c.text,
        textAlign = align,
        maxLines = 1,
        softWrap = false,
    )
}
