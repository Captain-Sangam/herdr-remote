package dev.herdrremote.ui.theme

import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.herdrremote.R

/** A 1 dp rule under the element, solid or dashed. */
fun Modifier.bottomRule(color: Color, dashed: Boolean = false) = rule(color, bottom = true, dashed)

/** A 1 dp rule over the element. */
fun Modifier.topRule(color: Color) = rule(color, bottom = false, dashed = false)

private fun Modifier.rule(color: Color, bottom: Boolean, dashed: Boolean) = drawBehind {
    val w = 1.dp.toPx()
    val y = if (bottom) size.height - w / 2 else w / 2
    val dash =
        if (dashed) PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx())) else null
    drawLine(color, Offset(0f, y), Offset(size.width, y), w, pathEffect = dash)
}

/**
 * The phone's "Remove animations": the animator duration scale is 0. Nothing then blinks or spins.
 */
@Composable
internal fun animationsOff(): Boolean {
    val cr = LocalContext.current.contentResolver
    return remember(cr) {
        Settings.Global.getFloat(cr, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
}

/** What a [PaneNote] reports. */
enum class NoteKind {
    Ok,
    Warn,
    Error,
}

/**
 * The result of an action, in words ("Done. The agent continues."), on the well colour with an
 * icon. An error is bold in the text colour with the error icon; a warning is blue. Use the texts
 * in AgentViewModel.Texts.
 */
@Composable
fun PaneNote(text: String, kind: NoteKind, modifier: Modifier = Modifier) {
    val c = Pane.colors
    Row(
        modifier
            .fillMaxWidth()
            .clip(InkShape)
            .background(c.well)
            .heightIn(min = 40.dp)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.spacedBy(9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        InkIcon(
            when (kind) {
                NoteKind.Ok -> R.drawable.ic_ink_done
                NoteKind.Warn -> R.drawable.ic_ink_blocked
                NoteKind.Error -> R.drawable.ic_ink_error
            },
            Modifier.clearAndSetSemantics {},
            tint =
                when (kind) {
                    NoteKind.Ok -> c.blue
                    NoteKind.Warn -> c.warn
                    NoteKind.Error -> c.danger
                },
            size = 18.dp,
        )
        Text(
            text,
            style =
                Pane.type.label.copy(
                    fontWeight = if (kind == NoteKind.Error) FontWeight.Bold else FontWeight.Normal
                ),
            color = c.text,
        )
    }
}

/**
 * A command, a diff or prompt text, exactly as the agent shows it: mono, no wrapping, scrolls both
 * ways, at most [maxHeight] high so that the keys under it stay in reach.
 */
@Composable
fun CodeBlock(text: String, modifier: Modifier = Modifier, maxHeight: Dp = Dp.Infinity) {
    val c = Pane.colors
    Text(
        text,
        modifier
            .fillMaxWidth()
            .heightIn(max = maxHeight)
            .clip(RoundedCornerShape(8.dp))
            .background(c.well)
            .verticalScroll(rememberScrollState())
            .horizontalScroll(rememberScrollState())
            .padding(12.dp),
        style = Pane.type.code,
        color = c.text,
        softWrap = false,
    )
}
