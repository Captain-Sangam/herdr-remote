package dev.herdrremote.ui.theme

import android.provider.Settings
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DrawerState
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.herdrremote.R
import kotlinx.coroutines.delay

/*
 * The Ink building blocks (docs/design.md, design/ink.html). Screens compose these. Icons are the
 * vector drawables res/drawable/ic_ink_*.xml, made from the prototype's SVG paths.
 */

/** An Ink icon in [tint]. It is decorative: the control around it carries the label. */
@Composable
fun InkIcon(
    @DrawableRes id: Int,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current,
    size: Dp = 20.dp,
) = Icon(painterResource(id), null, modifier.size(size), tint)

/** The icon of an hc agent state. An unknown state is idle. */
@DrawableRes
fun stateIcon(state: String): Int =
    when (state) {
        "blocked" -> R.drawable.ic_ink_blocked
        "error" -> R.drawable.ic_ink_error
        "working" -> R.drawable.ic_ink_working
        "done" -> R.drawable.ic_ink_done
        else -> R.drawable.ic_ink_idle
    }

/** The word for a state (design/ink.html, stateNames). */
fun stateName(state: String): String =
    when (state) {
        "blocked" -> "Waiting"
        "error" -> "Error"
        "working" -> "Working"
        "done" -> "Done"
        else -> "Idle"
    }

/**
 * The icon of a state in the colour of the state. Working turns, as the [Spinner], unless
 * animations are off.
 */
@Composable
fun StateIcon(state: String, size: Dp = 15.dp, modifier: Modifier = Modifier) {
    val tint = Ink.colors.statusIcon(state)
    if (state == "working") Spinner(modifier, size, tint)
    else InkIcon(stateIcon(state), modifier, tint, size)
}

/** A state as Ink draws it: its icon and its word, in the colour and weight of the state. */
@Composable
fun StatePill(state: String, modifier: Modifier = Modifier, small: Boolean = false) {
    val c = Ink.colors
    Row(
        modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StateIcon(state, if (small) 14.dp else 15.dp)
        Text(
            stateName(state),
            style = Ink.type.caption.copy(fontWeight = statusWeight(state)),
            color = c.status(state),
            maxLines = 1,
        )
    }
}

/** A round 48 dp key with one icon, for a header, a row or a field. */
@Composable
fun InkKey(
    @DrawableRes icon: Int,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current,
    enabled: Boolean = true,
    selected: Boolean? = null,
) {
    Box(
        modifier
            .size(Ink.space.touch)
            .clip(CircleShape)
            .alpha(if (enabled) 1f else 0.45f)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics {
                contentDescription = label
                if (selected != null) stateDescription = if (selected) "On" else "Off"
            },
        contentAlignment = Alignment.Center,
    ) {
        InkIcon(icon, tint = tint, size = 22.dp)
    }
}

/** What the header says about the link to the Mac when a screen has no subtitle. */
enum class Hub {
    Connected,
    Offline,
    Connecting,
}

/**
 * The top of a screen: a back key (detail screens) or a menu key (Home), the title, the subtitle or
 * the [hub] line, and trailing keys.
 */
@Composable
fun InkHeader(
    title: String,
    onBack: (() -> Unit)? = null,
    onMenu: (() -> Unit)? = null,
    subtitle: String? = null,
    hub: Hub? = null,
    backEnabled: Boolean = true,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    val c = Ink.colors
    val detail = onBack != null
    Row(
        Modifier.fillMaxWidth()
            .heightIn(min = if (detail) 64.dp else 76.dp)
            .padding(
                start = if (detail || onMenu != null) 4.dp else 20.dp,
                end = 6.dp,
                top = if (detail) 4.dp else 8.dp,
                bottom = if (detail) 8.dp else 12.dp,
            ),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null)
            InkKey(R.drawable.ic_ink_back, "Back", onBack, tint = c.text, enabled = backEnabled)
        else if (onMenu != null) InkKey(R.drawable.ic_ink_menu, "Open menu", onMenu, tint = c.text)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                title,
                style = if (detail) Ink.type.head else Ink.type.display,
                color = c.text,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle != null)
                Text(
                    subtitle,
                    style = Ink.type.caption,
                    color = c.muted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            else if (hub != null) HubLine(hub)
        }
        trailing()
    }
}

