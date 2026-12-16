package dev.herdrremote.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.herdrremote.Gate
import dev.herdrremote.HerdrRemoteApp
import dev.herdrremote.net.Agent
import dev.herdrremote.net.ApiException
import dev.herdrremote.net.LaunchRequest
import dev.herdrremote.net.RecentFolder
import dev.herdrremote.net.Space
import dev.herdrremote.net.UnreachableException
import dev.herdrremote.net.Uuid7
import dev.herdrremote.ui.theme.KeyButton
import dev.herdrremote.ui.theme.KeyKind
import dev.herdrremote.ui.theme.NoteKind
import dev.herdrremote.ui.theme.Pane
import dev.herdrremote.ui.theme.PaneBanner
import dev.herdrremote.ui.theme.PaneBox
import dev.herdrremote.ui.theme.PaneField
import dev.herdrremote.ui.theme.PaneHeader
import dev.herdrremote.ui.theme.PaneNote
import dev.herdrremote.ui.theme.PaneSubline
import dev.herdrremote.ui.theme.StatusMeter
import dev.herdrremote.ui.theme.StatusRow
import dev.herdrremote.ui.theme.StatusTag
import dev.herdrremote.watch.AgentsState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

val urgency = listOf("blocked", "error", "done", "working", "idle")

/** The place of a state in [urgency]; an unknown state sorts last. */
fun rank(state: String) = urgency.indexOf(state).let { if (it < 0) 99 else it }

fun mostUrgent(agents: List<Agent>): String = agents.map { it.state }.minByOrNull(::rank) ?: ""

/** "4 agents · 1 blocked · 1 error". */
fun counts(agents: List<Agent>): String {
    val blocked = agents.count { it.blocked }
    val errors = agents.count { it.state == "error" }
    return "${agents.size} agent${if (agents.size == 1) "" else "s"}" +
        (if (blocked > 0) " · $blocked blocked" else "") +
        (if (errors > 0) " · $errors error" else "")
}

/** Old data stays readable but dimmed while the events stream is down. */
fun Modifier.stale(state: AgentsState) = alpha(if (state.connected) 1f else 0.45f)

/**
 * "Last update 12 s ago" while the events stream is down (failure case: hc unavailable, endpoint
 * unreachable).
 */
@Composable
fun StaleBanner(state: AgentsState) {
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(state.connected) {
        while (!state.connected) {
            now = System.currentTimeMillis()
            delay(1000)
        }
    }
    if (!state.connected) {
        val age =
            if (state.updatedAt == 0L) "no data yet"
            else "last update ${(now - state.updatedAt) / 1000} s ago"
        PaneBanner("Not connected to the Mac: $age")
    }
}

