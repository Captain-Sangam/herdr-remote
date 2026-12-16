package dev.herdrremote.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.SaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.herdrremote.HerdrRemoteApp
import dev.herdrremote.R
import dev.herdrremote.net.Space
import dev.herdrremote.ui.theme.BottomBar
import dev.herdrremote.ui.theme.Destination
import dev.herdrremote.ui.theme.Ink
import dev.herdrremote.ui.theme.InkButton
import dev.herdrremote.ui.theme.InkDrawer
import dev.herdrremote.ui.theme.InkKey
import dev.herdrremote.ui.theme.InkNote
import dev.herdrremote.ui.theme.InkTheme
import dev.herdrremote.ui.theme.NoteKind
import kotlinx.coroutines.launch

/**
 * The app's state for one pairing, kept across screens, a relock and a recreation of the activity.
 * A `Screen` holds a `Space`, so the stack stays here and never goes in a `Bundle`.
 */
class AppModel : ViewModel() {
    /** The spaces list that every screen shows ([rememberSpaces]). */
    var spaces by mutableStateOf(SpacesLoad())

    /**
     * The agent of a notification that the app has not opened yet. It opens after the unlock, and
     * once the user leaves Create.
     */
    var pending by mutableStateOf<String?>(null)

    /** The screens the user opened, with the one that shows last. */
    var stack by mutableStateOf(startStack(null))

    /** The pairing generation: a new one starts a new holder of the screens' saved state. */
    var gen by mutableIntStateOf(0)

    /**
     * Pairing and Forget start again: a new stack, no pending agent, and a new generation, so no
     * draft passes into the next pairing.
     */
    fun reset() {
        spaces = SpacesLoad()
        pending = null
        stack = startStack(null)
        gen++
    }
}

sealed class Screen {
    data object Home : Screen()

    data object Spaces : Screen()

    data object AllAgents : Screen()

    data object Settings : Screen()

    data class SpaceDetail(val space: Space) : Screen()

    data class AgentDetail(val address: String) : Screen()

    data object Usage : Screen()

    /** Create: a new tab, in [space] when it is set, or a new space when [newSpace]. */
    data class Create(val space: Space? = null, val newSpace: Boolean = false) : Screen()

    /** The key of the screen's saved state (scroll, search, folds) while it is on the stack. */
    val key: String
        get() =
            when (this) {
                is SpaceDetail -> "space:${space.id}"
                is AgentDetail -> "agent:$address"
                is Create -> "create"
                else -> toString()
            }
}

/**
 * One screen of the stack, with its saved state in [holder]. SaveableStateProvider wraps its
 * content in ReusableContent: when only the key changes, as from one agent to another through a
 * notification, Compose reuses the old screen's layout nodes, and the reused nodes lost their clip
 * shapes (square segments and send key). The key group gives each screen new nodes.
 */
@Composable
fun ScreenHost(holder: SaveableStateHolder, key: String, content: @Composable () -> Unit) =
    key(key) { holder.SaveableStateProvider(key, content) }

/** The four roots, in the order of the bottom bar. */
val ROOTS = listOf(Screen.Home, Screen.Spaces, Screen.AllAgents, Screen.Settings)

/** The stack when the app opens: Home, and the agent that a notification opens on top. */
fun startStack(address: String?): List<Screen> =
    listOfNotNull(Screen.Home, address?.let { Screen.AgentDetail(it) })

/** Opens [s]: a root starts again from Home (Back from a root goes Home); any other goes on top. */
fun push(stack: List<Screen>, s: Screen): List<Screen> =
    when {
        s == Screen.Home -> listOf(Screen.Home)
        s in ROOTS -> listOf(Screen.Home, s)
        stack.lastOrNull() == s -> stack
        else -> stack + s
    }

/**
 * The stack for a notification's agent: the agent with Home under it. Null while there is none, or
 * while Create is the top screen. A new stack would cancel a start that runs, and would leave
 * Create without Back, which keeps its draft for the next Create.
 */
fun openPending(pending: String?, stack: List<Screen>): List<Screen>? =
    if (pending == null || stack.lastOrNull() is Screen.Create) null else startStack(pending)

/** Back: the screen the user came from. Null at Home, where Back leaves the app. */
fun pop(stack: List<Screen>): List<Screen>? = if (stack.size <= 1) null else stack.dropLast(1)

private val BAR =
    listOf(
        Destination("Home", R.drawable.ic_ink_home),
        Destination("Spaces", R.drawable.ic_ink_folder),
        Destination("Agents", R.drawable.ic_ink_agents),
        Destination("Settings", R.drawable.ic_ink_settings),
    )

/** The drawer: the roots, then Usage limits, New tab and New space. */
private val DRAWER =
    BAR +
        listOf(
            Destination("Usage limits", R.drawable.ic_ink_gauge),
            Destination("New tab", R.drawable.ic_ink_add),
            Destination("New space", R.drawable.ic_ink_folder),
        )
private val DRAWER_TARGETS =
    ROOTS + listOf(Screen.Usage, Screen.Create(), Screen.Create(newSpace = true))

/** The Ink design system: ui/theme and docs/design.md. */
@Composable fun HerdrRemoteTheme(content: @Composable () -> Unit) = InkTheme(content = content)