/** "Hub connected" with a blue dot; "Hub · Offline" with a ring; "Hub · Connecting". */
@Composable
fun HubLine(hub: Hub) {
    val c = Ink.colors
    Row(
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(8.dp)
                .clip(CircleShape)
                .then(
                    if (hub == Hub.Offline) Modifier.border(1.5.dp, c.muted, CircleShape)
                    else Modifier.background(c.blue)
                )
        )
        Text(
            when (hub) {
                Hub.Connected -> "Hub connected"
                Hub.Offline -> "Hub · Offline"
                Hub.Connecting -> "Hub · Connecting"
            },
            style = Ink.type.caption,
            color = c.muted,
        )
    }
}

/** A section title with a count. [accent] marks requests: a blue title and a pale count. */
@Composable
fun SectionHeading(
    title: String,
    count: Int? = null,
    modifier: Modifier = Modifier,
    accent: Boolean = false,
) {
    val c = Ink.colors
    Row(
        modifier.fillMaxWidth().heightIn(min = 32.dp).padding(top = 12.dp, bottom = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = Ink.type.title, color = if (accent) c.blue else c.text)
        if (count != null)
            Text(
                "$count",
                if (accent && count > 0)
                    Modifier.clip(RoundedCornerShape(7.dp))
                        .background(c.pale)
                        .padding(horizontal = 7.dp, vertical = 1.dp)
                else Modifier,
                style =
                    Ink.type.caption.copy(
                        fontWeight =
                            if (accent && count > 0) FontWeight.SemiBold else FontWeight.Medium
                    ),
                color = if (accent && count > 0) c.blue else c.muted,
            )
    }
}

/** A rounded group of rows on the surface colour. Light mode draws its edge, white on white. */
@Composable
fun InkGroup(
    modifier: Modifier = Modifier,
    padding: Dp = Ink.space.pad,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = Ink.colors
    Column(
        modifier
            .fillMaxWidth()
            .clip(InkShape)
            .background(c.surface)
            .then(if (c.isDark) Modifier else Modifier.border(Ink.space.line, c.line, InkShape))
            .padding(horizontal = padding),
        content = content,
    )
}

/** The 1 dp rule between two rows of a group. */
@Composable
fun InkDivider(modifier: Modifier = Modifier, inset: Dp = 0.dp) =
    Box(
        modifier
            .fillMaxWidth()
            .padding(start = inset)
            .height(Ink.space.line)
            .background(Ink.colors.line)
    )

/** The chevron at the end of a row that opens a screen. */
@Composable
fun Chevron() =
    InkIcon(
        R.drawable.ic_ink_right,
        Modifier.alpha(0.75f).clearAndSetSemantics {},
        tint = Ink.colors.muted,
        size = 18.dp,
    )

/**
 * A row in a group: an optional leading slot, the name, a meta line and a sub line, and a trailing
 * slot (a chevron by default). [suffix] follows the name in small muted text (the app).
 */
@Composable
fun InkRow(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    meta: CharSequence? = null,
    metaContent: (@Composable () -> Unit)? = null,
    sub: String? = null,
    suffix: String? = null,
    minHeight: Dp = 72.dp,
    titleWeight: FontWeight = FontWeight.SemiBold,
    leading: (@Composable () -> Unit)? = null,
    trailing: @Composable RowScope.() -> Unit = { Chevron() },
) {
    val c = Ink.colors
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = minHeight)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leading?.invoke()
        Column(Modifier.weight(1f)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                Text(
                    title,
                    Modifier.weight(1f, fill = false),
                    style = Ink.type.title.copy(fontWeight = titleWeight),
                    color = c.text,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (suffix != null)
                    Text(
                        suffix,
                        Modifier.padding(bottom = 1.dp),
                        style = Ink.type.caption,
                        color = c.muted,
                        maxLines = 1,
                    )
            }
            if (metaContent != null) Box(Modifier.padding(top = 3.dp)) { metaContent() }
            if (meta != null)
                Text(
                    if (meta is AnnotatedString) meta else AnnotatedString(meta.toString()),
                    Modifier.padding(top = 3.dp),
                    style = Ink.type.caption,
                    color = c.muted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            if (sub != null)
                Text(
                    sub,
                    Modifier.padding(top = 3.dp),
                    style = Ink.type.caption,
                    color = c.muted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
        }
        trailing()
    }
}

