package dev.herdrremote.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import dev.herdrremote.R

/*
 * The herdr-remote design system: the 19 Ink look (docs/design.md, design/ink.html). Grouped rows
 * with rounded corners, a black, white and blue palette that follows the system mode, the system
 * sans for text and JetBrains Mono for code. Every screen reads its colours, type and spacing from
 * here (Pane.colors, Pane.type, Pane.space). Do not hard-code a colour or a text size in a screen.
 */

/** The colour tokens. The names match design/ink.html. */
@Immutable
data class PaneColors(
    /** The screen background. */
    val bg: Color,
    /** Cards and groups. */
    val surface: Color,
    /** Wells: the segmented control, the composer, code blocks. */
    val well: Color,
    /** A selected or user item. */
    val tint: Color,
    val line: Color,
    val text: Color,
    val muted: Color,
    val accent: Color,
    val onAccent: Color,
    val blue: Color,
    val pale: Color,
    /** An error note, the Stop key, a failed connect: drawn in bold with the error icon. */
    val danger: Color,
    /** A warning and high usage. */
    val warn: Color,
    /** The stale banner's background. */
    val banner: Color,
    val isDark: Boolean,
) {
    /**
     * The colour of an hc agent state's label (design/ink.html, the state rules): waiting (blocked)
     * blue, error and working the text colour, done and idle muted. An unknown state is idle.
     */
    fun status(state: String): Color =
        when (state) {
            "blocked" -> blue
            "working",
            "error" -> text
            else -> muted
        }

    /** The colour of a state's icon: working and done have a blue icon. */
    fun statusIcon(state: String): Color =
        if (state == "working" || state == "done") blue else status(state)

    val idle
        get() = status("idle")

    val working
        get() = status("working")

    val done
        get() = status("done")

    val blocked
        get() = status("blocked")

    val error
        get() = status("error")
}

/** The weight of a state's label: waiting and error are bold. */
fun statusWeight(state: String): FontWeight =
    when (state) {
        "blocked" -> FontWeight.SemiBold
        "error" -> FontWeight.Bold
        else -> FontWeight.Medium
    }

val PaneLight =
    PaneColors(
        bg = Color(0xFFFFFFFF),
        surface = Color(0xFFFFFFFF),
        well = Color(0xFFF3F4F6),
        tint = Color(0xFFE9EDF3),
        line = Color(0xFFDFE2E7),
        text = Color(0xFF08090B),
        muted = Color(0xFF5B606A),
        accent = Color(0xFF090A0C),
        onAccent = Color(0xFFFFFFFF),
        blue = Color(0xFF064FCB),
        pale = Color(0xFFE5EFFF),
        danger = Color(0xFF08090B),
        warn = Color(0xFF064FCB),
        banner = Color(0xFFF3F4F6),
        isDark = false,
    )

val PaneDark =
    PaneColors(
        bg = Color(0xFF000000),
        surface = Color(0xFF121315),
        well = Color(0xFF1D1F23),
        tint = Color(0xFF292C33),
        line = Color(0xFF2E3137),
        text = Color(0xFFFFFFFF),
        muted = Color(0xFFB0B5C0),
        accent = Color(0xFFFFFFFF),
        onAccent = Color(0xFF000000),
        blue = Color(0xFF78B2FF),
        pale = Color(0xFF102D57),
        danger = Color(0xFFFFFFFF),
        warn = Color(0xFF78B2FF),
        banner = Color(0xFF1D1F23),
        isDark = true,
    )

/** JetBrains Mono (SIL OFL 1.1, assets/licenses): code only. Two weights. */
val JetBrainsMono =
    FontFamily(
        Font(R.font.jetbrains_mono_regular, FontWeight.Normal),
        Font(R.font.jetbrains_mono_bold, FontWeight.Bold),
    )

/**
 * The type scale: the system sans for text, JetBrains Mono for code. Sizes from design/ink.html.
 */
@Immutable
data class PaneType(
    /** 32/38: the title of a root screen ("Home"). */
    val display: TextStyle,
    /** 19/24: the title of a detail screen, a sheet's question. */
    val head: TextStyle,
    /** 16/22: row names, section headings. */
    val title: TextStyle,
    /** 15/22: body text, messages, field input. */
    val body: TextStyle,
    /** 14/20: buttons, segments, short labels. */
    val label: TextStyle,
    /** 13/18: meta lines, state labels, hints. */
    val caption: TextStyle,
    /** Mono 13/20: commands, diffs, tool steps, terminal text, the connect log. */
    val code: TextStyle,
    /** Mono 12/18: small code. */
    val codeSmall: TextStyle,
    /** Mono 44/52 bold: the pairing digits. */
    val digits: TextStyle,
)

private fun sans(size: Int, line: Int, weight: FontWeight = FontWeight.Normal, tight: Float = 0f) =
    TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = weight,
        fontSize = size.sp,
        lineHeight = line.sp,
        letterSpacing = tight.em,
    )

