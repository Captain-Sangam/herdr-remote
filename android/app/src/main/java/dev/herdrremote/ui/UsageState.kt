package dev.herdrremote.ui

import dev.herdrremote.net.UsageResponse
import dev.herdrremote.net.UsageSource
import dev.herdrremote.net.UsageWindow

internal const val USAGE_STALE_MS = 30 * 60_000L

internal enum class UsageStatus(val mark: String, val label: String) {
    Normal("", ""),
    Near("[!]", "Near limit"),
    Reached("[x]", "Limit reached"),
    Stale("[~]", "Stale"),
    Reset("[↺]", "Reset time passed"),
    Missing("[?]", "No data"),
}

internal fun usageStale(asOf: Long, now: Long): Boolean = now - asOf > USAGE_STALE_MS

internal fun usageWindowStatus(window: UsageWindow, asOf: Long, now: Long): UsageStatus =
    when {
        window.resetsAt <= now -> UsageStatus.Reset
        usageStale(asOf, now) -> UsageStatus.Stale
        window.usedPercent >= 100 -> UsageStatus.Reached
        window.usedPercent >= 90 -> UsageStatus.Near
        else -> UsageStatus.Normal
    }

internal fun UsageResponse?.usageSources(): List<UsageSource?> =
    listOf(this?.claude, this?.codex).map { it?.takeIf { source -> source.windows.isNotEmpty() } }

/** A current warning takes precedence over an older or missing source. */
internal fun usageHeaderStatus(response: UsageResponse?, now: Long): UsageStatus {
    val statuses =
        response.usageSources().flatMap { source ->
            source?.windows?.map { usageWindowStatus(it, source.asOf, now) }
                ?: listOf(UsageStatus.Missing)
        }
    return listOf(
            UsageStatus.Reached,
            UsageStatus.Near,
            UsageStatus.Reset,
            UsageStatus.Stale,
            UsageStatus.Missing,
        )
        .firstOrNull { it in statuses } ?: UsageStatus.Normal
}

/** Claude Code's `/usage` names for the windows: "5h" is the session, "7d" the week. */
internal fun usageWindowName(name: String): String =
    when (name) {
        "5h" -> "Current session"
        "7d" -> "Current week"
        else ->
            if (name.matches(Regex("[0-9]+[mhd]"))) "${name.dropLast(1)} ${name.last()}" else name
    }

/**
 * The reset line, as time left: "Resets in 2 h 14 min", "in 14 min" under an hour, "in 3 d 4 h"
 * over a day. Minutes round up, so "in 1 min" shows until the reset. A reset in the past never
 * shows a negative time.
 */
internal fun usageResetLine(status: UsageStatus, resetsAt: Long, now: Long): String {
    val left = resetsAt - now
    if (status == UsageStatus.Reset || left <= 0) return "Scheduled reset passed"
    val min = (left + 59_999) / 60_000
    val d = min / 1440
    val h = min % 1440 / 60
    val m = min % 60
    val time =
        when {
            d > 0 -> "$d d" + if (h > 0) " $h h" else ""
            h > 0 -> "$h h" + if (m > 0) " $m min" else ""
            else -> "$m min"
        }
    return (if (status == UsageStatus.Stale) "Scheduled reset in " else "Resets in ") + time
}
