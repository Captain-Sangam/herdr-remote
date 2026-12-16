package dev.herdrremote

import dev.herdrremote.net.Agent
import dev.herdrremote.net.PromptView
import dev.herdrremote.net.TranscriptItem
import dev.herdrremote.ui.Activity
import dev.herdrremote.ui.Exchange
import dev.herdrremote.ui.Pending
import dev.herdrremote.ui.stepLine
import dev.herdrremote.ui.summarize
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SummaryTest {
    private val agent =
        Agent(address = "t1", tab = "android", state = "done", title = "Update the pairing screen")
    private val ask = TranscriptItem("user", "text", "Split the pairing code.")
    private val reply = TranscriptItem("assistant", "text", "I split the code into two groups.")
    private val call = TranscriptItem("assistant", "tool_call", "Bash ./gradlew assembleDebug\n…")
    private val out = TranscriptItem("tool", "tool_result", "BUILD SUCCESSFUL")
    private val review =
        TranscriptItem("user", "text", "Check the error layout too.", from = "review · t1zq")
    private val checked = TranscriptItem("assistant", "text", "The error layout is unchanged.")

    @Test
    fun noToolSteps() {
        val s = summarize(agent, null, listOf(ask, reply), complete = true)
        assertEquals("Update the pairing screen", s.title)
        assertEquals(reply.text, s.outcome)
        assertEquals(Exchange("", ask.text, reply.text), s.latest)
        assertNull(s.activity)
        assertNull(s.pending)
        assertEquals(ask.text, s.original)
    }

    @Test
    fun theStepsOfTheCurrentTurn() {
        val s = summarize(agent, null, listOf(ask, call, out, call, reply), complete = true)
        assertEquals(Activity(2, "Bash ./gradlew assembleDebug"), s.activity)
    }

    @Test
    fun noUserItem() {
        val s = summarize(agent, null, listOf(reply), complete = true)
        assertNull(s.latest)
        assertNull(s.original)
        assertEquals(reply.text, s.outcome)
    }

    @Test
    fun pagesLeftHideTheOriginalRequest() {
        val s = summarize(agent, null, listOf(ask, reply), complete = false)
        assertNull(s.original)
        // The rest still shows.
        assertEquals(Exchange("", ask.text, reply.text), s.latest)
    }

    @Test
    fun anAgentMessageFromAnotherSender() {
        val s = summarize(agent, null, listOf(ask, reply, review, checked), complete = true)
        // The latest exchange names the sender; the original request is still yours.
        assertEquals(Exchange("review · t1zq", review.text, checked.text), s.latest)
        assertEquals(ask.text, s.original)
        // With only the other sender's message, there is no original request.
        assertNull(summarize(agent, null, listOf(review, checked), complete = true).original)
    }

    @Test
    fun aBlockedQuestion() {
        val a = agent.copy(state = "blocked", kind = "question", msg = "answer: Which layout?")
        val p = PromptView(kind = "question", question = "How should I group the code?", turn = 4)
        assertEquals(
            Pending(true, "How should I group the code?"),
            summarize(a, p, listOf(ask), true).pending,
        )
        // Before the prompt loads, the status names the question.
        assertEquals(
            Pending(true, "answer: Which layout?"),
            summarize(a, null, listOf(ask), true).pending,
        )
    }

    @Test
    fun aPermissionPrompt() {
        val a =
            agent.copy(state = "blocked", kind = "permission", msg = "approve Bash: go test ./...")
        val p = PromptView(kind = "permission", block = "go test ./...", actionable = true)
        assertEquals(
            Pending(false, "approve Bash: go test ./..."),
            summarize(a, p, listOf(ask, call), true).pending,
        )
    }

    @Test
    fun aTranscriptWithOnlyTerminalText() {
        val term = TranscriptItem("terminal", "text", "$ ls\nREADME.md")
        val s = summarize(agent, null, listOf(term), complete = true)
        assertNull(s.outcome)
        assertNull(s.latest)
        assertNull(s.activity)
        assertNull(s.original)
        assertNull(s.pending)
    }

    @Test
    fun theOutcomeIsTheReplyOfTheCurrentTurn() {
        val next = TranscriptItem("user", "text", "Now add a test.")
        val working = agent.copy(state = "working")
        // A new message, no reply yet: no outcome, and the latest exchange waits for its reply.
        val s = summarize(working, null, listOf(ask, reply, next, call), complete = true)
        assertNull(s.outcome)
        assertEquals(Exchange("", next.text, null), s.latest)
        // The reply of the current turn is the agent's last text after the message.
        val done = summarize(agent, null, listOf(ask, reply, next, checked, call, reply), true)
        assertEquals(reply.text, done.outcome)
        assertEquals(Exchange("", next.text, reply.text), done.latest)
        // A message from another sender also starts a turn.
        assertNull(summarize(agent, null, listOf(ask, reply, review), true).outcome)
    }

    @Test
    fun aSystemItemIsNoReply() {
        val tooLarge = TranscriptItem("system", "text", "[record too large]")
        val s = summarize(agent, null, listOf(ask, reply, tooLarge), complete = true)
        assertEquals(reply.text, s.outcome)
        assertEquals(Exchange("", ask.text, reply.text), s.latest)
        assertNull(summarize(agent, null, listOf(ask, tooLarge), true).outcome)
    }

    @Test
    fun anInterruptIsNoMessage() {
        val stop = TranscriptItem("user", "text", "[Request interrupted by user for tool use]")
        val s = summarize(agent, null, listOf(ask, call, stop), complete = true)
        // The latest exchange stays the message before the Deny, and the turn keeps its step.
        assertEquals(Exchange("", ask.text, null), s.latest)
        assertEquals(Activity(1, "Bash ./gradlew assembleDebug"), s.activity)
        assertEquals(ask.text, s.original)
    }

    @Test
    fun aStepIsItsToolAndOneShortField() {
        val bash =
            """Bash {"command":"touch /tmp/card","description":"Create the probe card file"}"""
        assertEquals("Bash · Create the probe card file", stepLine(bash))
        assertEquals("Bash · ls -la", stepLine("""Bash {"command":"ls -la"}"""))
        assertEquals(
            "Write · /tmp/a \"b\".txt",
            stepLine("""Write {"file_path":"/tmp/a \"b\".txt","content":"hi"}"""),
        )
        assertEquals("Grep · TODO", stepLine("""Grep {"pattern":"TODO","path":"src"}"""))
        // A cut input still gives its field.
        assertEquals(
            "Bash · go test ./...",
            stepLine("""Bash {"command":"go test ./...","timeout":12"""),
        )
        // No such field, or no JSON: the first line.
        assertEquals(
            """AskUserQuestion {"questions":[]}""",
            stepLine("""AskUserQuestion {"questions":[]}"""),
        )
        assertEquals("Bash ./gradlew assembleDebug", stepLine("Bash ./gradlew assembleDebug\n…"))
        val s =
            summarize(
                agent,
                null,
                listOf(ask, TranscriptItem("assistant", "tool_call", bash)),
                true,
            )
        assertEquals(Activity(1, "Bash · Create the probe card file"), s.activity)
    }

    @Test
    fun aCodexShellStepShowsItsCommand() {
        // Codex's shell call (daemon/transcript_test.go).
        assertEquals("shell · ls", stepLine("""shell {"cmd":"ls"}"""))
        // An array of strings is joined with spaces.
        assertEquals(
            "exec_command · bash -lc ls -la",
            stepLine("""exec_command {"cmd":["bash","-lc","ls -la"],"workdir":"/tmp"}"""),
        )
        // "command" comes before "cmd".
        assertEquals(
            "shell · git status",
            stepLine("""shell {"cmd":"x","command":["git","status"]}"""),
        )
    }

    @Test
    fun aNestedFieldDoesNotCount() {
        // An option's description is not the call's own.
        val ask =
            """AskUserQuestion {"questions":[{"question":"Which colour?","options":[""" +
                """{"label":"Red","description":"Red"}]}]}"""
        assertEquals(ask, stepLine(ask))
        // The top-level field wins over a nested one before it.
        assertEquals(
            "Task · Review the diff",
            stepLine("""Task {"input":{"description":"inner"},"description":"Review the diff"}"""),
        )
        // A key inside a string value is no field either.
        assertEquals(
            "Bash · echo hi",
            stepLine("""Bash {"command":"echo hi","note":"say \"description\": x"}"""),
        )
    }
}
