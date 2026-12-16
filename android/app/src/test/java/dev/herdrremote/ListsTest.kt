package dev.herdrremote

import dev.herdrremote.net.Agent
import dev.herdrremote.net.Space
import dev.herdrremote.ui.SpacesLoad
import dev.herdrremote.ui.groupAgents
import dev.herdrremote.ui.lastUpdated
import dev.herdrremote.ui.searchAgents
import dev.herdrremote.ui.spaceState
import dev.herdrremote.ui.spaceTree
import org.junit.Assert.assertEquals
import org.junit.Test

class ListsTest {
    private fun agent(
        address: String,
        state: String,
        space: String = "web",
        tab: String = address,
    ) = Agent(address = address, state = state, space = space, tab = tab, app = "claude-code")

    @Test
    fun groupsFollowTheStatusOrderAndKeepEveryAgent() {
        val agents =
            listOf(
                agent("a", "idle"),
                agent("b", "done"),
                agent("c", "working"),
                agent("d", "blocked"),
                agent("e", "error"),
                agent("f", "starting"), // unknown: with idle, after the idle ones
                agent("g", "idle"),
            )
        val groups = groupAgents(agents, emptySet())
        assertEquals(listOf("blocked", "error", "working", "done", "idle"), groups.map { it.first })
        assertEquals(listOf("a", "g", "f"), groups.last().second.map { it.address })
        assertEquals(agents.size, groups.sumOf { it.second.size })
        // An empty group is left out.
        assertEquals(
            listOf("idle"),
            groupAgents(listOf(agent("a", "idle")), emptySet()).map { it.first },
        )
    }

    @Test
    fun starredAgentsComeFirstInTheirGroup() {
        val agents = listOf(agent("a", "idle"), agent("b", "idle"), agent("c", "idle"))
        val idle = groupAgents(agents, setOf("c")).single().second
        assertEquals(listOf("c", "a", "b"), idle.map { it.address })
        // A star does not move an agent out of its group.
        val mixed = groupAgents(listOf(agent("a", "blocked"), agent("b", "idle")), setOf("b"))
        assertEquals(
            listOf("blocked" to listOf("a"), "idle" to listOf("b")),
            mixed.map { (s, l) -> s to l.map { it.address } },
        )
    }

    @Test
    fun searchMatchesNameSpaceAndAppIgnoringCase() {
        val agents =
            listOf(
                agent("a", "idle", space = "shop-api", tab = "Billing"),
                agent("b", "idle", space = "web", tab = "docs"),
            )
        assertEquals(listOf("a"), searchAgents(agents, "bill").map { it.address })
        assertEquals(listOf("a"), searchAgents(agents, " SHOP ").map { it.address })
        assertEquals(listOf("a", "b"), searchAgents(agents, "claude").map { it.address })
        assertEquals(listOf("a", "b"), searchAgents(agents, "").map { it.address })
    }

    @Test
    fun theTreeKeepsMatchingSpacesAndAgents() {
        val web =
            Space(
                "1",
                "website",
                listOf(
                    agent("a", "idle", space = "website", tab = "docs"),
                    agent("b", "idle", space = "website", tab = "og"),
                ),
            )
        val api = Space("2", "api", listOf(agent("c", "idle", space = "api", tab = "docs-sync")))
        val empty = Space("3", "infra")
        val spaces = listOf(web, api, empty)
        // No query: every space, also one with no agents.
        assertEquals(spaces, spaceTree(spaces, "  "))
        // A space name that matches keeps all its agents.
        assertEquals(listOf(web), spaceTree(spaces, "web"))
        // Otherwise only the agents that match, and a space with none goes.
        assertEquals(
            listOf("1" to listOf("a"), "2" to listOf("c")),
            spaceTree(spaces, "DOCS").map { sp -> sp.id to sp.agents.map { it.address } },
        )
        assertEquals(emptyList<Space>(), spaceTree(spaces, "zzz"))
    }

    @Test
    fun aSpaceShowsItsMostUrgentState() {
        assertEquals(null, spaceState(emptyList()))
        assertEquals(
            "blocked" to "2 waiting",
            spaceState(listOf(agent("a", "blocked"), agent("b", "blocked"), agent("c", "error"))),
        )
        assertEquals(
            "error" to "1 error",
            spaceState(listOf(agent("a", "error"), agent("b", "done"))),
        )
        assertEquals(
            "done" to "1 done",
            spaceState(listOf(agent("a", "working"), agent("b", "done"))),
        )
        assertEquals(
            "idle" to "Idle",
            spaceState(listOf(agent("a", "idle"), agent("b", "starting"))),
        )
    }

    @Test
    fun theAgeOfTheData() {
        assertEquals("Last updated 0 s ago", lastUpdated(-5))
        assertEquals("Last updated 59 s ago", lastUpdated(59_999))
        assertEquals("Last updated 2 min ago", lastUpdated(120_000))
        assertEquals("Last updated 3 h ago", lastUpdated(3 * 3_600_000L + 5))
    }

    @Test
    fun theSpacesListSurvivesAFailedLoad() {
        val web = Space("1", "website")
        // Not loaded yet is not the same as an empty answer.
        assertEquals(false, SpacesLoad().loaded)
        val empty = SpacesLoad().after(Result.success(emptyList()))
        assertEquals(SpacesLoad(emptyList(), null, true), empty)
        // A load replaces the list and clears the error.
        val one = SpacesLoad(error = "x").after(Result.success(listOf(web)))
        assertEquals(SpacesLoad(listOf(web), null, true), one)
        // A failed load keeps the last list, with the error.
        assertEquals(
            SpacesLoad(listOf(web), "down", true),
            one.after(Result.failure(Exception("down"))),
        )
        // No API (not paired): nothing changes.
        assertEquals(one, one.after(Result.success(null)))
    }
}