/** A 40 dp slot at the start of a row. A request slot is blue on pale. */
@Composable
fun Slot(@DrawableRes icon: Int, request: Boolean = false) {
    val c = Ink.colors
    Box(
        Modifier.size(40.dp)
            .then(
                if (request) Modifier.clip(RoundedCornerShape(12.dp)).background(c.pale)
                else Modifier
            ),
        contentAlignment = Alignment.Center,
    ) {
        InkIcon(icon, tint = if (request) c.blue else c.accent, size = 21.dp)
    }
}

/** A folder slot: tinted inside, drawn in the accent colour. */
@Composable
fun FolderSlot(fill: Color = Ink.colors.tint, edge: Color = Ink.colors.accent, size: Dp = 24.dp) {
    Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
        InkIcon(R.drawable.ic_ink_folder_fill, tint = fill, size = size)
        InkIcon(R.drawable.ic_ink_folder, tint = edge, size = size)
    }
}

/** The segmented control: the selected segment is a raised card in the well. */
@Composable
fun Segmented(
    items: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val c = Ink.colors
    Row(
        modifier
            .fillMaxWidth()
            .padding(horizontal = Ink.space.pad, vertical = 4.dp)
            .clip(InkShape)
            .background(c.well)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        items.forEachIndexed { i, label ->
            val on = i == selected
            Box(
                Modifier.weight(1f)
                    .heightIn(min = Ink.space.touch)
                    .clip(RoundedCornerShape(Ink.space.radius - 3.dp))
                    .then(
                        if (on)
                            Modifier.background(c.surface)
                                .then(
                                    if (c.isDark) Modifier
                                    else
                                        Modifier.border(
                                            Ink.space.line,
                                            c.line,
                                            RoundedCornerShape(Ink.space.radius - 3.dp),
                                        )
                                )
                        else Modifier
                    )
                    .selectable(
                        selected = on,
                        enabled = enabled,
                        role = Role.Tab,
                        onClick = { onSelect(i) },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    style =
                        Ink.type.label.copy(
                            fontWeight = if (on) FontWeight.SemiBold else FontWeight.Medium
                        ),
                    color = if (on) c.accent else c.muted,
                    maxLines = 1,
                )
            }
        }
    }
}

/** One destination of the bottom bar or the drawer. */
data class Destination(val label: String, @DrawableRes val icon: Int)

