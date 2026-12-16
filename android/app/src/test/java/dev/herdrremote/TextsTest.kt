package dev.herdrremote

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight
import dev.herdrremote.net.ApiException
import dev.herdrremote.net.PromptOption
import dev.herdrremote.net.PromptView
import dev.herdrremote.net.TranscriptItem
import dev.herdrremote.net.UnreachableException
import dev.herdrremote.ui.Entry
import dev.herdrremote.ui.Texts
import dev.herdrremote.ui.decisionRequest
import dev.herdrremote.ui.endpointKind
import dev.herdrremote.ui.fold
import dev.herdrremote.ui.markdown
import dev.herdrremote.ui.mergeTail
import dev.herdrremote.ui.questionParts
import dev.herdrremote.ui.theme.JetBrainsMono
import dev.herdrremote.ui.theme.NoteKind
import java.io.IOException
import java.net.SocketTimeoutException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TextsTest {
    @Test
    fun newestPageMergesOntoLoadedItems() {
        fun items(vararg t: String) = t.map { TranscriptItem("assistant", "text", it, 1) }
        // The window moved on by one item: the earlier pages stay, the new item comes after.
        assertEquals(
            items("a", "b", "c", "d", "e"),
            mergeTail(items("a", "b", "c", "d"), items("c", "d", "e")),
        )
        // The same page: nothing changes.
        assertEquals(items("a", "b"), mergeTail(items("a", "b"), items("a", "b")))
        // Repeated items: the longest overlap wins, so nothing is shown twice.
        assertEquals(
            items("x", "y", "x", "y", "z"),
            mergeTail(items("x", "y", "x", "y"), items("x", "y", "x", "y", "z")),
        )
        // Nothing loaded yet: the page.
        assertEquals(items("a"), mergeTail(emptyList(), items("a")))
        // No overlap (another file, or terminal text): null, so the caller replaces.
        assertNull(mergeTail(items("a", "b"), items("c")))
    }

    @Test
    fun onlyToolStepsFold() {
        val ask = TranscriptItem("user", "text", "ask")
        val note = TranscriptItem("assistant", "text", "let me look")
        val call = TranscriptItem("assistant", "tool_call", "Bash ls")
        val out = TranscriptItem("user", "tool_result", "a b")
        val answer = TranscriptItem("assistant", "text", "done")
        val run = TranscriptItem("assistant", "tool_call", "Bash make")
        assertEquals(
            listOf(
                Entry(listOf(ask), false),
                Entry(listOf(call, out), true),
                Entry(listOf(note), false),
                Entry(listOf(run), true),
                Entry(listOf(answer), false),
                // A turn that runs: its text shows, and its last run of steps folds.
                Entry(listOf(ask), false),
                Entry(listOf(note), false),
                Entry(listOf(run), true),
            ),
            fold(listOf(ask, call, out, note, run, answer, ask, note, run)),
        )
        // No tool steps (terminal text, or a plain answer): nothing folds.
        assertEquals(listOf(Entry(listOf(answer), false)), fold(listOf(answer)))
    }

    @Test
    fun markdownMarksGo() {
        val md =
            markdown(
                "# Head\nRun `git status`, **then** 2 * 3 and ```fence``` `` `x` ``",
                Color.Red,
            )
        assertEquals("Head\nRun git status, then 2 * 3 and ```fence``` `x`", md.text)
        val styles = md.spanStyles.map { md.text.substring(it.start, it.end) to it.item }
        assertEquals(
            listOf(
                "Head" to SpanStyle(fontWeight = FontWeight.Bold),
                "git status" to SpanStyle(color = Color.Red, fontFamily = JetBrainsMono),
                "then" to SpanStyle(fontWeight = FontWeight.Bold),
                "`x`" to SpanStyle(color = Color.Red, fontFamily = JetBrainsMono),
            ),
            styles,
        )
    }

    @Test
    fun everyResultAndReasonHasWords() {
        for (r in listOf("applied", "sent_unconfirmed", "uncertain", "outcome_unknown", "sent")) {
            assertTrue(r, Texts.result(r).length > 5 && Texts.result(r) != r)
        }
        assertTrue(
            Texts.result("outcome_unknown").contains("Check the transcript before you send again")
        )
        assertTrue(Texts.result("uncertain").contains("Check the transcript"))
        for (reason in
            listOf(
                "stale",
                "changed",
                "already_answered",
                "mac_in_use",
                "not_actionable",
                "blocked",
                "not_agent",
                "expired_request",
                "cursor",
            )) {
            val t = Texts.error(ApiException(409, "x", reason, 4200))
            assertTrue(reason, t.length > 10 && !t.contains("_"))
        }
        assertEquals(
            "Someone is using the Mac right now (idle 4 s). Try again when it is free.",
            Texts.error(ApiException(409, "x", "mac_in_use", 4200)),
        )
        assertTrue(Texts.error(ApiException(429, "too many actions")).contains("Too fast"))
        assertTrue(Texts.error(ApiException(503, "hc unavailable")).contains("Herdr"))
        assertTrue(Texts.error(UnreachableException("x")).contains("not reachable"))
        assertTrue(Texts.error(RuntimeException("boom")).contains("Outcome unknown"))
    }

    @Test
    fun anActionKeepsTheDaemonsReasonAndNothingElse() {
        assertEquals(
            "The prompt has moved on. Reload it.",
            Texts.actionError(ApiException(409, "x", "stale")),
        )
        assertEquals(
            "The Mac cannot reach Herdr right now.",
            Texts.actionError(ApiException(503, "hc unavailable")),
        )
        for (e in
            listOf(
                UnreachableException("x"),
                SocketTimeoutException("timeout"),
                IOException("reset"),
                RuntimeException("boom"),
            )) {
            assertEquals(
                e.toString(),
                "Outcome unknown. Check the transcript before you send again.",
                Texts.actionError(e),
            )
        }
    }

    @Test
    fun theRefreshAfterAnActionKeepsTheActionsNote() {
        val note = Texts.result("outcome_unknown")
        assertEquals(note, Texts.refreshError(note, UnreachableException("x"), manual = false))
        assertEquals(null, Texts.refreshError(null, UnreachableException("x"), manual = false))
        assertEquals(
            "The Mac is not reachable.",
            Texts.refreshError(note, UnreachableException("x"), manual = true),
        )
    }

    @Test
    fun aNoteLooksLikeItsOutcome() {
        assertEquals(NoteKind.Ok, Texts.kind(Texts.result("applied")))
        for (d in listOf("approve", "deny")) assertEquals(
            d,
            NoteKind.Ok,
            Texts.kind(Texts.result("applied", d)),
        )
        assertEquals(NoteKind.Ok, Texts.kind(Texts.result("sent")))
        for (r in listOf("sent_unconfirmed", "uncertain", "outcome_unknown")) assertEquals(
            r,
            NoteKind.Warn,
            Texts.kind(Texts.result(r)),
        )
        assertEquals(
            NoteKind.Error,
            Texts.kind(Texts.error(ApiException(409, "x", "mac_in_use", 4200))),
        )
        assertEquals(NoteKind.Error, Texts.kind("Unlock the app first."))
    }

    @Test
    fun endpointsAreWifiOrTailscale() {
        assertEquals("Wi-Fi", endpointKind("192.168.1.24"))
        assertEquals("Wi-Fi", endpointKind("10.0.0.5"))
        assertEquals("Tailscale", endpointKind("100.101.2.3"))
        assertEquals("Wi-Fi", endpointKind("100.128.2.3"))
        assertEquals("Tailscale", endpointKind("zeus-mbp.tail3c2e.ts.net"))
    }

    @Test
    fun onlyAPermissionPromptIsApprovable() {
        val permission = PromptView(kind = "permission", actionable = true)
        assertTrue(permission.approvable)
        // The text field has no options, but Approve would press a key that nobody meant.
        assertFalse(permission.copy(kind = "question", input = true).approvable)
        assertFalse(permission.copy(options = listOf(PromptOption("1", "Red"))).approvable)
        assertFalse(permission.copy(actionable = false).approvable)
        assertEquals("Small", PromptOption("1", "[✔] Small", checked = true).name)
        assertEquals("[x] y", PromptOption("1", "[x] y").name)
    }

    @Test
    fun anActionCarriesTheDrawnPrompt() {
        // The screen drew turn 3; a newer read (turn 4) must not change what the tap sends.
        val drawn = PromptView(kind = "question", turn = 3, promptHash = "drawn", actionable = true)
        val req = decisionRequest(drawn, "id", "answer", key = "2")
        assertEquals(3L, req.turn)
        assertEquals("drawn", req.promptHash)
        assertEquals("2", req.key)
        assertEquals("Teal", decisionRequest(drawn, "id", "text", text = "Teal").text)
    }

    @Test
    fun aQuestionsLastParagraphIsItsHeading() {
        // The Mac's tab line is small; only the question is the heading.
        assertEquals(
            "Ask  Colour ✔   Sizes   Submit" to "Which sizes?",
            questionParts("  Ask  Colour ✔   Sizes   Submit\n\n  Which sizes?\n"),
        )
        // The answers so far, before the last question, stay small too.
        assertEquals(
            "Tabs\n\nColour → Green\nSizes → Small" to "Ready to submit your answers?",
            questionParts(
                "Tabs\n \nColour → Green\n  Sizes → Small\n\nReady to submit your answers?"
            ),
        )
        // One paragraph: all of it is the heading.
        assertEquals(
            "" to "Which colour?\n(Red · Green)",
            questionParts("  Which colour?\n  (Red · Green)"),
        )
    }

    @Test
    fun theNoteNamesTheDecision() {
        assertEquals("Approved. The agent continues.", Texts.result("applied", "approve"))
        assertEquals("Denied.", Texts.result("applied", "deny"))
        assertEquals("Approved. The agent continues.", Texts.decisionNote("applied", "approve"))
        // An answer that landed shows as the question's next screen: no note.
        assertEquals(null, Texts.decisionNote("applied", "answer"))
        assertEquals(null, Texts.decisionNote("applied", "text"))
        // An answer that did not land still says why.
        assertEquals(Texts.result("uncertain"), Texts.decisionNote("uncertain", "answer"))
        // Another result keeps its words.
        assertEquals(Texts.result("uncertain"), Texts.result("uncertain", "deny"))
    }
}
