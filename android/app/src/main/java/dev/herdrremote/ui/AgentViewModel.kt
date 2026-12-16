package dev.herdrremote.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.herdrremote.Gate
import dev.herdrremote.HerdrRemoteApp
import dev.herdrremote.net.Agent
import dev.herdrremote.net.ApiException
import dev.herdrremote.net.DecisionRequest
import dev.herdrremote.net.HerdrApi
import dev.herdrremote.net.MessageRequest
import dev.herdrremote.net.PromptView
import dev.herdrremote.net.TranscriptItem
import dev.herdrremote.net.TranscriptPage
import dev.herdrremote.net.UnreachableException
import dev.herdrremote.net.Uuid7
import dev.herdrremote.ui.theme.NoteKind
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class TranscriptState(
    val source: String = "",
    val hint: String? = null,
    val model: String = "",
    val items: List<TranscriptItem> = emptyList(),
    val nextCursor: String = "",
    val loading: Boolean = false,
    val error: String? = null,
)

/**
 * The newest page on top of the items the phone holds. A transcript only grows, so the page starts
 * inside [old]: what lies before it (the earlier pages the user loaded) stays. Null when they do
 * not overlap (another file, or terminal text).
 */
fun mergeTail(old: List<TranscriptItem>, page: List<TranscriptItem>): List<TranscriptItem>? {
    if (old.isEmpty()) return page
    val i =
        old.indices.firstOrNull { i ->
            old.size - i <= page.size && old.subList(i, old.size) == page.subList(0, old.size - i)
        } ?: return null
    return old.subList(0, i) + page
}

/** The reload times after work ends, from the start of the loop. Then each [IDLE_WAIT]. */
private val afterWork = listOf(0L, 1_000L, 3_000L, 8_000L, 18_000L)
private const val IDLE_WAIT = 30_000L

/**
 * The wait before reload [n] of the transcript loop (reload 0 runs at once): 1 s while the agent
 * works; after work ends, reloads at 1 s, 3 s, 8 s and 18 s, then each 30 s. Claude Code can write
 * the last record after the turn event, and the loop does not assume how long after.
 */
fun reloadWait(working: Boolean, n: Int): Long =
    when {
        working -> 1_000L
        n < afterWork.size -> afterWork[n] - afterWork[n - 1]
        else -> IDLE_WAIT
    }

/**
 * The transcript pages, one request at a time: a page that lands after a newer one would replace it
 * ([mergeTail]).
 */
class TranscriptLoader(private val fetch: suspend (cursor: String?) -> TranscriptPage) {
    private val _state = MutableStateFlow(TranscriptState())
    val state = _state.asStateFlow()
    private val lock = Mutex()

    /** Fetches the newest page and merges it in, keeping the earlier pages the user loaded. */
    suspend fun refresh() = lock.withLock {
        val page =
            try {
                fetch(null)
            } catch (e: Exception) {
                _state.update { it.copy(error = Texts.error(e)) }
                return@withLock
            }
        _state.update {
            val merged = if (page.source == it.source) mergeTail(it.items, page.items) else null
            it.copy(
                source = page.source,
                hint = page.hint,
                model = page.model.ifEmpty { it.model },
                items = merged ?: page.items,
                // Earlier pages stay: so does the cursor before the first of them.
                nextCursor =
                    if (merged != null && merged.size > page.items.size) it.nextCursor
                    else page.nextCursor,
                error = null,
            )
        }
    }

    /** Pages back: the earlier items go in front. A stale cursor starts again from the end. */
    suspend fun loadOlder() {
        val cur = _state.value
        if (cur.loading || cur.nextCursor.isEmpty()) return
        _state.update { it.copy(loading = true) }
        val restart = lock.withLock {
            // A refresh may have run while this waited: its cursor is the one to use.
            val cursor = _state.value.nextCursor
            try {
                if (cursor.isEmpty()) {
                    _state.update { it.copy(loading = false) }
                    return@withLock false
                }
                val page = fetch(cursor)
                _state.update {
                    it.copy(
                        items = page.items + it.items,
                        nextCursor = page.nextCursor,
                        loading = false,
                    )
                }
                false
            } catch (e: ApiException) {
                if (e.reason == "cursor") {
                    _state.value = TranscriptState()
                    true
                } else {
                    _state.update { it.copy(loading = false, error = Texts.error(e)) }
                    false
                }
            } catch (e: Exception) {
                _state.update { it.copy(loading = false, error = Texts.error(e)) }
                false
            }
        }
        if (restart) refresh()
    }
}

