package dev.herdrremote.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.herdrremote.Gate
import dev.herdrremote.HerdrRemoteApp
import dev.herdrremote.R
import dev.herdrremote.net.Agent
import dev.herdrremote.net.ApiException
import dev.herdrremote.net.LaunchRequest
import dev.herdrremote.net.RecentFolder
import dev.herdrremote.net.Space
import dev.herdrremote.net.UnreachableException
import dev.herdrremote.net.Uuid7
import dev.herdrremote.ui.theme.ConnectionBanner
import dev.herdrremote.ui.theme.FoldHeading
import dev.herdrremote.ui.theme.FolderSlot
import dev.herdrremote.ui.theme.Hub
import dev.herdrremote.ui.theme.InkButton
import dev.herdrremote.ui.theme.InkDivider
import dev.herdrremote.ui.theme.InkGroup
import dev.herdrremote.ui.theme.InkHeader
import dev.herdrremote.ui.theme.InkIcon
import dev.herdrremote.ui.theme.InkKey
import dev.herdrremote.ui.theme.InkRow
import dev.herdrremote.ui.theme.KeyButton
import dev.herdrremote.ui.theme.KeyKind
import dev.herdrremote.ui.theme.NoteKind
import dev.herdrremote.ui.theme.Pane
import dev.herdrremote.ui.theme.PaneBox
import dev.herdrremote.ui.theme.PaneField
import dev.herdrremote.ui.theme.PaneNote
import dev.herdrremote.ui.theme.SearchField
import dev.herdrremote.ui.theme.SectionHeading
import dev.herdrremote.ui.theme.Slot
import dev.herdrremote.ui.theme.StatePill
import dev.herdrremote.ui.theme.stateIcon
import dev.herdrremote.ui.theme.statusWeight
import dev.herdrremote.watch.AgentsState
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

val urgency = listOf("blocked", "error", "done", "working", "idle")

/** The place of a state in [urgency]; an unknown state sorts last. */
fun rank(state: String) = urgency.indexOf(state).let { if (it < 0) 99 else it }

fun mostUrgent(agents: List<Agent>): String = agents.map { it.state }.minByOrNull(::rank) ?: ""

/** The status groups of the Agents screen, in order (design/ink.html, sections). */
val statusGroups =
    listOf(
        "blocked" to "Needs approval",
        "error" to "Errors",
        "working" to "Working",
        "done" to "Done",
        "idle" to "Idle",
    )

/** The group of a state. An unknown state goes with idle, so no agent is ever hidden. */
fun groupOf(state: String): String = if (statusGroups.any { it.first == state }) state else "idle"

/**
 * The Agents screen's groups: each non-empty status group, starred agents first, then known states
 * before unknown ones. The stable sort keeps the space and tab order inside each.
 */
fun groupAgents(agents: List<Agent>, favorites: Set<String>): List<Pair<String, List<Agent>>> =
    statusGroups.mapNotNull { (state, _) ->
        agents
            .filter { groupOf(it.state) == state }
            .sortedWith(compareBy({ it.address !in favorites }, { rank(it.state) }))
            .takeIf { it.isNotEmpty() }
            ?.let { state to it }
    }

/** The agents whose name, space or app holds [query], ignoring case. */
fun searchAgents(agents: List<Agent>, query: String): List<Agent> {
    val q = query.trim()
    return agents.filter { a ->
        listOf(a.label, a.space, a.app).any { it.contains(q, ignoreCase = true) }
    }
}

/**
 * The Spaces tree for [query]: a space whose name matches keeps all its agents, any other space
 * keeps the agents that match, and a space with no match goes. With no query every space shows.
 */
fun spaceTree(spaces: List<Space>, query: String): List<Space> {
    val q = query.trim()
    if (q.isEmpty()) return spaces
    return spaces.mapNotNull { sp ->
        if (sp.name.contains(q, ignoreCase = true)) sp
        else searchAgents(sp.agents, q).takeIf { it.isNotEmpty() }?.let { sp.copy(agents = it) }
    }
}

/**
 * The words for a space's most urgent state: "2 waiting", "1 error", "1 done", "3 working" or
 * "Idle". Null for a space with no agents.
 */