/** The bottom bar: the four roots. [badges] maps an item to a count (blocked agents). */
@Composable
fun BottomBar(
    items: List<Destination>,
    selected: Int,
    onSelect: (Int) -> Unit,
    badges: Map<Int, Int> = emptyMap(),
) {
    val c = Ink.colors
    Column(Modifier.fillMaxWidth().background(c.bg)) {
        InkDivider()
        Row(Modifier.fillMaxWidth().padding(start = 5.dp, end = 5.dp, top = 6.dp, bottom = 2.dp)) {
            items.forEachIndexed { i, d ->
                val on = i == selected
                val n = badges[i] ?: 0
                val color = if (on) c.blue else c.muted
                Column(
                    Modifier.weight(1f)
                        .heightIn(min = 56.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .selectable(selected = on, role = Role.Tab, onClick = { onSelect(i) })
                        .semantics(mergeDescendants = true) {
                            if (n > 0) stateDescription = "$n waiting"
                        }
                        .padding(vertical = 3.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(Modifier.size(57.dp, 31.dp), contentAlignment = Alignment.Center) {
                        InkIcon(d.icon, tint = color, size = 22.dp)
                        if (n > 0)
                            Text(
                                "$n",
                                Modifier.align(Alignment.TopEnd)
                                    .offset(x = (-6).dp)
                                    .sizeIn(minWidth = 18.dp)
                                    .clip(CircleShape)
                                    .background(c.blue)
                                    .padding(horizontal = 4.dp)
                                    .clearAndSetSemantics {},
                                style = Ink.type.caption.copy(fontWeight = FontWeight.Bold),
                                color = c.bg,
                                textAlign = TextAlign.Center,
                            )
                    }
                    Text(
                        d.label,
                        style =
                            Ink.type.caption.copy(
                                fontWeight = if (on) FontWeight.SemiBold else FontWeight.Medium
                            ),
                        color = color,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/**
 * The drawer over [content]. It opens only from the menu key, and a swipe or a tap on the scrim
 * closes it. [current] is the index of the destination that shows, or -1.
 */
@Composable
fun InkDrawer(
    state: DrawerState,
    items: List<Destination>,
    current: Int,
    onPick: (Int) -> Unit,
    onClose: () -> Unit,
    content: @Composable () -> Unit,
) {
    val c = Ink.colors
    ModalNavigationDrawer(
        drawerState = state,
        gesturesEnabled = state.isOpen,
        scrimColor = Color(0x610D1522),
        drawerContent = {
            ModalDrawerSheet(
                drawerState = state,
                modifier = Modifier.widthIn(max = 322.dp),
                drawerShape = RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp),
                drawerContainerColor = c.bg,
                drawerContentColor = c.text,
            ) {
                Column(
                    Modifier.verticalScroll(rememberScrollState())
                        .padding(start = 12.dp, end = 12.dp, top = 24.dp, bottom = 16.dp)
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(start = 16.dp, bottom = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "Herdr Remote",
                            Modifier.weight(1f),
                            style = Ink.type.head,
                            color = c.text,
                        )
                        InkKey(R.drawable.ic_ink_close, "Close menu", onClose, tint = c.text)
                    }
                    items.forEachIndexed { i, d ->
                        NavigationDrawerItem(
                            label = { Text(d.label, style = Ink.type.body) },
                            icon = { InkIcon(d.icon) },
                            selected = i == current,
                            onClick = { onPick(i) },
                            modifier = Modifier.heightIn(min = 55.dp),
                            shape = RoundedCornerShape(28.dp),
                            colors =
                                NavigationDrawerItemDefaults.colors(
                                    selectedContainerColor = c.tint,
                                    unselectedContainerColor = Color.Transparent,
                                    selectedIconColor = c.accent,
                                    unselectedIconColor = c.text,
                                    selectedTextColor = c.accent,
                                    unselectedTextColor = c.text,
                                ),
                        )
                    }
                }
            }
        },
        content = content,
    )
}

/** A filled (primary) or outlined (secondary) button, 48 dp high, with an optional icon. */
@Composable
fun InkButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    enabled: Boolean = true,
    @DrawableRes icon: Int? = null,
    @DrawableRes trailingIcon: Int? = null,
    bold: Boolean = false,
) {
    val c = Ink.colors
    val fg = if (primary) c.onAccent else c.text
    Row(
        modifier
            .heightIn(min = Ink.space.touch)
            .alpha(if (enabled) 1f else 0.45f)
            .clip(InkShape)
            .then(
                if (primary) Modifier.background(c.accent)
                else Modifier.border(Ink.space.line, c.line, InkShape)
            )
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = Ink.space.pad, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) InkIcon(icon, tint = fg, size = 18.dp)
        Text(
            label,
            style =
                Ink.type.label.copy(
                    fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold
                ),
            color = fg,
            textAlign = TextAlign.Center,
        )
        if (trailingIcon != null) InkIcon(trailingIcon, tint = fg, size = 18.dp)
    }
}

/** The search box: a rounded field with the search icon. */
@Composable
fun SearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    val c = Ink.colors
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = Ink.space.touch)
            .clip(InkShape)
            .background(c.surface)
            .border(Ink.space.line, c.line, InkShape)
            .padding(horizontal = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        InkIcon(R.drawable.ic_ink_search, tint = c.muted)
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.weight(1f).semantics { contentDescription = placeholder },
            textStyle = Ink.type.body.copy(color = c.text),
            cursorBrush = SolidColor(c.accent),
            singleLine = true,
            decorationBox = { field ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty())
                        Text(
                            placeholder,
                            style = Ink.type.body,
                            color = c.muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    field()
                }
            },
        )
        if (value.isNotEmpty())
            InkKey(R.drawable.ic_ink_close, "Clear search", { onValueChange("") }, tint = c.muted)
    }
}