/**
 * The request for an action on the prompt [p] that the screen drew: its turn and hash, not those of
 * a newer prompt read after it, so the daemon refuses an action on a screen the user did not see.
 */
fun decisionRequest(
    p: PromptView,
    requestId: String,
    decision: String,
    key: String? = null,
    text: String? = null,
) = DecisionRequest(requestId, decision, p.turn, p.promptHash, key, text)

/** What the phone says for each result and each 409 reason (steps 7 and 11). */
object Texts {
    /** The words for a [result]. An applied Approve or Deny ([decision]) names the action. */
    fun result(result: String, decision: String? = null): String =
        when (result) {
            "applied" ->
                when (decision) {
                    "approve" -> "Approved. The agent continues."
                    "deny" -> "Denied."
                    else -> "Done. The agent continues."
                }
            "sent_unconfirmed" -> "Sent. The agent has not confirmed it yet."
            "uncertain" ->
                "Someone used the Mac at the same moment. Check the transcript before you act again."
            "sent" -> "Sent to the agent."
            "started" -> "Started. The agent shows here when it reports."
            "outcome_unknown" -> "Outcome unknown. Check the transcript before you send again."
            else -> result
        }

    fun error(e: Throwable): String =
        when (e) {
            is ApiException ->
                when (e.reason) {
                    "stale" -> "The prompt has moved on. Reload it."
                    "changed" -> "The prompt changed. Reload it."
                    "already_answered" -> "This prompt was already answered."
                    "mac_in_use" ->
                        "Someone is using the Mac right now (idle ${((e.idleMs ?: 0) / 1000)} s). Try again when it is free."
                    "not_actionable" ->
                        "This prompt cannot be answered from the phone. Answer it on the Mac."
                    "blocked" -> "The agent is waiting on a prompt. Answer that first."
                    "not_agent" -> "This terminal is not an agent."
                    "expired_request" -> "The phone's clock differs from the Mac's. Try again."
                    "cursor" -> "The transcript changed. Start again from the end."
                    "leading_dash" -> "A first message cannot start with -."
                    "not_launchable" -> "Herdr cannot start an agent there."
                    else ->
                        when {
                            e.status == 400 && e.error == "bad text" ->
                                "Write the answer on one line, with no tabs."
                            e.status == 429 -> "Too fast. Wait a second and try again."
                            e.status == 503 -> "The Mac cannot reach Herdr right now."
                            else -> e.error
                        }
                }
            is UnreachableException -> "The Mac is not reachable."
            else -> "Outcome unknown. Check the transcript before you send again."
        }

    /**
     * The note after a [decision] with the [result]. An answer that landed shows as the question's
     * next screen, not as a note.
     */
    fun decisionNote(result: String, decision: String): String? =
        if (result == "applied" && (decision == "answer" || decision == "text")) null
        else result(result, decision)

    /** How a note looks: Ok when applied or sent, Warn when not confirmed, Error for the rest. */
    fun kind(note: String): NoteKind =
        when (note) {
            result("applied"),
            result("applied", "approve"),
            result("applied", "deny"),
            result("sent"),
            result("started") -> NoteKind.Ok
            result("sent_unconfirmed"),
            result("uncertain"),
            result("outcome_unknown"),
            LAUNCH_UNKNOWN -> NoteKind.Warn
            else -> NoteKind.Error
        }

    /**
     * After an action: the daemon's own reply keeps its reason; any other failure may have reached
     * the Mac.
     */
    fun actionError(e: Throwable): String =
        if (e is ApiException) error(e) else result("outcome_unknown")

    /** A tab or space that may have started: a second Start could make a second agent. */
    const val LAUNCH_UNKNOWN =
        "Outcome unknown. Check Herdr on the Mac before you start another agent."

    /**
     * The note when a prompt refresh fails: a Reload the user asked for reports it; the refresh
     * after an action keeps the action's note.
     */
    fun refreshError(current: String?, e: Throwable, manual: Boolean): String? =
        if (manual) error(e) else current
}