fun spaceState(agents: List<Agent>): Pair<String, String>? {
    if (agents.isEmpty()) return null
    val s = groupOf(mostUrgent(agents))
    val n = agents.count { groupOf(it.state) == s }
    return s to
        when (s) {
            "blocked" -> "$n waiting"
            "error" -> "$n error"
            "working" -> "$n working"
            "done" -> "$n done"
            else -> "Idle"
        }
}

/** "1 agent", "4 agents". */
fun agentCount(n: Int) = "$n agent${if (n == 1) "" else "s"}"

/** The age of the data: "Last updated 12 s ago", "… 3 min ago", "… 2 h ago". */
fun lastUpdated(ageMs: Long): String {
    val s = (ageMs / 1000).coerceAtLeast(0)
    return "Last updated " +
        when {
            s < 60 -> "$s s"
            s < 3600 -> "${s / 60} min"
            else -> "${s / 3600} h"
        } +
        " ago"
}

/** A row's detail (the AgentRow rule): the prompt while blocked, else the task title. */
fun detail(a: Agent): String? = (if (a.blocked) a.msg else a.title)?.ifEmpty { null }

/** Claude Code or Codex, as the user knows them. */
fun appName(app: String): String =
    when (app) {
        "claude-code",
        "claude" -> "Claude Code"
        "codex" -> "Codex"
        else -> app
    }

/** A space's agents as the event stream knows them now. A gone agent leaves the list. */
fun liveAgents(space: Space, agents: Map<String, Agent>): List<Agent> =
    space.agents
        .map { agents[it.address] ?: it }
        .filter { agents.isEmpty() || it.address in agents }

/** The header's link state. */
fun hub(state: AgentsState): Hub =
    when {
        state.connected -> Hub.Connected
        state.updatedAt == 0L -> Hub.Connecting
        else -> Hub.Offline
    }

/** Old data stays readable but dimmed while the events stream is down. Rows stay clickable. */
fun Modifier.stale(state: AgentsState) = alpha(if (state.connected) 1f else 0.45f)

/** /v1/spaces as the screens read it. A failed load keeps the last list. */
data class SpacesLoad(
    val spaces: List<Space> = emptyList(),
    val error: String? = null,
    val loaded: Boolean = false,
)

/**
 * Loads /v1/spaces on each visit, when the agent set changes (a rename makes no event) and on each
 * change of [reload] (a tab or space that started).
 */
@Composable
fun rememberSpaces(app: HerdrRemoteApp, reload: Int = 0): SpacesLoad {
    val state by app.repository.state.collectAsStateWithLifecycle()
    var load by remember { mutableStateOf(SpacesLoad()) }
    LaunchedEffect(state.agents.keys, reload) {
        load =
            try {
                app.api()?.spaces()?.let { SpacesLoad(it, null, true) } ?: load
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                load.copy(error = e.message ?: e.javaClass.simpleName)
            }
    }
    return load
}

/**
 * "Hub not connected" with the age of the data and Retry, while the events stream is down after the
 * first data. Retry only wakes the repository's reconnect loop.
 */
@Composable
fun StaleBanner(app: HerdrRemoteApp, state: AgentsState, compact: Boolean = false) {
    if (state.connected || state.updatedAt == 0L) return
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(state.connected) {
        while (!state.connected) {
            now = System.currentTimeMillis()
            delay(1000)
        }
    }
    ConnectionBanner(
        connecting = false,
        modifier =
            Modifier.padding(
                start = if (compact) Pane.space.pad else 0.dp,
                end = if (compact) Pane.space.pad else 0.dp,
                bottom = if (compact) 6.dp else 16.dp,
                top = 4.dp,
            ),
        age = lastUpdated(now - state.updatedAt),
        onRetry = app.repository::retry,
        compact = compact,
    )
}

/** Before the first data: the endpoints the phone tries, and why a load failed. */
@Composable
fun Connecting(app: HerdrRemoteApp, error: String? = null) {
    ConnectionBanner(
        connecting = true,
        modifier = Modifier.padding(horizontal = Pane.space.pad, vertical = 4.dp),
        log = app.store.endpoints.map { "${endpointKind(it)} · $it" },
        error = error,
    )
}