/** A fold heading: an icon, the label, a count and a chevron. A tap opens or closes the fold. */
@Composable
fun FoldHeading(
    label: String,
    count: Int,
    open: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    state: String? = null,
    color: Color = Ink.colors.text,
) {
    val c = Ink.colors
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = Ink.space.touch)
            .clickable(role = Role.Button, onClick = onToggle)
            .bottomRule(c.line)
            .semantics(mergeDescendants = true) {
                stateDescription = if (open) "Expanded" else "Collapsed"
            },
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (state != null) StateIcon(state, 18.dp)
        Text(label, style = Ink.type.label.copy(fontWeight = FontWeight.SemiBold), color = color)
        Spacer(Modifier.weight(1f))
        Text("$count", style = Ink.type.caption, color = c.muted)
        InkIcon(
            if (open) R.drawable.ic_ink_up else R.drawable.ic_ink_down,
            tint = c.muted,
            size = 16.dp,
        )
    }
}

/**
 * A bottom sheet with rounded top corners that fits its content and scrolls. While [locked], a
 * swipe, Back or a tap on the scrim does not close it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InkSheet(onDismiss: () -> Unit, locked: Boolean = false, content: @Composable () -> Unit) {
    val lock by rememberUpdatedState(locked)
    ModalBottomSheet(
        onDismissRequest = { if (!lock) onDismiss() },
        sheetState =
            rememberModalBottomSheetState(
                skipPartiallyExpanded = true,
                confirmValueChange = { it != SheetValue.Hidden || !lock },
            ),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        containerColor = Ink.colors.surface,
        scrimColor = Color(0x610D1522),
        tonalElevation = 0.dp,
        dragHandle = null,
    ) {
        Column(
            Modifier.verticalScroll(rememberScrollState())
                .padding(start = 18.dp, end = 10.dp, top = 8.dp, bottom = 22.dp)
        ) {
            content()
        }
    }
}

/**
 * The message composer: the "/" key (when the agent has skills), the field and the send key. The
 * count shows near the limit.
 */