/** No agent data here (SR-11): only the app's name and the Unlock key. */
@Composable
fun LockedScreen(note: String?, onUnlock: () -> Unit) {
    HerdrRemoteTheme {
        val c = Ink.colors
        Surface(Modifier.fillMaxSize()) {
            // Top-aligned: the system fingerprint sheet covers the lower half.
            Column(
                Modifier.fillMaxSize()
                    .safeDrawingPadding()
                    .padding(top = 88.dp, start = Ink.space.xl, end = Ink.space.xl),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // The launcher icon's foreground, cropped to its 72 dp safe zone.
                Box(
                    Modifier.padding(bottom = 10.dp)
                        .size(84.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(colorResource(R.color.ic_launcher_background)),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painterResource(R.drawable.ic_launcher_foreground),
                        null,
                        Modifier.requiredSize(126.dp),
                    )
                }
                Text("Herdr Remote", style = Ink.type.head, color = c.text)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(painterResource(R.drawable.ic_lock), null, Modifier.size(16.dp), c.muted)
                    Text("Locked", style = Ink.type.label, color = c.muted)
                }
                if (note != null) InkNote(note, NoteKind.Error)
                InkButton(
                    "Unlock",
                    onUnlock,
                    Modifier.padding(top = 14.dp).widthIn(min = 200.dp),
                    primary = true,
                )
            }
        }
    }
}

/**
 * The paired app, or pairing. [holder] keeps each screen's saved state (drafts, scrolls, folds). It
 * lives above the lock, so a relock and a recreation keep the user's place.
 */
@Composable
fun HerdrRemoteUi(app: HerdrRemoteApp, holder: SaveableStateHolder) {
    val model: AppModel = viewModel()
    var paired by remember { mutableStateOf(app.store.paired) }
    HerdrRemoteTheme {
        Surface(Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxSize().safeDrawingPadding()) {
                if (!paired) {
                    PairScreen(
                        app = app,
                        onPaired = {
                            model.reset()
                            paired = true
                            app.repository.start()
                        },
                    )
                } else {
                    // A notification's agent, once, after the unlock (this branch shows only then).
                    LaunchedEffect(model.pending, model.stack) {
                        openPending(model.pending, model.stack)?.let {
                            model.stack = it
                            model.pending = null
                        }
                    }
                    val usage = rememberSpacesUsage(app)
                    val scope = rememberCoroutineScope()
                    val drawer = rememberDrawerState(DrawerValue.Closed)
                    val screen = model.stack.last()
                    val go = { s: Screen -> model.stack = push(model.stack, s) }
                    val back = {
                        holder.removeState(model.stack.last().key)
                        model.stack = pop(model.stack) ?: model.stack
                    }
                    val closeDrawer = { scope.launch { drawer.close() } }
                    BackHandler(enabled = model.stack.size > 1) { back() }
                    BackHandler(enabled = drawer.isOpen) { closeDrawer() }
                    val onAgent = { address: String -> go(Screen.AgentDetail(address)) }
                    val usageKey = @Composable { UsageKey(usage) { go(Screen.Usage) } }
                    val newKey =
                        @Composable { newSpace: Boolean ->
                            InkKey(
                                R.drawable.ic_ink_add,
                                if (newSpace) "New space" else "New tab",
                                { go(Screen.Create(newSpace = newSpace)) },
                                tint = Ink.colors.accent,
                            )
                        }
                    InkDrawer(
                        drawer,
                        DRAWER,
                        current = DRAWER_TARGETS.indexOf(screen),
                        onPick = {
                            closeDrawer()
                            go(DRAWER_TARGETS[it])
                        },
                        onClose = { closeDrawer() },
                    ) {
                        Column(Modifier.fillMaxSize()) {
                            Box(Modifier.weight(1f)) {
                                ScreenHost(holder, screen.key) {
                                    when (val s = screen) {
                                        Screen.Home ->
                                            HomeScreen(
                                                app,
                                                onSpace = { go(Screen.SpaceDetail(it)) },
                                                onAgent = onAgent,
                                                onMenu = { scope.launch { drawer.open() } },
                                            ) {
                                                usageKey()
                                                newKey(false)
                                            }
                                        Screen.Spaces ->
                                            SpacesScreen(
                                                app,
                                                onSpace = { go(Screen.SpaceDetail(it)) },
                                                onAgent = onAgent,
                                            ) {
                                                usageKey()
                                                newKey(true)
                                            }
                                        Screen.AllAgents ->
                                            AllAgentsScreen(app, onAgent = onAgent) {
                                                usageKey()
                                                newKey(false)
                                            }
                                        is Screen.SpaceDetail ->
                                            SpaceScreen(
                                                app,
                                                s.space,
                                                onAgent = onAgent,
                                                onBack = back,
                                                onNewTab = { go(Screen.Create(it)) },
                                            )
                                        is Screen.AgentDetail ->
                                            AgentScreen(app, s.address, onBack = back)
                                        Screen.Usage -> UsageScreen(usage, onBack = back)
                                        is Screen.Create ->
                                            CreateScreen(
                                                app,
                                                s.space,
                                                s.newSpace,
                                                onBack = back,
                                                onStarted = back,
                                            )
                                        Screen.Settings ->
                                            SettingsScreen(
                                                app,
                                                onForget = {
                                                    model.reset()
                                                    paired = false
                                                },
                                                onUsage = { go(Screen.Usage) },
                                            ) {
                                                usageKey()
                                            }
                                    }
                                }
                            }
                            val tab = ROOTS.indexOf(screen)
                            if (tab >= 0) {
                                val state by app.repository.state.collectAsStateWithLifecycle()
                                BottomBar(
                                    BAR,
                                    tab,
                                    onSelect = { go(ROOTS[it]) },
                                    badges = mapOf(2 to state.agents.values.count { it.blocked }),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