/** The first load: a short terminal log of the endpoints the phone tries, not a spinner. */
@Composable
fun ConnectLog(endpoints: List<String>, error: String? = null) {
    val c = Pane.colors
    Column(
        Modifier.padding(horizontal = Pane.space.l, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(Pane.space.xs),
    ) {
        Text(
            "$ herdr-remote connect",
            style = Pane.type.codeSmall.copy(fontWeight = FontWeight.Bold),
            color = c.text,
        )
        endpoints.forEach { Text("› trying $it …", style = Pane.type.codeSmall, color = c.muted) }
        if (error != null)
            Text(
                "› $error",
                style = Pane.type.codeSmall.copy(fontWeight = FontWeight.Bold),
                color = c.danger,
            )
        Box(Modifier.size(8.dp, 15.dp).background(c.text))
    }
}

/** A pane of rows, 8 dp in from the screen edges. */
@Composable
fun ListPane(
    title: String,
    color: Color = Pane.colors.line,
    content: @Composable ColumnScope.() -> Unit,
) = PaneBox(title, Modifier.padding(horizontal = Pane.space.s), color = color, content = content)

/** An agent row: name, "space · app · kind", and the prompt or the task title. */
@Composable
fun AgentRow(a: Agent, withSpace: Boolean, tag: Boolean = true, onClick: () -> Unit) {
    StatusRow(
        state = a.state,
        title = a.label,
        meta =
            listOfNotNull(if (withSpace) a.space else null, a.app, a.kind)
                .filter { it.isNotEmpty() }
                .joinToString(" · "),
        onClick = onClick,
        detail = (if (a.blocked) a.msg else a.title)?.ifEmpty { null },
        trailing = { if (tag) StatusTag(a.state) },
    )
}

@Composable
internal fun SpacesScreen(
    app: HerdrRemoteApp,
    usage: SpacesUsage,
    onSpace: (Space) -> Unit,
    onAgent: (String) -> Unit,
) {
    val state by app.repository.state.collectAsStateWithLifecycle()
    var spaces by remember { mutableStateOf<List<Space>>(emptyList()) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    // /v1/spaces is fetched on each visit, when the agent set changes (a rename makes no event)
    // and when a new space starts.
    LaunchedEffect(state.agents.keys, reload) {
        runCatching { app.api()?.spaces() }
            .onSuccess {
                if (it != null) {
                    spaces = it
                    error = null
                }
            }
            .onFailure { error = it.message }
    }
    val loading = spaces.isEmpty() && state.updatedAt == 0L
    var launching by remember { mutableStateOf(false) }
    if (launching) LaunchSheet(app, space = null, onDismiss = { launching = false }) { reload++ }
    Column(Modifier.fillMaxSize()) {
        PaneHeader("~/spaces", online = state.connected) { UsageKey(usage) }
        PaneSubline {
            Text(if (loading) "Connecting to the Mac…" else counts(state.agents.values.toList()))
        }
        if (loading) {
            ConnectLog(app.store.endpoints, error?.let { "Could not load spaces: $it" })
            return
        }
        StaleBanner(state)
        if (error != null && spaces.isEmpty())
            PaneNote("Could not load spaces: $error", NoteKind.Error)
        Column(
            Modifier.weight(1f)
                .verticalScroll(rememberScrollState())
                .stale(state)
                .padding(bottom = Pane.space.s),
            verticalArrangement = Arrangement.spacedBy(Pane.space.s),
        ) {
            val blocked = state.sorted.filter { it.blocked }
            if (blocked.isNotEmpty())
                ListPane("needs you (${blocked.size})", Pane.colors.blocked) {
                    Text(
                        buildAnnotatedString {
                            withStyle(
                                SpanStyle(color = Pane.colors.blocked, fontWeight = FontWeight.Bold)
                            ) {
                                append("${blocked.size}")
                            }
                            append(
                                if (blocked.size == 1) " agent needs you" else " agents need you"
                            )
                        },
                        Modifier.padding(horizontal = Pane.space.m).padding(bottom = Pane.space.xs),
                        style = Pane.type.label,
                        color = Pane.colors.muted,
                    )
                    blocked.forEach {
                        AgentRow(it, withSpace = true, tag = false) { onAgent(it.address) }
                    }
                }
            ListPane("${spaces.size} space${if (spaces.size == 1) "" else "s"}") {
                spaces.forEach { sp ->
                    val live = sp.agents.map { state.agents[it.address] ?: it }
                    StatusRow(
                        state = mostUrgent(live),
                        title = sp.name,
                        meta = counts(live),
                        onClick = { onSpace(sp) },
                        trailing = { StatusMeter(live.map { it.state }) },
                    )
                }
            }
            NewKey("+ New space") { launching = true }
        }
    }
}

/** A full-width key under a list that opens the launch sheet. */
@Composable
private fun NewKey(label: String, onClick: () -> Unit) =
    KeyButton(
        label,
        onClick,
        Modifier.fillMaxWidth().padding(horizontal = Pane.space.s),
        align = Alignment.Start,
    )

@Composable
fun SpaceScreen(app: HerdrRemoteApp, space: Space, onAgent: (String) -> Unit, onBack: () -> Unit) {
    val state by app.repository.state.collectAsStateWithLifecycle()
    var current by remember(space) { mutableStateOf(space) }
    var reload by remember { mutableIntStateOf(0) }
    // The space again when the agent set changes or a tab starts, so a new agent shows here.
    LaunchedEffect(state.agents.keys, reload) {
        runCatching { app.api()?.spaces() }
            .getOrNull()
            ?.find { it.id == space.id }
            ?.let {
                current = it
            }
    }
    val agents =
        current.agents
            .map { state.agents[it.address] ?: it }
            .filter { state.agents.isEmpty() || it.address in state.agents }
    var launching by remember { mutableStateOf(false) }
    if (launching) LaunchSheet(app, space, onDismiss = { launching = false }) { reload++ }
    Column(Modifier.fillMaxSize()) {
        PaneHeader("~/spaces/${space.name}", onBack = onBack, online = state.connected)
        PaneSubline { Text(counts(agents)) }
        StaleBanner(state)
        Column(
            Modifier.weight(1f)
                .verticalScroll(rememberScrollState())
                .stale(state)
                .padding(bottom = Pane.space.s)
        ) {
            ListPane("agents") {
                agents.forEach { AgentRow(it, withSpace = false) { onAgent(it.address) } }
            }
            // "closed" and "other" group agents; they are not Herdr spaces.
            if (space.id != "closed" && space.id != "other")
                Box(Modifier.padding(top = Pane.space.s)) {
                    NewKey("+ New tab") { launching = true }
                }
        }
    }
}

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

@Composable
fun AllAgentsScreen(app: HerdrRemoteApp, onAgent: (String) -> Unit) {
    val state by app.repository.state.collectAsStateWithLifecycle()
    val loading = state.agents.isEmpty() && state.updatedAt == 0L
    val empty = state.agents.isEmpty() && !loading
    Column(Modifier.fillMaxSize()) {
        PaneHeader("~/agents", online = state.connected)
        PaneSubline {
            Text(
                when {
                    loading -> "Connecting to the Mac…"
                    empty -> "Nothing runs on the Mac"
                    else -> "${state.agents.size} agents · blocked first"
                }
            )
        }
        if (loading) {
            ConnectLog(app.store.endpoints)
            return
        }
        StaleBanner(state)
        if (empty) {
            EmptyAgents()
            return
        }
        // Blocked first, then by urgency; the stable sort keeps the space and tab order inside
        // each.
        val (blocked, others) = state.sorted.sortedBy { rank(it.state) }.partition { it.blocked }
        Column(
            Modifier.weight(1f)
                .verticalScroll(rememberScrollState())
                .stale(state)
                .padding(bottom = Pane.space.s),
            verticalArrangement = Arrangement.spacedBy(Pane.space.s),
        ) {
            if (blocked.isNotEmpty())
                ListPane("needs you · ${blocked.size}") {
                    blocked.forEach { AgentRow(it, withSpace = true) { onAgent(it.address) } }
                }
            if (others.isNotEmpty())
                ListPane("others · ${others.size}") {
                    others.forEach { AgentRow(it, withSpace = true) { onAgent(it.address) } }
                }
        }
    }
}

@Composable
fun EmptyAgents() {
    val c = Pane.colors
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 56.dp),
        verticalArrangement = Arrangement.spacedBy(Pane.space.l),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            "┌─ hc agents ─────┐\n│                 │\n│   (0 agents)    │\n│                 │\n└─────────────────┘",
            style = Pane.type.codeSmall,
            color = c.muted,
            softWrap = false,
        )
        Text("No agents", style = Pane.type.head, color = c.text)
        Text(
            "Start an agent in Herdr on the Mac. It shows here within 2 s.",
            style = Pane.type.body,
            color = c.muted,
            textAlign = TextAlign.Center,
        )
    }
}
