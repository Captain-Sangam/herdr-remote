package dev.herdrremote

import androidx.compose.ui.text.style.TextAlign
import dev.herdrremote.ui.MessageBlock
import dev.herdrremote.ui.flattenTables
import dev.herdrremote.ui.messageBlocks
import dev.herdrremote.ui.tableCells
import org.junit.Assert.assertEquals
import org.junit.Test

class TableTest {
    @Test
    fun aTableWithItsTextAround() {
        val msg =
            listOf(
                    "I updated the pairing screen.",
                    "",
                    "| Check | Result | Time |",
                    "| :--- | :-: | ---: |",
                    "| Pairing code | Two groups | 1 s |",
                    "| Debug build | **Passed** |",
                    "",
                    "Done.",
                )
                .joinToString("\n")
        assertEquals(
            listOf(
                MessageBlock.Text("I updated the pairing screen."),
                MessageBlock.Table(
                    listOf("Check", "Result", "Time"),
                    listOf(TextAlign.Start, TextAlign.Center, TextAlign.End),
                    listOf(
                        listOf("Pairing code", "Two groups", "1 s"),
                        listOf("Debug build", "**Passed**"),
                    ),
                ),
                MessageBlock.Text("Done."),
            ),
            messageBlocks(msg),
        )
    }

    @Test
    fun noDelimiterRowIsNoTable() {
        val msg = "| a | b |\n| c | d |"
        assertEquals(listOf(MessageBlock.Text(msg)), messageBlocks(msg))
        // A delimiter row with another number of cells is no table either.
        val odd = "| a | b |\n| --- |"
        assertEquals(listOf(MessageBlock.Text(odd)), messageBlocks(odd))
    }

    @Test
    fun aPipeInInlineCodeDoesNotSplitACell() {
        assertEquals(listOf("Command", "`ls | wc -l`"), tableCells("| Command | `ls | wc -l` |"))
        assertEquals(listOf("a|b", "c"), tableCells("| a\\|b | c |"))
        val table = messageBlocks("| Cmd | Note |\n| --- | --- |\n| `a | b` | pipe |").single()
        assertEquals(listOf(listOf("`a | b`", "pipe")), (table as MessageBlock.Table).rows)
    }

    @Test
    fun anIndentedLineIsCode() {
        assertEquals(null, tableCells("    | a | b |"))
        assertEquals(null, tableCells("\t| a | b |"))
        val msg = "    | a | b |\n    | --- | --- |"
        assertEquals(listOf(MessageBlock.Text(msg)), messageBlocks(msg))
    }

    @Test
    fun aShellPipelineStaysText() {
        val msg = "Run this:\nps aux | grep herdr | wc -l\ncat log | sort"
        assertEquals(listOf(MessageBlock.Text(msg)), messageBlocks(msg))
        // Inside a fence, even a real table stays as written.
        val fenced = "```\n| a | b |\n| - | - |\n```"
        assertEquals(listOf(MessageBlock.Text(fenced)), messageBlocks(fenced))
    }

    @Test
    fun aPreviewShowsATableAsPlainCells() {
        val msg = "Here:\n\n| Column A | Column B |\n| --- | --- |\n| Row 1, A | Row 1, B |"
        assertEquals("Here:\nColumn A · Column B\nRow 1, A · Row 1, B", flattenTables(msg))
        // Text with no table stays as it is.
        assertEquals("a | b", flattenTables("a | b"))
    }
}
