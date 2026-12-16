package dev.herdrremote.ui

import android.content.ClipDescription
import android.os.PersistableBundle
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.foundation.gestures.ScrollableDefaults
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.Clipboard
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.herdrremote.HerdrRemoteApp
import dev.herdrremote.R
import dev.herdrremote.net.Agent
import dev.herdrremote.net.PromptOption
import dev.herdrremote.net.PromptView
import dev.herdrremote.net.TranscriptItem
import dev.herdrremote.ui.theme.Chevron
import dev.herdrremote.ui.theme.CodeBlock
import dev.herdrremote.ui.theme.Composer
import dev.herdrremote.ui.theme.Ink
import dev.herdrremote.ui.theme.InkButton
import dev.herdrremote.ui.theme.InkDivider
import dev.herdrremote.ui.theme.InkField
import dev.herdrremote.ui.theme.InkHeader
import dev.herdrremote.ui.theme.InkIcon
import dev.herdrremote.ui.theme.InkKey
import dev.herdrremote.ui.theme.InkNote
import dev.herdrremote.ui.theme.InkShape
import dev.herdrremote.ui.theme.InkSheet
import dev.herdrremote.ui.theme.NoteKind
import dev.herdrremote.ui.theme.Segmented
import dev.herdrremote.ui.theme.Spinner
import dev.herdrremote.ui.theme.StatePill
import dev.herdrremote.ui.theme.topRule
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.drop

/** The segments of the agent screen. */
private const val TRANSCRIPT = 0
private const val LIVE = 1
private const val SUMMARY = 2