/** A centred empty state: a blue icon and muted words. */
@Composable
fun EmptyNote(text: String, icon: Int? = null) {
    val c = Pane.colors
    Column(
        Modifier.fillMaxWidth().padding(vertical = 30.dp, horizontal = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (icon != null) InkIcon(icon, tint = c.blue, size = 32.dp)
        Text(text, style = Pane.type.body, color = c.muted, textAlign = TextAlign.Center)
    }
}

/** "4 agents · 1 waiting", the state in its own colour and weight. */
@Composable
fun spaceMeta(agents: List<Agent>): AnnotatedString {
    val c = Pane.colors
    return buildAnnotatedString {
        append(agentCount(agents.size))
        spaceState(agents)?.let { (s, words) ->
            append(" · ")
            withStyle(SpanStyle(color = c.status(s), fontWeight = statusWeight(s))) {
                append(words)
            }
        }
    }
}

/** The icon of a request: a question, or a command or edit to approve. */
fun requestIcon(a: Agent): Int =
    if (
        a.kind == "question" ||
            Regex("""\b(Edit|Write|MultiEdit)\b""").containsMatchIn(a.msg.orEmpty())
    )
        R.drawable.ic_ink_edit
    else R.drawable.ic_ink_command

/** Rows in one group, with a rule between two rows. */
@Composable
fun <T> GroupRows(items: List<T>, inset: Int = 0, row: @Composable (T) -> Unit) {
    InkGroup {
        items.forEachIndexed { i, it ->
            if (i > 0) InkDivider(inset = inset.dp)
            row(it)
        }
    }
}

@Composable
internal fun HomeScreen(
    app: HerdrRemoteApp,
    onSpace: (Space) -> Unit,
    onAgent: (String) -> Unit,
    onMenu: (() -> Unit)? = null,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    val state by app.repository.state.collectAsStateWithLifecycle()
    val load = rememberSpaces(app)
    val loading = !load.loaded && state.updatedAt == 0L
    Column(Modifier.fillMaxSize()) {
        InkHeader("Home", onMenu = onMenu, hub = hub(state), trailing = trailing)
        if (loading) {
            Connecting(app, load.error?.let { "Could not load spaces: $it" })
            return
        }
        Column(
            Modifier.weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Pane.space.pad)
                .padding(bottom = 18.dp)
        ) {
            StaleBanner(app, state)
            Column(Modifier.stale(state)) {
                val blocked = state.sorted.filter { it.blocked }
                SectionHeading("Needs approval", blocked.size, accent = blocked.isNotEmpty())
                if (blocked.isEmpty()) EmptyNote("No pending requests")
                else
                    GroupRows(blocked) { a ->
                        InkRow(
                            a.label,
                            { onAgent(a.address) },
                            meta =
                                listOfNotNull(a.space.ifEmpty { null }, detail(a))
                                    .joinToString(" · "),
                            leading = { Slot(requestIcon(a), request = true) },
                        )
                    }
                if (load.error != null && load.spaces.isEmpty())
                    PaneNote(
                        "Could not load spaces: ${load.error}",
                        NoteKind.Error,
                        Modifier.padding(top = 12.dp),
                    )
                SectionHeading("All spaces", load.spaces.size, Modifier.padding(top = 7.dp))
                if (load.spaces.isNotEmpty())
                    GroupRows(load.spaces) { sp ->
                        InkRow(
                            sp.name,
                            { onSpace(sp) },
                            meta = spaceMeta(liveAgents(sp, state.agents)),
                            leading = { FolderSlot() },
                        )
                    }
            }
        }
    }
}

