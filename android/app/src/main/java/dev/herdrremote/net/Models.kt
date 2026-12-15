package dev.herdrremote.net

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Agent(
    val address: String,
    val space: String = "",
    val tab: String = "",
    val where: String = "",
    val app: String = "",
    val state: String = "",
    val kind: String? = null,
    val msg: String? = null,
    val turn: Long = 0,
    val title: String = "",
    val cols: Int = 0,
    val rows: Int = 0,
) {
    val blocked
        get() = state == "blocked"

    val label
        get() = tab.ifEmpty { where.ifEmpty { address } }
}

@Serializable
data class Space(val id: String, val name: String, val agents: List<Agent> = emptyList())

@Serializable
data class UsageResponse(val claude: UsageSource? = null, val codex: UsageSource? = null)

@Serializable
data class UsageSource(
    @SerialName("as_of") val asOf: Long,
    val plan: String? = null,
    val windows: List<UsageWindow> = emptyList(),
)

@Serializable
data class UsageWindow(
    val name: String,
    @SerialName("used_percent") val usedPercent: Double,
    @SerialName("resets_at") val resetsAt: Long,
)

/** [from] is the sender of an agent message (`<hc from>`), shown in place of "you". */
@Serializable
data class TranscriptItem(
    val role: String,
    val kind: String,
    val text: String,
    val ts: Long = 0,
    val from: String = "",
)

@Serializable
data class TranscriptPage(
    val source: String,
    val hint: String? = null,
    val model: String = "",
    val items: List<TranscriptItem> = emptyList(),
    @SerialName("next_cursor") val nextCursor: String = "",
)

/**
 * One key of a question: a digit for an option, or "tab" for Next after a multi-select. [detail] is
 * the description under the option. [checked] is a multi-select option's box, as the Mac shows it.
 */
@Serializable
data class PromptOption(
    val key: String,
    val label: String,
    val detail: String = "",
    val checked: Boolean? = null,
) {
    /** The label without its check box. */
    val name
        get() = if (checked != null) label.substringAfter("] ") else label
}

@Serializable
data class PromptView(
    val app: String = "",
    val kind: String? = null,
    val msg: String = "",
    val block: String = "",
    /** A question's block above its options: the options show as keys, not twice. */
    val question: String = "",
    val options: List<PromptOption> = emptyList(),
    /** An empty "Type something" field on the Mac, which a text answer fills. */
    val input: Boolean = false,
    val turn: Long = 0,
    @SerialName("prompt_hash") val promptHash: String = "",
    val actionable: Boolean = false,
    val reason: String? = null,
) {
    /**
     * A permission prompt that Approve and Deny answer. A question has [options] or a text field
     * ([input]) instead.
     */
    val approvable
        get() = actionable && options.isEmpty() && !input
}

@Serializable data class Skills(val skills: List<String> = emptyList())

/** A folder from Herdr's recent list, where the phone can start a new space. */
@Serializable data class RecentFolder(val name: String = "", val folder: String)

/**
 * A new tab or space that runs [agent] ("claude" or "codex"). The daemon builds the arguments.
 * [folder] is a new space's recent folder; [message] is the optional first message.
 */
@Serializable
data class LaunchRequest(
    @SerialName("request_id") val requestId: String,
    val agent: String,
    val folder: String? = null,
    val message: String? = null,
)

@Serializable
data class Hello(
    @SerialName("daemon_version") val version: String = "",
    @SerialName("server_time_ms") val serverTimeMs: Long = 0,
    val endpoints: List<String> = emptyList(),
)

@Serializable data class ResultBody(val result: String)

@Serializable
data class ErrorBody(
    val error: String = "",
    val reason: String? = null,
    @SerialName("idle_ms") val idleMs: Long? = null,
)

/**
 * [decision] is approve, deny, answer or text. An answer names the option's [key]; a text answer
 * carries the [text] for the field.
 */
@Serializable
data class DecisionRequest(
    @SerialName("request_id") val requestId: String,
    val decision: String,
    val turn: Long,
    @SerialName("prompt_hash") val promptHash: String,
    val key: String? = null,
    val text: String? = null,
)

@Serializable
data class MessageRequest(@SerialName("request_id") val requestId: String, val text: String)

@Serializable data class EnrollRequest(val token: String, val name: String)

@Serializable data class EnrollResponse(@SerialName("device_id") val deviceId: String)