@Composable
fun AgentScreen(app: HerdrRemoteApp, address: String, onBack: () -> Unit) {
    val vm: AgentViewModel = viewModel(key = address) { AgentViewModel(app, address) }
    val agent by vm.agent.collectAsStateWithLifecycle()
    val prompt by vm.prompt.collectAsStateWithLifecycle()
    val note by vm.note.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    val skills by vm.skills.collectAsStateWithLifecycle()
    val model = vm.transcript.collectAsStateWithLifecycle().value.model
    val state by app.repository.state.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(TRANSCRIPT) }
    var draft by rememberSaveable { mutableStateOf("") }
    val follow = remember { mutableStateOf(true) }

    Column(Modifier.fillMaxSize()) {
        val a = agent
        InkHeader(
            a?.label ?: address,
            onBack = onBack,
            subtitle =
                a?.let {
                    listOf(it.space, appName(it.app), model, it.kind.orEmpty())
                        .filter { s -> s.isNotEmpty() }
                        .joinToString(" · ")
                        .ifEmpty { null }
                },
        ) {
            if (a != null) StatePill(a.state, Modifier.padding(start = 6.dp, end = 10.dp))
        }
        StaleBanner(app, state, compact = true)
        if (a == null) {
            Text(
                "This agent is gone.",
                Modifier.padding(Ink.space.pad),
                style = Ink.type.body,
                color = Ink.colors.muted,
            )
            return
        }

        // Live while Transcript or Summary shows: the newest page at once, then on the [reloadWait]
        // schedule. The loop starts again when work starts or ends, when the segment changes and
        // when the screen starts. It does not run under Live.
        // ponytail: an idle open screen polls the whole last page (about 60 KiB) each 30 s; add an
        // "after" cursor if that costs too much.
        val working = a.state == "working"
        val owner = LocalLifecycleOwner.current
        if (tab != LIVE)
            LaunchedEffect(address, working, tab) {
                owner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                    var n = 0
                    while (true) {
                        vm.refresh()
                        delay(reloadWait(working, ++n))
                    }
                }
            }

        Segmented(listOf("Transcript", "Live", "Summary"), tab, { tab = it })

        val n = note
        val kind = n?.let(Texts::kind)
        // A question opens in a sheet over any segment; a dismissed sheet leaves a bar that opens
        // it again. A permission prompt shows as a card in the composer's place.
        val question = a.blocked && (prompt?.kind ?: a.kind) == "question"
        var dismissed by remember(a.blocked, a.turn) { mutableStateOf(false) }
        // An open sheet shows every note at its top, since it covers the screen. In the card, a
        // refusal shows above the keys; every other note shows over the transcript.
        val sheet = question && !dismissed
        val refusal =
            if (!sheet && a.blocked && prompt?.actionable == true && kind == NoteKind.Error) n
            else null
        val approval =
            @Composable {
                Approval(
                    a,
                    prompt,
                    busy,
                    refusal,
                    note = if (sheet) n else null,
                    onClose = if (sheet) ({ dismissed = true }) else null,
                    onDecide = vm::decide,
                    onAnswer = vm::answer,
                    onText = vm::answerText,
                    onReload = { vm.refreshPrompt() },
                )
            }
        if (n != null && kind != null && refusal == null && !sheet)
            InkNote(n, kind, Modifier.padding(horizontal = Ink.space.pad, vertical = 4.dp))

        // A draft that starts with "/" lists the agent's skills that match, like Claude Code. The
        // list shares the content's height and scrolls inside it, so the composer under it always
        // shows, also above the keyboard.
        val claude = appName(a.app) == "Claude Code"
        val query =
            draft
                .takeIf {
                    claude && !a.blocked && tab != SUMMARY && it.startsWith("/") && ' ' !in it
                }
                ?.drop(1)
        Column(Modifier.weight(1f)) {
            if (tab == TRANSCRIPT)
                SensitiveClipboard {
                    Transcript(vm, a.app, working, follow, Modifier.weight(1f))
                }
            else if (tab == SUMMARY) {
                val tr by vm.transcript.collectAsStateWithLifecycle()
                SensitiveClipboard {
                    SummaryView(
                        summarize(a, prompt, tr.items, complete = tr.nextCursor.isEmpty()),
                        a.app,
                        onPending = { if (question) dismissed = false else tab = TRANSCRIPT },
                        Modifier.weight(1f),
                    )
                }
            } else
                Column(Modifier.weight(1f).fillMaxWidth().background(Ink.terminalBg)) {
                    LiveView(app, address, Modifier.weight(1f).fillMaxWidth())
                    Text(
                        listOfNotNull(
                                "Read-only",
                                if (a.cols > 0 && a.rows > 0) "${a.cols} × ${a.rows}" else null,
                                "pinch to zoom",
                            )
                            .joinToString(" · "),
                        Modifier.fillMaxWidth()
                            .topRule(Ink.terminalFg.copy(alpha = 0.1f))
                            .padding(horizontal = Ink.space.pad, vertical = Ink.space.s),
                        style = Ink.type.caption,
                        color = Ink.terminalFg.copy(alpha = 0.75f),
                    )
                }
            if (query != null) {
                LaunchedEffect(Unit) { vm.loadSkills() }
                SkillList(skills, query, onPick = { draft = "/$it " }, onClose = { draft = "" })
            }
        }

        // Summary shows its own pending block, and no composer. An open question's sheet still
        // shows over it.
        if (tab == SUMMARY) {
            if (sheet) InkSheet(onDismiss = { dismissed = true }, content = approval)
            return
        }
        // While the agent is blocked, the decision takes the composer's place.
        if (a.blocked) {
            if (!question) approval()
            else if (dismissed)
                InkButton(
                    "Answer question",
                    { dismissed = false },
                    Modifier.fillMaxWidth()
                        .padding(horizontal = Ink.space.pad, vertical = Ink.space.s),
                    primary = true,
                    trailingIcon = R.drawable.ic_ink_arrow,
                )
            else InkSheet(onDismiss = { dismissed = true }, content = approval)
            return
        }

        Composer(
            value = draft,
            onValueChange = { draft = it },
            onSkills = if (claude) ({ if (draft.isEmpty()) draft = "/" }) else null,
            onSend = {
                if (!busy) {
                    follow.value = true
                    vm.send(draft) { draft = "" }
                }
            },
            placeholder = "Message ${a.label}",
        )
    }
}

/**
 * The prompt of a blocked agent. A permission prompt is the decision card: its text and the command
 * in a body that scrolls within a third of the screen, then Deny and Approve. Reload is in its
 * title. A question fills the sheet: a row for each option, a check box for each multi-select
 * option, and a text field for an empty "Type something" field. A prompt that only the Mac can
 * answer shows no keys. Every action carries the turn and hash of the prompt [p] drawn here.
 */
