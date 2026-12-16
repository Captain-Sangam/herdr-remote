package dev.herdrremote.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.herdrremote.HerdrRemoteApp
import dev.herdrremote.R
import dev.herdrremote.net.UsageResponse
import dev.herdrremote.net.UsageWindow
import dev.herdrremote.ui.theme.InkDivider
import dev.herdrremote.ui.theme.InkGroup
import dev.herdrremote.ui.theme.InkHeader
import dev.herdrremote.ui.theme.InkIcon
import dev.herdrremote.ui.theme.InkKey
import dev.herdrremote.ui.theme.Pane
import java.math.RoundingMode
import java.text.NumberFormat
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

/**
 * One in-memory reading for the paired app. The Usage screen calls [show] on each visit and
 * [dismiss] when it leaves. A request can finish after the screen closes.
 */
internal class SpacesUsage(initialTime: Long) {
    var response by mutableStateOf<UsageResponse?>(null)
        private set

    var open by mutableStateOf(false)
        private set

    var request by mutableIntStateOf(0)
        private set

    var loading by mutableStateOf(true)
        private set

    var failed by mutableStateOf(false)
        private set

    var now by mutableLongStateOf(initialTime)

    val status: UsageStatus
        get() =
            if (response == null && loading) UsageStatus.Normal
            else usageHeaderStatus(response, now)

    fun show() {
        open = true
        refresh()
    }

    fun dismiss() {
        open = false
    }

    fun refresh() {
        request++
        loading = true
        failed = false
    }

    fun complete(id: Int, reading: UsageResponse?) {
        if (id != request) return
        if (reading != null) response = reading
        failed = reading == null
        loading = false
    }
}