// Ligatures off: a command must show exactly as typed ("->" stays two characters).
private fun mono(size: Int, line: Int, bold: Boolean = false) =
    TextStyle(
        fontFamily = JetBrainsMono,
        fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
        fontSize = size.sp,
        lineHeight = line.sp,
        fontFeatureSettings = "calt 0, liga 0",
    )

val PaneTypeScale =
    PaneType(
        display = sans(32, 38, FontWeight.SemiBold, -0.035f),
        head = sans(19, 24, FontWeight.SemiBold, -0.02f),
        title = sans(16, 22, FontWeight.SemiBold, -0.015f),
        body = sans(15, 22),
        label = sans(14, 20, FontWeight.Medium),
        caption = sans(13, 18),
        code = mono(13, 20),
        codeSmall = mono(12, 18),
        digits = mono(44, 52, bold = true),
    )

/** Spacing in dp. */
object PaneSpace {
    val xs = 4.dp
    val s = 8.dp
    val m = 10.dp
    val l = 12.dp
    val xl = 16.dp
    /** The side margin of a screen and the inner margin of a group. */
    val pad = 16.dp
    /** The corner radius of groups, buttons and fields. */
    val radius = 15.dp
    /** The minimum size of anything the user taps. */
    val touch = 48.dp
    /** Every border and rule. */
    val line = 1.dp
}

/** Ink's one corner radius, 15 dp, everywhere. */
val InkShape = RoundedCornerShape(PaneSpace.radius)
val PaneShapes =
    Shapes(
        extraSmall = InkShape,
        small = InkShape,
        medium = InkShape,
        large = InkShape,
        extraLarge = InkShape,
    )

private val LocalPaneColors = staticCompositionLocalOf { PaneDark }

/** Read the tokens in a screen: Pane.colors.blue, Pane.type.body, Pane.space.pad. */
object Pane {
    val colors: PaneColors
        @Composable get() = LocalPaneColors.current

    val type = PaneTypeScale
    val space = PaneSpace

    /** The live view's terminal colours, the same in both modes (assets/xterm/live.html). */
    val terminalBg = Color(0xFF080E18)
    val terminalFg = Color(0xFFE0E6ED)
}

/**
 * Material 3 roles for the tokens, so that stock components (sheet, drawer, check box) also look
 * like Ink.
 */
private fun PaneColors.toMaterial() =
    (if (isDark) darkColorScheme() else lightColorScheme()).copy(
        primary = accent,
        onPrimary = onAccent,
        primaryContainer = tint,
        onPrimaryContainer = text,
        inversePrimary = accent,
        secondary = blue,
        onSecondary = bg,
        secondaryContainer = tint,
        onSecondaryContainer = text,
        tertiary = blue,
        onTertiary = bg,
        tertiaryContainer = pale,
        onTertiaryContainer = blue,
        background = bg,
        onBackground = text,
        surface = bg,
        onSurface = text,
        surfaceVariant = well,
        onSurfaceVariant = muted,
        surfaceTint = bg,
        inverseSurface = text,
        inverseOnSurface = bg,
        error = danger,
        onError = bg,
        errorContainer = well,
        onErrorContainer = danger,
        outline = line,
        outlineVariant = line,
        surfaceBright = surface,
        surfaceDim = bg,
        surfaceContainerLowest = bg,
        surfaceContainerLow = surface,
        surfaceContainer = surface,
        surfaceContainerHigh = surface,
        surfaceContainerHighest = well,
    )

private fun PaneType.toMaterial(): Typography {
    val button = label.copy(fontWeight = FontWeight.SemiBold)
    return Typography(
        displayLarge = digits,
        displayMedium = display,
        displaySmall = display,
        headlineLarge = display,
        headlineMedium = head,
        headlineSmall = head,
        titleLarge = head,
        titleMedium = title,
        titleSmall = title,
        bodyLarge = body,
        bodyMedium = body,
        bodySmall = caption,
        labelLarge = button,
        labelMedium = label,
        labelSmall = caption,
    )
}

/** The app theme. It follows the system light or dark mode. */
@Composable
fun PaneTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val colors = if (dark) PaneDark else PaneLight
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            // Light mode needs dark system bar icons, dark mode light ones.
            WindowCompat.getInsetsController(window, view).run {
                isAppearanceLightStatusBars = !dark
                isAppearanceLightNavigationBars = !dark
            }
        }
    }
    val scheme = remember(colors) { colors.toMaterial() }
    val typography = remember { PaneTypeScale.toMaterial() }
    CompositionLocalProvider(LocalPaneColors provides colors) {
        MaterialTheme(
            colorScheme = scheme,
            typography = typography,
            shapes = PaneShapes,
            content = content,
        )
    }
}