@Composable
fun Approval(
    a: Agent,
    p: PromptView?,
    busy: Boolean,
    refusal: String?,
    note: String? = null,
    onClose: (() -> Unit)? = null,
    onDecide: (PromptView, Boolean) -> Unit,
    onAnswer: (PromptView, String) -> Unit,
    onText: (PromptView, String) -> Unit,
    onReload: () -> Unit,
) {
    val c = Ink.colors
    val ask = p != null && !p.actionable
    val question = if (p != null) !p.approvable else a.kind == "question"
    val card = onClose == null
    Column(
        if (card)
            Modifier.padding(horizontal = Ink.space.pad, vertical = Ink.space.s)
                .fillMaxWidth()
                .clip(InkShape)
                .background(c.surface)
                .border(Ink.space.line, c.line, InkShape)
                .padding(start = 16.dp, end = 6.dp, top = 4.dp, bottom = 16.dp)
        else Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (card) InkIcon(requestIcon(a), Modifier.padding(end = 8.dp), tint = c.blue)
            Text(
                if (card) a.msg?.ifEmpty { null } ?: "Waiting for a decision"
                else appName(p?.app?.ifEmpty { null } ?: a.app),
                Modifier.weight(1f),
                style =
                    if (card) Ink.type.title.copy(fontWeight = FontWeight.SemiBold)
                    else Ink.type.caption,
                color = if (card) c.text else c.muted,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            InkKey(R.drawable.ic_ink_refresh, "Reload request", onReload, tint = c.muted)
            if (onClose != null)
                InkKey(R.drawable.ic_ink_close, "Close question", onClose, tint = c.muted)
        }
        // The body. In the card it scrolls, and it gets only the height that the title, the notes
        // and the keys leave (the weight), at most a third of the screen. So Deny, Approve and
        // Reload stay in reach under a long command, also in a short landscape window. The sheet
        // scrolls as a whole. Either way, nothing inside the body scrolls up and down on its own.
        Column(
            Modifier.padding(end = 10.dp)
                .then(
                    if (card)
                        Modifier.weight(1f, fill = false)
                            .heightIn(
                                max = minOf(260, LocalConfiguration.current.screenHeightDp / 3).dp
                            )
                            .verticalScroll(rememberScrollState())
                    else Modifier
                ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (p != null)
                Text(
                    listOfNotNull(
                            (p.kind ?: a.kind)?.replaceFirstChar { it.titlecase() },
                            "Turn ${p.turn}",
                            if (ask) "View only" else null,
                        )
                        .joinToString(" · "),
                    style = Ink.type.caption,
                    color = c.muted,
                )
            // A note from the sheet's owner: above the early returns, so it always shows.
            if (note != null) InkNote(note, Texts.kind(note))
            if (p == null) {
                Text("Loading the prompt…", style = Ink.type.label, color = c.muted)
                return@Column
            }
            val text = if (p.options.isEmpty() && !p.input) p.block else p.question
            // Large text only for a question in the sheet. The card always shows the block as code.
            if (!card && question && text.isNotEmpty()) {
                val (before, heading) = questionParts(text)
                if (before.isNotEmpty()) Text(before, style = Ink.type.caption, color = c.muted)
                Text(heading, style = Ink.type.head, color = c.text)
            } else if (text.isNotEmpty()) CodeBlock(text)
            if (ask || (p.options.isEmpty() && !p.input)) return@Column
            if (p.options.any { it.checked != null })
                Text("Select all that apply.", style = Ink.type.caption, color = c.muted)
            else if (p.options.isNotEmpty())
                Text("Choose one option.", style = Ink.type.caption, color = c.muted)
            // No number chips: the phone presses each option's own key. Next (tab) ends a
            // multi-select. A check box shows the Mac's state, and a tap is one key.
            Column {
                p.options
                    .filter { it.key != "tab" }
                    .forEachIndexed { i, o ->
                        if (i > 0) InkDivider()
                        if (o.checked != null) CheckRow(o, !busy) { onAnswer(p, o.key) }
                        else OptionRow(o, !busy) { onAnswer(p, o.key) }
                    }
            }
            p.options
                .filter { it.key == "tab" }
                .forEach { o ->
                    InkButton(
                        o.label,
                        { onAnswer(p, o.key) },
                        Modifier.fillMaxWidth(),
                        primary = true,
                        enabled = !busy,
                        trailingIcon = R.drawable.ic_ink_arrow,
                    )
                }
            if (p.input) AnswerField(busy, p.turn, p.question) { onText(p, it) }
            if (
                p.options.any { it.label == "Chat about this" } &&
                    p.options.none { it.label.contains("Type something") }
            )
                Text(
                    "To type your own answer, pick Chat about this, then send a message.",
                    style = Ink.type.caption,
                    color = c.muted,
                )
        }
        // Outside the body, so always in reach: the view-only line, a refusal, Deny and Approve.
        if (p == null) return@Column
        if (ask)
            Row(
                Modifier.padding(end = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                InkIcon(R.drawable.ic_ink_error, tint = c.danger, size = 16.dp)
                Text(
                    "Answer this on the Mac.",
                    style = Ink.type.label.copy(fontWeight = FontWeight.Bold),
                    color = c.danger,
                )
            }
        else {
            if (refusal != null) InkNote(refusal, NoteKind.Error, Modifier.padding(end = 10.dp))
            if (p.options.isEmpty() && !p.input)
                // Deny and Approve share the row; at a large font scale they wrap.
                Row(
                    Modifier.padding(top = 6.dp, end = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(11.dp),
                ) {
                    InkButton(
                        "Deny",
                        { onDecide(p, false) },
                        Modifier.weight(1f),
                        enabled = !busy,
                    )
                    InkButton(
                        "Approve",
                        { onDecide(p, true) },
                        Modifier.weight(1f),
                        primary = true,
                        enabled = !busy,
                    )
                }
        }
    }
}

/**
 * A question's text as the sheet shows it: the paragraphs before the last one (the Mac's tab line,
 * the answers so far) as small text, and the last paragraph as the heading. Lines lose the indent
 * of the terminal.
 */
fun questionParts(text: String): Pair<String, String> {
    val paragraphs =
        text
            .split(Regex("""\n[ \t]*\n"""))
            .map { p -> p.lines().joinToString("\n") { it.trim() }.trim('\n') }
            .filter { it.isNotBlank() }
    return paragraphs.dropLast(1).joinToString("\n\n") to paragraphs.lastOrNull().orEmpty()
}

/** A question's option: its label and description. A tap presses the option's key. */
@Composable
fun OptionRow(o: PromptOption, enabled: Boolean, onPick: () -> Unit) {
    val c = Ink.colors
    Row(
        Modifier.fillMaxWidth()
            .heightIn(min = 51.dp)
            .alpha(if (enabled) 1f else 0.45f)
            .clickable(enabled = enabled, role = Role.Button, onClick = onPick)
            .padding(vertical = 9.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(o.label, style = Ink.type.body, color = c.text)
            if (o.detail.isNotEmpty()) Text(o.detail, style = Ink.type.caption, color = c.muted)
        }
        Chevron()
    }
}

/** A multi-select option: a check box with the Mac's state. A tap presses the option's key. */
@Composable
fun CheckRow(o: PromptOption, enabled: Boolean, onToggle: () -> Unit) {
    val c = Ink.colors
    Row(
        Modifier.fillMaxWidth()
            .heightIn(min = 51.dp)
            // The row carries the Mac's state for TalkBack. The box inside only draws it, so one
            // tap is one key.
            .toggleable(
                value = o.checked == true,
                enabled = enabled,
                role = Role.Checkbox,
                onValueChange = { onToggle() },
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(
            o.checked == true,
            onCheckedChange = null,
            enabled = enabled,
            colors =
                CheckboxDefaults.colors(
                    checkedColor = c.accent,
                    uncheckedColor = c.muted,
                    checkmarkColor = c.onAccent,
                ),
        )
        Column(Modifier.padding(vertical = Ink.space.xs)) {
            Text(o.name, style = Ink.type.body, color = c.text)
            if (o.detail.isNotEmpty()) Text(o.detail, style = Ink.type.caption, color = c.muted)
        }
    }
}

/**
 * One line for the Mac's "Type something" field. Send pastes it there and presses Enter. The draft
 * stays for one [turn] and [question]: through check box taps, not into the next question.
 */
@Composable
fun AnswerField(busy: Boolean, turn: Long, question: String, onSend: (String) -> Unit) {
    var answer by remember(turn, question) { mutableStateOf("") }
    InkField(
        "Your answer",
        answer,
        { answer = it.take(4000) },
        Modifier.fillMaxWidth(),
        placeholder = "Type your answer",
    )
    InkButton(
        "Send answer",
        { onSend(answer) },
        Modifier.fillMaxWidth(),
        primary = true,
        enabled = !busy && answer.isNotBlank(),
    )
}

/** A transcript list entry: one message, or a run of tool steps in one fold. */
data class Entry(val items: List<TranscriptItem>, val steps: Boolean)

/**
 * Folds a transcript: every text shows, and each run of tool calls and results between two texts
 * goes into one fold.
 */
fun fold(items: List<TranscriptItem>): List<Entry> {
    val out = mutableListOf<Entry>()
    var run = mutableListOf<TranscriptItem>()
    for (it in items) if (it.kind == "text") {
        if (run.isNotEmpty()) out += Entry(run, steps = true)
        run = mutableListOf()
        out += Entry(listOf(it), steps = false)
    } else run += it
    if (run.isNotEmpty()) out += Entry(run, steps = true)
    return out
}

@Composable
fun Transcript(
    vm: AgentViewModel,
    app: String,
    working: Boolean,
    follow: MutableState<Boolean>,
    modifier: Modifier = Modifier,
) {
    val tr by vm.transcript.collectAsStateWithLifecycle()
    val c = Ink.colors
    val list = rememberLazyListState()
    val entries = remember(tr.items) { fold(tr.items) }
    // The open folds, by their first item.
    val open = remember { mutableStateListOf<TranscriptItem>() }

    // Follow, like a terminal: the view stays at the end while items come, the keyboard opens or
    // the last fold grows. A scroll up turns it off. The end, a send or "Bottom ↓" turn it on.
    val scrollUp = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (
                    source == NestedScrollSource.UserInput &&
                        available.y > 0 &&
                        list.canScrollBackward
                )
                    follow.value = false
                return Offset.Zero
            }
        }
    }
    LaunchedEffect(list) {
        // The transcript opens at the end.
        follow.value = true
        var more = false
        snapshotFlow { follow.value to list.canScrollForward }
            .collect { (on, now) ->
                // Only a scroll that reaches the end turns follow on. A fold that opens at the
                // end turns it off before the list grows.
                if (more && !now) follow.value = true
                else if (on && now) list.scrollToItem(list.layoutInfo.totalItemsCount - 1)
                more = now
            }
    }
    // A tick each time a message start passes the top, like the detents of a dial.
    val haptic = LocalHapticFeedback.current
    LaunchedEffect(list) {
        snapshotFlow { list.firstVisibleItemIndex }
            .drop(1)
            .collect {
                if (!follow.value)
                    haptic.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
            }
    }
    val scrolling = list.isScrollInProgress && !follow.value
    val bar by
        animateFloatAsState(
            if (scrolling) 1f else 0f,
            tween(if (scrolling) 100 else 400, delayMillis = if (scrolling) 0 else 600),
            label = "scroll bar",
        )

    Box(modifier.fillMaxWidth().nestedScroll(scrollUp)) {
        LazyColumn(
            Modifier.fillMaxSize().scrollBar(list, c.muted) { bar },
            state = list,
            contentPadding = PaddingValues(horizontal = Ink.space.pad, vertical = Ink.space.s),
            verticalArrangement = Arrangement.spacedBy(9.dp),
            flingBehavior = rememberMessageFling(list),
        ) {
            if (tr.nextCursor.isNotEmpty())
                item {
                    Box(
                        Modifier.heightIn(min = Ink.space.touch).clickable(
                            enabled = !tr.loading,
                            role = Role.Button,
                        ) {
                            follow.value = false
                            vm.loadOlder()
                        },
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Text(
                            if (tr.loading) "Loading…" else "Load earlier",
                            style = Ink.type.label,
                            color = c.blue,
                        )
                    }
                }
            if (tr.source == "terminal")
                item {
                    Text(
                        "Terminal text" + (tr.hint?.let { " · $it" } ?: ""),
                        style = Ink.type.caption,
                        color = c.warn,
                    )
                }
            tr.error?.let { item { InkNote(it, NoteKind.Error) } }
            for (e in entries) if (!e.steps) item { TranscriptRow(e.items[0], app) }
            else {
                val key = e.items[0]
                val shown = key in open
                item {
                    StepsRow(e.items, shown) {
                        if (shown) open -= key
                        else {
                            open += key
                            // Show the steps from the top, not the end of the list.
                            follow.value = false
                        }
                    }
                }
                if (shown) items(e.items) { TranscriptRow(it, app) }
            }
            if (working) item { WorkingRow(tr.items.lastOrNull()?.ts ?: 0, vm::now) }
            item { Spacer(Modifier.height(1.dp)) }
        }
        if (!follow.value)
            InkButton(
                "Bottom",
                { follow.value = true },
                Modifier.align(Alignment.BottomEnd)
                    .padding(Ink.space.m)
                    .background(c.surface, InkShape),
                trailingIcon = R.drawable.ic_ink_down,
            )
    }
}

/**
 * A fling that comes to rest on the nearest message start, so a scroll moves from message to
 * message. A message taller than the screen scrolls freely, so all of it can be read.
 */
@Composable
fun rememberMessageFling(list: LazyListState): FlingBehavior {
    val decay = ScrollableDefaults.flingBehavior()
    return remember(list, decay) {
        object : FlingBehavior {
            override suspend fun ScrollScope.performFling(initialVelocity: Float): Float {
                val left = with(decay) { performFling(initialVelocity) }
                val info = list.layoutInfo
                val shown = info.visibleItemsInfo
                val i = shown.indexOfFirst { it.offset + it.size > 0 }
                val top = shown.getOrNull(i) ?: return left
                // At the end the view stays there, so that follow comes back on.
                if (
                    top.offset >= 0 || top.size > info.viewportSize.height || !list.canScrollForward
                )
                    return left
                val next = shown.getOrNull(i + 1)?.offset
                val by = if (next == null || -top.offset < next) top.offset else next
                var done = 0f
                animate(0f, by.toFloat()) { v, _ -> done += scrollBy(v - done) }
                return left
            }
        }
    }
}

/** A thin bar on the right that shows where the view is in the loaded transcript. */
fun Modifier.scrollBar(list: LazyListState, color: Color, alpha: () -> Float) = drawWithContent {
    drawContent()
    val a = alpha()
    val info = list.layoutInfo
    val shown = info.visibleItemsInfo
    val n = info.totalItemsCount
    if (a == 0f || shown.isEmpty() || !(list.canScrollForward || list.canScrollBackward))
        return@drawWithContent
    // Item counts stand in for heights: rows are mostly short now that the steps fold.
    val first = shown.first()
    val pos = first.index + (-first.offset).coerceAtLeast(0).toFloat() / first.size.coerceAtLeast(1)
    val h = maxOf(size.height * shown.size / n, 24.dp.toPx())
    val f =
        if (!list.canScrollForward) 1f
        else (pos / (n - shown.size).coerceAtLeast(1)).coerceIn(0f, 1f)
    val w = 3.dp.toPx()
    drawRoundRect(
        color.copy(alpha = a),
        Offset(size.width - w - 2.dp.toPx(), (size.height - h) * f),
        Size(w, h),
        CornerRadius(w / 2),
    )
}

/** A turn's folded steps: "5 steps · Bash git status". A tap opens or closes them. */
@Composable
fun StepsRow(steps: List<TranscriptItem>, open: Boolean, onToggle: () -> Unit) {
    val c = Ink.colors
    val calls = steps.filter { it.kind == "tool_call" }
    val n = calls.size.takeIf { it > 0 } ?: steps.size
    // The last call: in a turn that runs, what the agent does now.
    val last = (calls.lastOrNull() ?: steps.last()).text.lineSequence().first()
    Row(
        Modifier.fillMaxWidth()
            .heightIn(min = Ink.space.touch)
            .clickable(role = Role.Button, onClick = onToggle)
            .semantics { stateDescription = if (open) "Expanded" else "Collapsed" },
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        InkIcon(
            if (open) R.drawable.ic_ink_down else R.drawable.ic_ink_right,
            tint = c.muted,
            size = 16.dp,
        )
        Text(
            "$n ${if (n == 1) "step" else "steps"} · $last",
            style = Ink.type.caption,
            color = c.muted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * The end of the transcript while the agent works: the working icon and the time since the last
 * item. The transcript gets a message only when it is complete, so this shows that the agent has
 * not stopped.
 */
@Composable
fun WorkingRow(since: Long, now: () -> Long) {
    val c = Ink.colors
    var t by remember { mutableLongStateOf(now()) }
    LaunchedEffect(Unit) {
        while (true) {
            t = now()
            delay(1000)
        }
    }
    Row(
        Modifier.heightIn(min = 32.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Spinner()
        Text(
            if (since > 0) "Working · ${((t - since) / 1000).coerceAtLeast(0)} s" else "Working",
            style = Ink.type.caption,
            color = c.muted,
        )
    }
}

/**
 * One transcript item. A message from you (or the sender of an agent message) is a tinted card; the
 * agent's reply has its name over it. Tool steps and terminal text show as written, in mono.
 */
@Composable
fun TranscriptRow(it: TranscriptItem, app: String) {
    val c = Ink.colors
    val role = if (it.kind == "text") it.role else it.kind
    // A long press selects the text, for Copy.
    when (role) {
        "terminal" ->
            SelectionContainer {
                Text(it.text, style = Ink.type.codeSmall, color = c.text)
            }
        "tool_call",
        "tool_result" ->
            SelectionContainer {
                Text(
                    it.text,
                    Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(c.well)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    style = Ink.type.codeSmall,
                    color = if (role == "tool_call") c.text else c.muted,
                )
            }
        else -> {
            val user = role == "user"
            Column(
                if (user)
                    Modifier.padding(start = 25.dp)
                        .fillMaxWidth()
                        .clip(InkShape)
                        .background(c.tint)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                else Modifier.fillMaxWidth()
            ) {
                Text(
                    if (user) it.from.ifEmpty { "You" } else appName(app).ifEmpty { it.role },
                    Modifier.padding(bottom = 4.dp),
                    style = Ink.type.caption.copy(fontWeight = FontWeight.SemiBold),
                    color = c.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val blocks = remember(it.text) { messageBlocks(it.text) }
                for (b in blocks) when (b) {
                    is MessageBlock.Text ->
                        SelectionContainer {
                            Text(markdown(b.text, c.blue), style = Ink.type.body, color = c.text)
                        }
                    is MessageBlock.Table -> MessageTable(b)
                }
            }
        }
    }
}

/**
 * The agent's skills that match the [query] after the "/". A tap puts "/name " in the draft; the
 * close key clears the "/".
 */
@Composable
fun SkillList(skills: List<String>?, query: String, onPick: (String) -> Unit, onClose: () -> Unit) {
    val c = Ink.colors
    val shown = skills.orEmpty().filter { it.contains(query, ignoreCase = true) }
    Column(
        Modifier.padding(horizontal = Ink.space.pad)
            .fillMaxWidth()
            .clip(InkShape)
            .background(c.surface)
            .border(Ink.space.line, c.line, InkShape)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(start = 15.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "Skills",
                style = Ink.type.label.copy(fontWeight = FontWeight.SemiBold),
                color = c.text,
            )
            Text(
                if (query.isEmpty()) "Type to filter" else "Matching names",
                Modifier.weight(1f).padding(start = 10.dp),
                style = Ink.type.caption,
                color = c.muted,
            )
            InkKey(R.drawable.ic_ink_close, "Close skills", onClose, tint = c.muted)
        }
        InkDivider()
        // At most a third of the screen, and less when the keyboard leaves less room: the list
        // scrolls inside what the heading leaves.
        Column(
            Modifier.weight(1f, fill = false)
                .heightIn(max = (LocalConfiguration.current.screenHeightDp / 3).dp)
                .verticalScroll(rememberScrollState())
        ) {
            if (shown.isEmpty())
                Text(
                    if (skills == null) "Loading…" else "No skills match. Try a shorter name.",
                    Modifier.padding(14.dp),
                    style = Ink.type.caption,
                    color = c.muted,
                )
            shown.forEachIndexed { i, name ->
                if (i > 0) InkDivider()
                Row(
                    Modifier.fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .clickable(role = Role.Button) { onPick(name) }
                        .padding(horizontal = 15.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "/$name",
                        Modifier.weight(1f),
                        style = Ink.type.label,
                        color = c.blue,
                    )
                    InkIcon(R.drawable.ic_ink_insert, tint = c.muted, size = 17.dp)
                }
            }
        }
    }
}

/** The clipboard, with each copy marked sensitive: Android then hides its preview. */
@Composable
fun SensitiveClipboard(content: @Composable () -> Unit) {
    val base = LocalClipboard.current
    val clip =
        remember(base) {
            object : Clipboard by base {
                override suspend fun setClipEntry(clipEntry: ClipEntry?) {
                    clipEntry?.clipData?.description?.extras =
                        PersistableBundle().apply {
                            putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
                        }
                    base.setClipEntry(clipEntry)
                }
            }
        }
    CompositionLocalProvider(LocalClipboard provides clip, content = content)
}