@Composable
internal fun SpacesScreen(
    app: HerdrRemoteApp,
    onSpace: (Space) -> Unit,
    onAgent: (String) -> Unit,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    val c = Pane.colors
    val state by app.repository.state.collectAsStateWithLifecycle()
    val load = rememberSpaces(app)
    val loading = !load.loaded && state.updatedAt == 0L
    var query by rememberSaveable { mutableStateOf("") }
    // The spaces that show their agents. Null until the user opens or closes one: the first
    // space starts open.
    var opened by rememberSaveable { mutableStateOf<List<String>?>(null) }
    Column(Modifier.fillMaxSize()) {
        InkHeader("Spaces", hub = hub(state), trailing = trailing)
        if (loading) {
            Connecting(app, load.error?.let { "Could not load spaces: $it" })
            return
        }
        val live = load.spaces.map { it.copy(agents = liveAgents(it, state.agents)) }
        val tree = spaceTree(live, query)
        val open = opened ?: listOfNotNull(live.firstOrNull()?.id)
        Column(
            Modifier.weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Pane.space.pad)
                .padding(bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            StaleBanner(app, state)
            SearchField(
                query,
                { query = it },
                "Search spaces and agents",
                Modifier.padding(bottom = 8.dp),
            )
            if (load.error != null && load.spaces.isEmpty())
                PaneNote("Could not load spaces: ${load.error}", NoteKind.Error)
            if (tree.isEmpty())
                EmptyNote(
                    if (query.isBlank()) "No spaces yet." else "No matches. Try a different name."
                )
            Column(Modifier.stale(state), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (sp in tree) {
                    // A search shows the agents that match in every space.
                    val shown = query.isNotBlank() || sp.id in open
                    InkGroup(padding = 15.dp) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Row(
                                Modifier.weight(1f).heightIn(min = 66.dp).clickable(
                                    role = Role.Button
                                ) {
                                    onSpace(sp)
                                },
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                FolderSlot(fill = c.blue, edge = c.blue, size = 23.dp)
                                Column(Modifier.weight(1f)) {
                                    Text(sp.name, style = Pane.type.title, color = c.text)
                                    Text(
                                        spaceMeta(sp.agents),
                                        style = Pane.type.caption,
                                        color = c.muted,
                                    )
                                }
                            }
                            if (query.isBlank() && sp.agents.isNotEmpty())
                                InkKey(
                                    if (shown) R.drawable.ic_ink_up else R.drawable.ic_ink_down,
                                    "Agents in ${sp.name}",
                                    {
                                        opened = if (shown) open - sp.id else open + sp.id
                                    },
                                    Modifier.semantics {
                                        stateDescription = if (shown) "Expanded" else "Collapsed"
                                    },
                                    tint = c.muted,
                                )
                        }
                        if (shown && sp.agents.isNotEmpty()) {
                            InkDivider()
                            Column(Modifier.padding(bottom = 6.dp)) {
                                sp.agents.forEachIndexed { i, a ->
                                    if (i > 0) InkDivider(inset = 34.dp)
                                    InkRow(
                                        a.label,
                                        { onAgent(a.address) },
                                        Modifier.padding(start = 5.dp),
                                        minHeight = 49.dp,
                                        titleWeight = FontWeight.Normal,
                                        leading = {
                                            InkIcon(
                                                R.drawable.ic_ink_agents,
                                                tint = c.muted,
                                                size = 18.dp,
                                            )
                                        },
                                        trailing = { StatePill(a.state, small = true) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** "closed" and "other" group agents; they are not Herdr spaces, so no tab starts there. */
fun canLaunch(space: Space) = space.id != "closed" && space.id != "other"

@Composable
fun SpaceScreen(
    app: HerdrRemoteApp,
    space: Space,
    onAgent: (String) -> Unit,
    onBack: () -> Unit,
    onNewTab: (Space) -> Unit,
    reload: Int = 0,
) {
    val state by app.repository.state.collectAsStateWithLifecycle()
    // The space again when the agent set changes or a tab starts, so a new agent shows here.
    val load = rememberSpaces(app, reload)
    val current = load.spaces.find { it.id == space.id } ?: space
    val agents = liveAgents(current, state.agents).sortedBy { rank(it.state) }
    Column(Modifier.fillMaxSize()) {
        InkHeader(current.name, onBack = onBack, subtitle = agentCount(agents.size)) {
            if (canLaunch(space))
                InkKey(
                    R.drawable.ic_ink_add,
                    "New tab",
                    { onNewTab(current) },
                    tint = Pane.colors.accent,
                )
        }
        Column(
            Modifier.weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Pane.space.pad)
                .padding(bottom = 18.dp)
        ) {
            StaleBanner(app, state)
            Column(Modifier.stale(state)) {
                if (agents.isEmpty())
                    EmptyNote("No agents in this space.", R.drawable.ic_ink_agents)
                else
                    GroupRows(agents) { a ->
                        InkRow(
                            a.label,
                            { onAgent(a.address) },
                            meta = appName(a.app).ifEmpty { null },
                            sub = detail(a),
                            minHeight = 78.dp,
                            trailing = { StatePill(a.state) },
                        )
                    }
            }
            if (canLaunch(space))
                InkButton(
                    "New tab",
                    { onNewTab(current) },
                    Modifier.fillMaxWidth().padding(top = 12.dp),
                    icon = R.drawable.ic_ink_add,
                )
        }
    }
}

@Composable
fun AllAgentsScreen(
    app: HerdrRemoteApp,
    onAgent: (String) -> Unit,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    val c = Pane.colors
    val state by app.repository.state.collectAsStateWithLifecycle()
    val loading = state.agents.isEmpty() && state.updatedAt == 0L
    var query by rememberSaveable { mutableStateOf("") }
    var closed by rememberSaveable { mutableStateOf(listOf("done", "idle")) }
    var favorites by remember { mutableStateOf(app.store.favorites) }
    Column(Modifier.fillMaxSize()) {
        InkHeader("Agents", hub = hub(state), trailing = trailing)
        if (loading) {
            Connecting(app)
            return
        }
        Column(
            Modifier.weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Pane.space.pad)
                .padding(bottom = 18.dp)
        ) {
            StaleBanner(app, state)
            if (state.agents.isEmpty()) {
                EmptyNote(
                    "No agents. Start an agent in Herdr on the Mac. It shows here within 2 s.",
                    R.drawable.ic_ink_agents,
                )
                return@Column
            }
            SearchField(query, { query = it }, "Search agents", Modifier.padding(bottom = 8.dp))
            val groups = groupAgents(searchAgents(state.sorted, query), favorites)
            if (groups.isEmpty()) EmptyNote("No matches. Try a different name.")
            Column(Modifier.stale(state)) {
                for ((st, list) in groups) {
                    val open = st !in closed
                    FoldHeading(
                        statusGroups.first { it.first == st }.second,
                        list.size,
                        open,
                        { closed = if (open) closed + st else closed - st },
                        Modifier.padding(top = 7.dp),
                        icon = stateIcon(st),
                        iconTint = c.statusIcon(st),
                        color = if (st == "blocked") c.blue else c.text,
                    )
                    if (open)
                        GroupRows(list) { a ->
                            val star = a.address in favorites
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                InkRow(
                                    a.label,
                                    { onAgent(a.address) },
                                    Modifier.weight(1f),
                                    meta =
                                        listOfNotNull(a.space.ifEmpty { null }, detail(a))
                                            .joinToString(" · ")
                                            .ifEmpty { null },
                                    suffix = appName(a.app).ifEmpty { null },
                                    minHeight = 67.dp,
                                    trailing = {},
                                )
                                InkKey(
                                    if (star) R.drawable.ic_ink_star_on else R.drawable.ic_ink_star,
                                    "Favourite ${a.label}",
                                    {
                                        favorites =
                                            if (star) favorites - a.address
                                            else favorites + a.address
                                        app.store.favorites = favorites
                                    },
                                    tint = if (star) c.blue else c.muted,
                                    selected = star,
                                )
                            }
                        }
                }
            }
        }
    }
}

/** A pane of rows, 8 dp in from the screen edges. */
@Composable
fun ListPane(
    title: String,
    color: Color = Pane.colors.line,
    content: @Composable ColumnScope.() -> Unit,
) = PaneBox(title, Modifier.padding(horizontal = Pane.space.s), color = color, content = content)

private val agentKinds = listOf("claude" to "Claude Code", "codex" to "Codex")

/**
 * Starts Claude Code or Codex: in a new tab of [space], or with no space, in a new space for a
 * folder from Herdr's recent list. The biometric gate comes first, as for a send. The request is
 * never retried: an unknown outcome shows as such.
 */
@Composable
fun LaunchSheet(
    app: HerdrRemoteApp,
    space: Space?,
    onDismiss: () -> Unit,
    onStarted: () -> Unit = {},
) {
    val c = Pane.colors
    val scope = rememberCoroutineScope()
    var agent by remember { mutableStateOf("claude") }
    var message by remember { mutableStateOf("") }
    var folder by remember { mutableStateOf<String?>(null) }
    var recent by remember { mutableStateOf<List<RecentFolder>?>(null) }
    var note by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    // After an unknown outcome, Start stays off: the agent may have started.
    var unknown by remember { mutableStateOf(false) }
    if (space == null)
        LaunchedEffect(Unit) {
            recent =
                runCatching { app.api()?.recent() }
                    .onFailure { note = Texts.error(it) }
                    .getOrNull()
                    .orEmpty()
        }
    PaneSheet(onDismiss, locked = busy) {
        PaneBox(
            if (space == null) "new space" else "new tab · ${space.name}",
            Modifier.padding(horizontal = Pane.space.s, vertical = Pane.space.xs),
        ) {
            Column(
                Modifier.padding(horizontal = Pane.space.m, vertical = Pane.space.xs),
                verticalArrangement = Arrangement.spacedBy(Pane.space.s),
            ) {
                if (space == null) {
                    Text("Folder", style = Pane.type.caption, color = c.muted)
                    val list = recent
                    if (list == null) Text("Loading…", style = Pane.type.label, color = c.muted)
                    else if (list.isEmpty())
                        Text(
                            "Herdr has no recent folders.",
                            style = Pane.type.label,
                            color = c.muted,
                        )
                    for (r in list.orEmpty()) {
                        val on = r.folder == folder
                        Column(
                            Modifier.fillMaxWidth()
                                .clickable(role = Role.RadioButton) { folder = r.folder }
                                .padding(vertical = Pane.space.xs)
                        ) {
                            Text(
                                (if (on) "● " else "○ ") + r.name.ifEmpty { r.folder },
                                style = Pane.type.label.copy(fontWeight = FontWeight.Bold),
                                color = if (on) c.accent else c.text,
                            )
                            Text(r.folder, style = Pane.type.caption, color = c.muted)
                        }
                    }
                }
                Text("Agent", style = Pane.type.caption, color = c.muted)
                for ((id, name) in agentKinds) KeyButton(
                    (if (agent == id) "● " else "○ ") + name,
                    { agent = id },
                    Modifier.fillMaxWidth(),
                    kind = if (agent == id) KeyKind.Plain else KeyKind.Quiet,
                    align = Alignment.Start,
                )
                PaneField(
                    "first message (optional)",
                    message,
                    { message = it.take(4000) },
                    Modifier.fillMaxWidth(),
                    placeholder = "What the agent starts on",
                    singleLine = false,
                    minLines = 2,
                )
                note?.let { PaneNote(it, Texts.kind(it)) }
                KeyButton(
                    "Start",
                    {
                        val api = app.api()
                        when {
                            Gate.locked -> note = "Unlock the app first."
                            api != null -> {
                                busy = true
                                scope.launch {
                                    val req =
                                        LaunchRequest(
                                            Uuid7.make(api.now()),
                                            agent,
                                            folder,
                                            message.ifBlank { null },
                                        )
                                    var started = false
                                    try {
                                        val res =
                                            if (space == null) api.newSpace(req)
                                            else api.newTab(space.id, req)
                                        started = res == "started"
                                        unknown = !started
                                    } catch (e: Exception) {
                                        // No endpoint took the request: nothing started.
                                        unknown = e !is ApiException && e !is UnreachableException
                                        note = Texts.error(e)
                                    }
                                    if (unknown) note = Texts.LAUNCH_UNKNOWN
                                    busy = false
                                    if (started) {
                                        onStarted()
                                        onDismiss()
                                    }
                                }
                            }
                        }
                    },
                    Modifier.fillMaxWidth(),
                    kind = KeyKind.Go,
                    enabled = !busy && !unknown && (space != null || folder != null),
                )
            }
        }
    }
}