@Composable
fun Composer(
    value: String,
    onValueChange: (String) -> Unit,
    onSend: () -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    maxLength: Int = 4000,
    onSkills: (() -> Unit)? = null,
) {
    val c = Ink.colors
    var field by remember { mutableStateOf(TextFieldValue(value)) }
    var focused by remember { mutableStateOf(false) }
    val focus = remember { FocusRequester() }
    // A value set from outside (a skill, the clear after a send) puts the cursor at its end.
    if (field.text != value) field = TextFieldValue(value, TextRange(value.length))
    val slash = onSkills != null && value.isEmpty()
    Row(
        modifier
            .fillMaxWidth()
            .padding(start = Ink.space.pad, end = Ink.space.pad, top = 10.dp, bottom = 4.dp)
            .clip(InkShape)
            .background(c.well)
            .then(if (focused) Modifier.border(Ink.space.line, c.blue, InkShape) else Modifier)
            .padding(start = if (slash) 0.dp else Ink.space.pad),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (slash)
            Box(
                Modifier.size(Ink.space.touch)
                    .clickable(
                        enabled = enabled,
                        role = Role.Button,
                        onClickLabel = "Choose a skill",
                    ) {
                        onSkills?.invoke()
                        focus.requestFocus() // and the keyboard opens, to filter the list
                    }
                    .semantics { contentDescription = "Choose a skill" },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "/",
                    Modifier.size(21.dp)
                        .border(1.5.dp, c.blue, RoundedCornerShape(6.dp))
                        .clearAndSetSemantics {},
                    style = Ink.type.label.copy(fontWeight = FontWeight.SemiBold),
                    color = c.blue,
                    textAlign = TextAlign.Center,
                )
            }
        BasicTextField(
            value = field,
            onValueChange = {
                val t = it.text.take(maxLength)
                field = if (t == it.text) it else TextFieldValue(t, TextRange(t.length))
                onValueChange(t)
            },
            modifier =
                Modifier.weight(1f)
                    .focusRequester(focus)
                    .onFocusChanged { focused = it.isFocused }
                    .semantics { contentDescription = placeholder },
            enabled = enabled,
            textStyle = Ink.type.body.copy(color = c.text),
            cursorBrush = SolidColor(c.accent),
            maxLines = 5,
            decorationBox = { inner ->
                Box(
                    Modifier.heightIn(min = 50.dp).padding(vertical = 13.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (value.isEmpty()) Text(placeholder, style = Ink.type.body, color = c.muted)
                    inner()
                }
            },
        )
        if (value.length > maxLength * 9 / 10)
            Text("${value.length}/$maxLength", style = Ink.type.caption, color = c.muted)
        val can = enabled && value.isNotBlank()
        Box(
            Modifier.size(Ink.space.touch)
                .clickable(enabled = can, role = Role.Button, onClick = onSend)
                .semantics { contentDescription = "Send message" },
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier.size(33.dp)
                    .clip(CircleShape)
                    .then(if (can) Modifier.background(c.accent) else Modifier),
                contentAlignment = Alignment.Center,
            ) {
                InkIcon(
                    R.drawable.ic_ink_send,
                    tint = if (can) c.onAccent else c.muted,
                    size = 21.dp,
                )
            }
        }
    }
}

/**
 * The link to the Mac when the stream is down. Connecting (before the first data): the endpoint
 * [log] with a cursor, and no Cancel, since the repository keeps trying. Offline: "Hub not
 * connected", the age of the data and Retry. [compact] is one line, for the agent screen.
 */
@Composable
fun ConnectionBanner(
    connecting: Boolean,
    modifier: Modifier = Modifier,
    age: String? = null,
    log: List<String> = emptyList(),
    error: String? = null,
    onRetry: (() -> Unit)? = null,
    compact: Boolean = false,
) {
    val c = Ink.colors
    val card =
        modifier
            .fillMaxWidth()
            .clip(InkShape)
            .background(c.surface)
            .border(Ink.space.line, c.line, InkShape)
            .semantics(mergeDescendants = false) { liveRegion = LiveRegionMode.Polite }
    if (connecting) {
        Column(
            card.padding(horizontal = Ink.space.pad, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("Connecting to your hub", style = Ink.type.title, color = c.text)
            Column(Modifier.fillMaxWidth()) {
                Text("$ herdr-remote connect", style = Ink.type.codeSmall, color = c.text)
                log.forEach { Text(it, style = Ink.type.codeSmall, color = c.text) }
                if (error != null)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        InkIcon(R.drawable.ic_ink_error, tint = c.danger, size = 14.dp)
                        Text(
                            error,
                            style = Ink.type.codeSmall.copy(fontWeight = FontWeight.Bold),
                            color = c.danger,
                        )
                    }
                Cursor()
            }
        }
        return
    }
    val retry =
        @Composable {
            if (onRetry != null)
                InkButton("Retry", onRetry, Modifier.widthIn(min = 84.dp), primary = true)
        }
    if (compact) {
        Row(
            card.padding(start = 14.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            InkIcon(R.drawable.ic_ink_server, tint = c.blue)
            Column(Modifier.weight(1f)) {
                Text(
                    "Hub not connected",
                    style = Ink.type.label.copy(fontWeight = FontWeight.SemiBold),
                    color = c.text,
                )
                if (age != null) Text(age, style = Ink.type.caption, color = c.muted)
            }
            retry()
        }
        return
    }
    Column(card.padding(Ink.space.pad)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            InkIcon(R.drawable.ic_ink_server, tint = c.blue, size = 22.dp)
            Text("Hub not connected", style = Ink.type.title, color = c.text)
        }
        Text(
            "Check that your hub is running and reachable over Wi-Fi or Tailscale.",
            Modifier.padding(top = 10.dp, bottom = 14.dp),
            style = Ink.type.label.copy(fontWeight = FontWeight.Normal),
            color = c.text,
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(age.orEmpty(), Modifier.weight(1f), style = Ink.type.caption, color = c.muted)
            retry()
        }
    }
}