@Composable
internal fun rememberSpacesUsage(app: HerdrRemoteApp): SpacesUsage {
    val usage = remember(app) { SpacesUsage(System.currentTimeMillis() + app.store.clockOffsetMs) }
    val request = usage.request
    LaunchedEffect(app, request) {
        val reading =
            try {
                app.api()?.usage()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
        usage.complete(request, reading)
    }
    val sources = usage.response.usageSources().filterNotNull()
    val open = usage.open
    LaunchedEffect(sources, open) {
        while (true) {
            val now = System.currentTimeMillis() + app.store.clockOffsetMs
            usage.now = now
            // Let the icon age and clear expired windows without another API request.
            val deadlines = sources.flatMap { source ->
                val staleAt = source.asOf + USAGE_STALE_MS + 1
                val nextMinute = now + (60_000 - (now - source.asOf).coerceAtLeast(0) % 60_000)
                source.windows.map { it.resetsAt } +
                    staleAt +
                    if (open) listOf(nextMinute) else emptyList()
            }
            val next = deadlines.filter { it > now }.minOrNull() ?: break
            delay(next - now)
        }
    }
    return usage
}

@Composable
private fun UsageStatus.signal(): Color =
    when (this) {
        UsageStatus.Near,
        UsageStatus.Stale,
        UsageStatus.Reset -> Pane.colors.warn
        UsageStatus.Reached -> Pane.colors.danger
        UsageStatus.Missing -> Pane.colors.muted
        UsageStatus.Normal -> Pane.colors.text
    }

private fun UsageStatus.icon(): Int =
    when (this) {
        UsageStatus.Near,
        UsageStatus.Reached -> R.drawable.ic_ink_error
        UsageStatus.Reset -> R.drawable.ic_ink_refresh
        else -> R.drawable.ic_ink_idle
    }

/** The usage key in a header: the gauge, and a dot in the colour of a warning. */
@Composable
internal fun UsageKey(usage: SpacesUsage, onClick: () -> Unit) {
    val status = usage.status
    Box(
        Modifier.size(Pane.space.touch)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics {
                contentDescription = "Usage limits"
                if (status.label.isNotEmpty()) stateDescription = status.label
            },
        contentAlignment = Alignment.Center,
    ) {
        InkIcon(R.drawable.ic_ink_gauge, tint = Pane.colors.text, size = 22.dp)
        if (status != UsageStatus.Normal)
            Box(
                Modifier.align(Alignment.TopEnd)
                    .padding(top = 10.dp, end = 10.dp)
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(status.signal())
            )
    }
}

/**
 * Usage limits, a full screen: a fold for each provider with its meters and countdowns. A visit
 * refreshes the reading and runs the minute ticks; leaving stops them.
 */
@Composable
internal fun UsageScreen(usage: SpacesUsage, onBack: () -> Unit) {
    DisposableEffect(usage) {
        usage.show()
        onDispose { usage.dismiss() }
    }
    val c = Pane.colors
    val response = usage.response
    val latest = response.usageSources().filterNotNull().maxOfOrNull { it.asOf }
    var closed by rememberSaveable { mutableStateOf(listOf<String>()) }
    Column(Modifier.fillMaxSize()) {
        InkHeader(
            "Usage limits",
            onBack = onBack,
            subtitle =
                when {
                    usage.loading -> "Loading…"
                    latest != null -> readAge(latest, usage.now)
                    else -> "From your hub"
                },
        ) {
            InkKey(
                R.drawable.ic_ink_refresh,
                "Refresh usage",
                usage::refresh,
                tint = c.text,
                enabled = !usage.loading,
            )
        }
        Column(
            Modifier.weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Pane.space.pad)
                .padding(bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (latest != null && usageStale(latest, usage.now)) UsageFlag(UsageStatus.Stale)
            if (usage.failed) UsageFlag(UsageStatus.Reached, "Could not read usage.")
            if (response != null || !usage.loading)
                for ((name, source) in
                    listOf("Claude Code" to response?.claude, "Codex" to response?.codex)) {
                    val open = name !in closed
                    InkGroup {
                        Row(
                            Modifier.fillMaxWidth()
                                .heightIn(min = 60.dp)
                                .clickable(role = Role.Button) {
                                    closed = if (open) closed + name else closed - name
                                }
                                .semantics(mergeDescendants = true) {
                                    stateDescription = if (open) "Expanded" else "Collapsed"
                                },
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            InkIcon(R.drawable.ic_ink_command, tint = c.blue)
                            Text(name, style = Pane.type.title, color = c.text)
                            val plan = source?.plan?.takeIf { it.isNotBlank() }
                            Text(
                                plan?.replaceFirstChar { it.titlecase(Locale.ROOT) }.orEmpty(),
                                Modifier.weight(1f),
                                style = Pane.type.caption,
                                color = c.muted,
                            )
                            InkIcon(
                                if (open) R.drawable.ic_ink_up else R.drawable.ic_ink_down,
                                tint = c.muted,
                                size = 18.dp,
                            )
                        }
                        if (open) {
                            InkDivider()
                            Column(
                                Modifier.padding(top = 15.dp, bottom = 18.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp),
                            ) {
                                if (source == null || source.windows.isEmpty())
                                    UsageFlag(UsageStatus.Missing)
                                else {
                                    if (source.asOf != latest)
                                        Column {
                                            if (usageStale(source.asOf, usage.now))
                                                UsageFlag(UsageStatus.Stale)
                                            Text(
                                                readAge(source.asOf, usage.now),
                                                style = Pane.type.caption,
                                                color = c.muted,
                                            )
                                        }
                                    source.windows.forEach {
                                        UsageMeter(it, source.asOf, usage.now)
                                    }
                                }
                            }
                        }
                    }
                }
            Text(
                "Claude Code updates limits only during a session.",
                Modifier.padding(top = 4.dp),
                style = Pane.type.caption,
                color = c.muted,
            )
        }
    }
}

@Composable
private fun UsageMeter(window: UsageWindow, asOf: Long, now: Long) {
    val c = Pane.colors
    val status = usageWindowStatus(window, asOf, now)
    val high = status == UsageStatus.Near || status == UsageStatus.Reached
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Text(
                usageWindowName(window.name),
                Modifier.weight(1f),
                style = Pane.type.body,
                color = c.text,
            )
            if (status == UsageStatus.Reset) {
                Text("Reset", style = Pane.type.body, color = c.muted)
            } else {
                val percent = formatPercent(window.usedPercent)
                val previous = if (status == UsageStatus.Stale) "Last read " else ""
                Text(
                    "$previous${percent}% used",
                    style = Pane.type.body.copy(fontWeight = FontWeight.SemiBold),
                    color =
                        when {
                            status == UsageStatus.Stale -> c.muted
                            high -> c.warn
                            else -> c.text
                        },
                )
            }
        }
        if (status != UsageStatus.Reset) {
            val fill =
                when (status) {
                    UsageStatus.Stale -> c.accent.copy(alpha = 0.45f)
                    UsageStatus.Normal -> c.accent
                    else -> c.blue
                }
            Box(
                Modifier.fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(c.line)
            ) {
                Box(
                    Modifier.fillMaxWidth((window.usedPercent / 100).coerceIn(0.0, 1.0).toFloat())
                        .height(6.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(fill)
                )
            }
        }
        if (status in listOf(UsageStatus.Near, UsageStatus.Reached, UsageStatus.Reset))
            UsageFlag(status)
        Text(
            usageResetLine(status, window.resetsAt, now),
            style = Pane.type.caption,
            color = c.muted,
        )
    }
}

/** A usage warning: its icon and words. Limit reached is bold. */
@Composable
private fun UsageFlag(status: UsageStatus, text: String = status.label) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        InkIcon(status.icon(), tint = status.signal(), size = 15.dp)
        Text(
            text,
            style =
                Pane.type.caption.copy(
                    fontWeight =
                        if (status == UsageStatus.Reached) FontWeight.Bold else FontWeight.Medium
                ),
            color = if (status == UsageStatus.Missing) Pane.colors.muted else Pane.colors.text,
        )
    }
}

private val clockFormat = DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT)

private fun readAge(asOf: Long, now: Long): String {
    val time = Instant.ofEpochMilli(asOf).atZone(ZoneId.systemDefault()).format(clockFormat)
    val minutes = (now - asOf).coerceAtLeast(0) / 60_000
    return "Mac read $time · $minutes min ago"
}

private fun formatPercent(percent: Double): String =
    NumberFormat.getNumberInstance()
        .apply {
            maximumFractionDigits = 1
            roundingMode = RoundingMode.DOWN
            isGroupingUsed = false
        }
        .format(percent)