class AgentViewModel(private val app: HerdrRemoteApp, val address: String) : ViewModel() {
    val agent: StateFlow<Agent?> =
        app.repository.state
            .map { it.agents[address] }
            .stateIn(
                viewModelScope,
                SharingStarted.Eagerly,
                app.repository.state.value.agents[address],
            )

    private val loader = TranscriptLoader { app.api()!!.transcript(address, it) }
    val transcript = loader.state
    private val _prompt = MutableStateFlow<PromptView?>(null)
    val prompt = _prompt.asStateFlow()
    private val _note = MutableStateFlow<String?>(null)
    /** The last action's outcome, in words. */
    val note = _note.asStateFlow()
    private val _busy = MutableStateFlow(false)
    val busy = _busy.asStateFlow()
    private val _skills = MutableStateFlow<List<String>?>(null)
    /** The agent's skills, for the picker. Null until [loadSkills] gets them. */
    val skills = _skills.asStateFlow()

    private var lastTurn: Long = -1

    init {
        loadTranscript()
        viewModelScope.launch {
            agent.collect { a ->
                if (a != null && (a.turn != lastTurn)) {
                    lastTurn = a.turn
                    loadTranscript()
                }
                if (a?.blocked == true) refreshPrompt() else _prompt.value = null
            }
        }
    }

    /** The Mac's clock, which the transcript times use. */
    fun now(): Long = app.api()?.now() ?: System.currentTimeMillis()

    fun loadTranscript() {
        viewModelScope.launch { refresh() }
    }

    suspend fun refresh() = loader.refresh()

    fun loadOlder() {
        viewModelScope.launch { loader.loadOlder() }
    }

    fun refreshPrompt(manual: Boolean = true) {
        viewModelScope.launch {
            try {
                _prompt.value = app.api()!!.prompt(address)
            } catch (e: Exception) {
                _note.value = Texts.refreshError(_note.value, e, manual)
            }
        }
    }

    fun loadSkills() {
        if (_skills.value != null) return
        viewModelScope.launch {
            _skills.value = runCatching { app.api()!!.skills(address).skills }.getOrNull()
        }
    }

    /**
     * Approve or deny the prompt [p] that the screen drew. Never retried by the app: an unknown
     * outcome is shown as such.
     */
    fun decide(p: PromptView, approve: Boolean) = act(p, if (approve) "approve" else "deny", null)

    /** Presses an option of the drawn question [p], or Next. Guarded like [decide]. */
    fun answer(p: PromptView, key: String) = act(p, "answer", key)

    /**
     * Types [text] into the drawn question's empty field and presses Enter. Guarded like [decide].
     */
    fun answerText(p: PromptView, text: String) = act(p, "text", null, text)

    private fun act(p: PromptView, decision: String, key: String?, text: String? = null) {
        if (Gate.locked) {
            _note.value = "Unlock the app first."
            return
        }
        if (!p.actionable) {
            _note.value = "Answer this on the Mac."
            return
        }
        val api = app.api() ?: return
        _busy.value = true
        viewModelScope.launch {
            try {
                val res =
                    api.decide(
                        address,
                        decisionRequest(p, Uuid7.make(api.now()), decision, key, text),
                    )
                _note.value = Texts.decisionNote(res, decision)
            } catch (e: Exception) {
                _note.value = Texts.actionError(e)
                resyncIfExpired(e, api)
            }
            _busy.value = false
            refreshPrompt(manual = false)
        }
    }

    fun send(text: String, onSent: () -> Unit) {
        if (Gate.locked) {
            _note.value = "Unlock the app first."
            return
        }
        val api = app.api() ?: return
        if (text.isBlank()) return
        _busy.value = true
        viewModelScope.launch {
            try {
                _note.value =
                    Texts.result(api.message(address, MessageRequest(Uuid7.make(api.now()), text)))
                onSent()
            } catch (e: Exception) {
                _note.value = Texts.actionError(e)
                resyncIfExpired(e, api)
            }
            _busy.value = false
        }
    }

    /**
     * A clock that drifted gets expired_request: resync it from /v1/hello. The action is not sent
     * again.
     */
    private fun resyncIfExpired(e: Throwable, api: HerdrApi) {
        if (e is ApiException && e.reason == "expired_request")
            viewModelScope.launch { runCatching { api.hello() } }
    }
}