/** The connect log's blue block cursor. It blinks unless animations are off. */
@Composable
private fun Cursor() {
    var on by remember { mutableStateOf(true) }
    if (!animationsOff())
        LaunchedEffect(Unit) {
            while (true) {
                delay(530)
                on = !on
            }
        }
    Box(
        Modifier.padding(top = 2.dp)
            .width(7.dp)
            .height(14.dp)
            .alpha(if (on) 1f else 0.2f)
            .background(Ink.colors.blue)
    )
}

/** A text field with its label above: rounded, on the surface colour. */
@Composable
fun InkField(
    label: String?,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    singleLine: Boolean = true,
    minLines: Int = 1,
    hint: String? = null,
    enabled: Boolean = true,
) {
    val c = Ink.colors
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (label != null)
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(
                    label,
                    style = Ink.type.label.copy(fontWeight = FontWeight.SemiBold),
                    color = c.text,
                )
                if (hint != null) Text(hint, style = Ink.type.label, color = c.muted)
            }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier =
                Modifier.fillMaxWidth()
                    .heightIn(min = Ink.space.touch)
                    .clip(InkShape)
                    .background(c.surface)
                    .border(Ink.space.line, c.muted.copy(alpha = 0.45f), InkShape)
                    .padding(horizontal = 12.dp, vertical = 12.dp)
                    .semantics { if (label != null) contentDescription = label },
            enabled = enabled,
            textStyle = Ink.type.body.copy(color = c.text),
            cursorBrush = SolidColor(c.accent),
            singleLine = singleLine,
            minLines = minLines,
            decorationBox = { field ->
                Box {
                    if (value.isEmpty()) Text(placeholder, style = Ink.type.body, color = c.muted)
                    field()
                }
            },
        )
    }
}

/** A choice in a group: an optional icon, the label and detail, and a radio mark at the end. */
@Composable
fun ChoiceRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    detail: String? = null,
    @DrawableRes icon: Int? = null,
    enabled: Boolean = true,
) {
    val c = Ink.colors
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
            .selectable(
                selected = selected,
                enabled = enabled,
                role = Role.RadioButton,
                onClick = onClick,
            )
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) InkIcon(icon, tint = if (selected) c.accent else c.muted)
        Column(Modifier.weight(1f)) {
            Text(
                label,
                style =
                    Ink.type.body.copy(
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                    ),
                color = c.text,
            )
            if (detail != null)
                Text(
                    detail,
                    style = Ink.type.caption,
                    color = c.muted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
        }
        Box(
            Modifier.size(20.dp)
                .clip(CircleShape)
                .border(1.8.dp, if (selected) c.accent else c.muted, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) Box(Modifier.size(10.dp).clip(CircleShape).background(c.accent))
        }
    }
}

/**
 * The Ink switch: a pill that fills with the accent colour when on. It draws only; the row toggles.
 */
@Composable
fun InkSwitch(checked: Boolean, modifier: Modifier = Modifier) {
    val c = Ink.colors
    Box(
        modifier
            .size(46.dp, 28.dp)
            .clip(CircleShape)
            .background(if (checked) c.accent else c.muted)
            .padding(3.dp),
        contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        Box(Modifier.size(22.dp).clip(CircleShape).background(c.bg))
    }
}

/**
 * The working icon, turning. The angle is read only when the icon draws, so a turn redraws the icon
 * and recomposes nothing. It stands still, with no animation at all, when animations are off.
 */
