package dev.herdrremote

import dev.herdrremote.net.Space
import dev.herdrremote.ui.AppModel
import dev.herdrremote.ui.Screen
import dev.herdrremote.ui.openPending
import dev.herdrremote.ui.pop
import dev.herdrremote.ui.push
import dev.herdrremote.ui.startStack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NavTest {
    private val web = Space("1", "website")

    @Test
    fun backReturnsToTheScreenTheUserCameFrom() {
        var s = startStack(null)
        s = push(s, Screen.Spaces)
        s = push(s, Screen.SpaceDetail(web))
        s = push(s, Screen.AgentDetail("t1"))
        assertEquals(
            listOf(Screen.Home, Screen.Spaces, Screen.SpaceDetail(web), Screen.AgentDetail("t1")),
            s,
        )
        s = pop(s)!!
        assertEquals(Screen.SpaceDetail(web), s.last())
        s = pop(s)!!
        s = pop(s)!!
        assertEquals(listOf(Screen.Home), s)
        // At Home, Back leaves the app.
        assertNull(pop(s))
    }

    @Test
    fun aRootStartsAgainFromHome() {
        val deep = listOf(Screen.Home, Screen.Spaces, Screen.SpaceDetail(web))
        assertEquals(listOf(Screen.Home, Screen.AllAgents), push(deep, Screen.AllAgents))
        assertEquals(listOf(Screen.Home), push(deep, Screen.Home))
        // Back from a root goes Home.
        assertEquals(listOf(Screen.Home), pop(push(deep, Screen.Settings)))
        // The same screen twice is one entry.
        assertEquals(deep, push(deep, Screen.SpaceDetail(web)))
    }

    @Test
    fun aNotificationOpensTheAgentWithHomeUnderIt() {
        assertEquals(listOf(Screen.Home, Screen.AgentDetail("t9")), startStack("t9"))
        assertEquals(listOf(Screen.Home), pop(startStack("t9")))
        // Pairing and Forget reset the stack to Home.
        assertEquals(listOf(Screen.Home), startStack(null))
    }

    @Test
    fun usageAndCreateGoOnTop() {
        val s = push(push(startStack(null), Screen.Settings), Screen.Usage)
        assertEquals(listOf(Screen.Home, Screen.Settings, Screen.Usage), s)
        val c = push(listOf(Screen.Home, Screen.SpaceDetail(web)), Screen.Create(web))
        assertEquals(listOf(Screen.Home, Screen.SpaceDetail(web)), pop(c))
    }

    @Test
    fun aNotificationWaitsWhileCreateShows() {
        val space = listOf(Screen.Home, Screen.SpaceDetail(web))
        assertNull(openPending(null, space))
        assertEquals(listOf(Screen.Home, Screen.AgentDetail("t2")), openPending("t2", space))
        // Create, idle or with a start that runs, is left only through Back, which drops its
        // draft: the agent opens after that.
        val create = space + Screen.Create(web)
        assertNull(openPending("t2", create))
        assertEquals(
            listOf(Screen.Home, Screen.AgentDetail("t2")),
            openPending("t2", pop(create)!!),
        )
    }

    @Test
    fun forgetAndPairingStartAgain() {
        val m = AppModel()
        m.stack = listOf(Screen.Home, Screen.Spaces, Screen.SpaceDetail(web))
        m.pending = "t3"
        val gen = m.gen
        m.reset()
        assertEquals(listOf(Screen.Home), m.stack)
        assertNull(m.pending)
        // A new generation starts a new holder, so no draft passes into the next pairing.
        assertEquals(gen + 1, m.gen)
    }
}