@Composable
fun Spinner(modifier: Modifier = Modifier, size: Dp = 16.dp, tint: Color = Ink.colors.blue) {
    if (animationsOff()) {
        InkIcon(R.drawable.ic_ink_working, modifier, tint = tint, size = size)
        return
    }
    val angle =
        rememberInfiniteTransition(label = "spinner")
            .animateFloat(
                0f,
                360f,
                infiniteRepeatable(tween(900, easing = LinearEasing)),
                label = "spinner angle",
            )
    InkIcon(
        R.drawable.ic_ink_working,
        modifier.graphicsLayer { rotationZ = angle.value },
        tint = tint,
        size = size,
    )
}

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

/** What a [InkNote] reports. */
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
fun InkNote(text: String, kind: NoteKind, modifier: Modifier = Modifier) {
    val c = Ink.colors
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
                Ink.type.label.copy(
                    fontWeight = if (kind == NoteKind.Error) FontWeight.Bold else FontWeight.Normal
                ),
            color = c.text,
        )
    }
}

/**
 * A command, a diff or prompt text, exactly as the agent shows it: mono, no wrapping. It scrolls
 * sideways only; the card or sheet around it scrolls up and down.
 */
@Composable
fun CodeBlock(text: String, modifier: Modifier = Modifier) {
    val c = Ink.colors
    Text(
        text,
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(c.well)
            .horizontalScroll(rememberScrollState())
            .padding(12.dp),
        style = Ink.type.code,
        color = c.text,
        softWrap = false,
    )
}

/** One choice of a [SelectField]: its label and an optional second line. */
data class SelectOption(val label: String, val detail: String? = null)

/**
 * A drop-down field (design/ink.html, the Create select): the chosen option, or the [placeholder],
 * with a chevron. A tap opens the options under it.
 */
@Composable
fun SelectField(
    options: List<SelectOption>,
    selected: Int,
    onPick: (Int) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    label: String? = null,
    enabled: Boolean = true,
) {
    val c = Ink.colors
    var open by remember { mutableStateOf(false) }
    var width by remember { mutableIntStateOf(0) }
    val chosen = options.getOrNull(selected)
    Box(modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth()
                .heightIn(min = Ink.space.touch)
                .onSizeChanged { width = it.width }
                .clip(InkShape)
                .background(c.surface)
                .border(Ink.space.line, c.muted.copy(alpha = 0.45f), InkShape)
                .alpha(if (enabled) 1f else 0.45f)
                .clickable(enabled = enabled, role = Role.DropdownList) { open = true }
                .semantics {
                    if (label != null) contentDescription = label
                    stateDescription = chosen?.label ?: placeholder
                }
                .padding(start = 12.dp, end = 13.dp, top = 9.dp, bottom = 9.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    chosen?.label ?: placeholder,
                    style = Ink.type.body,
                    color = if (chosen == null) c.muted else c.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                chosen?.detail?.let {
                    Text(
                        it,
                        style = Ink.type.caption,
                        color = c.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            InkIcon(R.drawable.ic_ink_down, tint = c.muted, size = 18.dp)
        }
        DropdownMenu(
            expanded = open,
            onDismissRequest = { open = false },
            modifier =
                Modifier.width(with(LocalDensity.current) { width.toDp() })
                    .heightIn(max = (LocalConfiguration.current.screenHeightDp / 2).dp),
            shape = InkShape,
            containerColor = c.surface,
            tonalElevation = 0.dp,
            border = BorderStroke(Ink.space.line, c.line),
        ) {
            options.forEachIndexed { i, o ->
                DropdownMenuItem(
                    text = {
                        Column {
                            Text(
                                o.label,
                                style =
                                    Ink.type.body.copy(
                                        fontWeight =
                                            if (i == selected) FontWeight.SemiBold
                                            else FontWeight.Normal
                                    ),
                                color = c.text,
                            )
                            o.detail?.let {
                                Text(it, style = Ink.type.caption, color = c.muted, maxLines = 1)
                            }
                        }
                    },
                    onClick = {
                        open = false
                        onPick(i)
                    },
                    modifier = Modifier.heightIn(min = Ink.space.touch),
                )
            }
        }
    }
}
