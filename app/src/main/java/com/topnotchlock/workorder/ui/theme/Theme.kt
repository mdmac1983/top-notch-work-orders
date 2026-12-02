package com.topnotchlock.workorder.ui.theme

import android.content.Context
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.sp

// ---------------------------------------------------------------------------------------
// Appearance settings (Settings > Appearance). Same options and stored values as v1.5-1.7.
// ---------------------------------------------------------------------------------------

enum class ThemeMode(val label: String) { SYSTEM("System"), LIGHT("Light"), DARK("Dark") }

enum class AccentColor(val label: String, val light: Color, val dark: Color) {
    GOLD("Top Notch Gold", Color(0xFFB8891A), Color(0xFFE0B84A)),
    BLUE("Blue", Color(0xFF007AFF), Color(0xFF0A84FF)),
    INDIGO("Indigo", Color(0xFF5856D6), Color(0xFF5E5CE6)),
    TEAL("Teal", Color(0xFF30B0C7), Color(0xFF40CBE0)),
    GREEN("Green", Color(0xFF34C759), Color(0xFF30D158)),
    ORANGE("Orange", Color(0xFFFF9500), Color(0xFFFF9F0A)),
    PINK("Pink", Color(0xFFFF2D55), Color(0xFFFF375F)),
    GRAPHITE("Graphite", Color(0xFF6E6E73), Color(0xFF98989D))
}

enum class TextSize(val label: String, val scale: Float) {
    SMALL("Small", 0.9f), DEFAULT("Default", 1.0f), LARGE("Large", 1.15f)
}

@Immutable
data class Appearance(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val accent: AccentColor = AccentColor.GOLD,
    val textSize: TextSize = TextSize.DEFAULT,
    /** The slow light sweep across the clipboard background. */
    val ambientMotion: Boolean = true
)

/** Persists [Appearance] in the "appearance" prefs file (shared with v1.5-1.7). */
class AppearanceStore(context: Context) {
    private val prefs = context.getSharedPreferences("appearance", Context.MODE_PRIVATE)

    fun load(): Appearance = Appearance(
        themeMode = enumOr(prefs.getString(KEY_THEME, null), ThemeMode.SYSTEM),
        accent = enumOr(prefs.getString(KEY_ACCENT, null), AccentColor.GOLD),
        textSize = enumOr(prefs.getString(KEY_TEXT_SIZE, null), TextSize.DEFAULT),
        ambientMotion = prefs.getBoolean(KEY_AMBIENT, true)
    )

    fun save(appearance: Appearance) {
        prefs.edit()
            .putString(KEY_THEME, appearance.themeMode.name)
            .putString(KEY_ACCENT, appearance.accent.name)
            .putString(KEY_TEXT_SIZE, appearance.textSize.name)
            .putBoolean(KEY_AMBIENT, appearance.ambientMotion)
            .apply()
    }

    private inline fun <reified T : Enum<T>> enumOr(name: String?, fallback: T): T =
        enumValues<T>().firstOrNull { it.name == name } ?: fallback

    private companion object {
        const val KEY_THEME = "theme"
        const val KEY_ACCENT = "accent"
        const val KEY_TEXT_SIZE = "text_size"
        const val KEY_AMBIENT = "ambient"
    }
}

// ---------------------------------------------------------------------------------------
// Paper-and-clipboard palette
// ---------------------------------------------------------------------------------------

@Immutable
data class OrionColors(
    val isDark: Boolean,
    /** The clipboard board everything sits on. */
    val board: Color,
    val boardShade: Color,
    /** Text drawn directly on the board (screen titles). */
    val onBoard: Color,
    /** A sheet of paper. */
    val paper: Color,
    val paperEdge: Color,
    /** Tinted area on paper: field backgrounds, chips. */
    val fill: Color,
    /** Ink colors on paper. */
    val ink: Color,
    val inkSecondary: Color,
    val inkTertiary: Color,
    /** Ruled lines and form lines. */
    val rule: Color,
    val accent: Color,
    val onAccent: Color,
    /** Highlighter-marker yellow behind fields that need attention. */
    val marker: Color,
    val stampRed: Color,
    val success: Color,
    val warning: Color,
    /** Lock plate of the deadbolt navigation bar. */
    val plate: Color,
    val plateEdge: Color,
    val onPlate: Color,
    /** Metal of the clipboard clip and screws. */
    val metal: Color,
    val metalShade: Color
)

private fun lightColors(accent: Color) = OrionColors(
    isDark = false,
    board = Color(0xFF7B5B3C),
    boardShade = Color(0xFF5F4329),
    onBoard = Color(0xFFFFF4DA),
    paper = Color(0xFFFBF6E9),
    paperEdge = Color(0xFFE6DCC2),
    fill = Color(0xFFF1E9D2),
    ink = Color(0xFF1B2A4A),
    inkSecondary = Color(0xFF55607A),
    inkTertiary = Color(0xFF8A8F9C),
    rule = Color(0xFFC6BB9C),
    accent = accent,
    onAccent = if (accent.luminance() > 0.5f) Color(0xFF1B2A4A) else Color.White,
    marker = Color(0xFFFFE45C),
    stampRed = Color(0xFFB3261E),
    success = Color(0xFF2E7D4F),
    warning = Color(0xFF9A6B00),
    plate = Color(0xFF2A2E36),
    plateEdge = Color(0xFF3D434E),
    onPlate = Color(0xFFB4BBC8),
    metal = Color(0xFFC9CDD3),
    metalShade = Color(0xFF8B9099)
)

private fun darkColors(accent: Color) = OrionColors(
    isDark = true,
    board = Color(0xFF1D1813),
    boardShade = Color(0xFF120E0A),
    onBoard = Color(0xFFF3E9D2),
    paper = Color(0xFF2B2822),
    paperEdge = Color(0xFF3A362E),
    fill = Color(0xFF36322A),
    ink = Color(0xFFF3EBD8),
    inkSecondary = Color(0xFFBDB5A2),
    inkTertiary = Color(0xFF8B8576),
    rule = Color(0xFF4D483D),
    accent = accent,
    onAccent = if (accent.luminance() > 0.5f) Color(0xFF16130F) else Color.White,
    marker = Color(0xFF6B5A12),
    stampRed = Color(0xFFE5645B),
    success = Color(0xFF5FBF86),
    warning = Color(0xFFE0B84A),
    plate = Color(0xFF101216),
    plateEdge = Color(0xFF262A31),
    onPlate = Color(0xFF9199A6),
    metal = Color(0xFF8F949C),
    metalShade = Color(0xFF575B63)
)

val LocalOrionColors = staticCompositionLocalOf { lightColors(AccentColor.GOLD.light) }
val LocalAppearance = staticCompositionLocalOf { Appearance() }

/** Shorthand used across the UI: `Orion.colors.paper`, `Orion.type.title`. */
object Orion {
    val colors: OrionColors
        @Composable @ReadOnlyComposable get() = LocalOrionColors.current
    val type: OrionType get() = OrionType
}

// ---------------------------------------------------------------------------------------
// Typography: serif headings (printed form), typewriter values, small-caps style labels.
// All sizes in sp so they follow the system font scale and the in-app Text size setting.
// ---------------------------------------------------------------------------------------

object OrionType {
    val screenTitle = TextStyle(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 28.sp, lineHeight = 34.sp)
    val sheetTitle = TextStyle(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 19.sp, lineHeight = 24.sp)
    val section = TextStyle(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 15.sp, lineHeight = 20.sp, letterSpacing = 0.6.sp)
    val body = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 15.sp, lineHeight = 21.sp)
    val bodyStrong = body.copy(fontWeight = FontWeight.SemiBold)
    val caption = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 13.sp, lineHeight = 18.sp)
    val label = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = 1.1.sp)
    val typed = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 15.sp, lineHeight = 21.sp)
    val typedLarge = TextStyle(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 30.sp)
    val button = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 15.sp, lineHeight = 20.sp, letterSpacing = 0.4.sp)
    val stamp = TextStyle(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Black, fontSize = 12.sp, lineHeight = 14.sp, letterSpacing = 1.6.sp)
    val nav = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, lineHeight = 14.sp)
}

@Composable
fun TopNotchTheme(appearance: Appearance = Appearance(), content: @Composable () -> Unit) {
    val dark = when (appearance.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val target = if (dark) darkColors(appearance.accent.dark) else lightColors(appearance.accent.light)

    // Cross-fade between light/dark and between accent colors instead of snapping.
    @Composable
    fun fade(color: Color): Color {
        val animated by animateColorAsState(color, tween(350), label = "theme")
        return animated
    }
    val colors = target.copy(
        board = fade(target.board),
        boardShade = fade(target.boardShade),
        onBoard = fade(target.onBoard),
        paper = fade(target.paper),
        paperEdge = fade(target.paperEdge),
        fill = fade(target.fill),
        ink = fade(target.ink),
        inkSecondary = fade(target.inkSecondary),
        rule = fade(target.rule),
        accent = fade(target.accent),
        onAccent = fade(target.onAccent),
        plate = fade(target.plate)
    )

    // Material components we still use (menus, dialogs, snackbars, switches) follow the palette.
    val scheme = if (dark) {
        darkColorScheme(
            primary = colors.accent, onPrimary = colors.onAccent,
            secondary = colors.accent, onSecondary = colors.onAccent,
            background = colors.board, onBackground = colors.onBoard,
            surface = colors.paper, onSurface = colors.ink,
            surfaceVariant = colors.fill, onSurfaceVariant = colors.inkSecondary,
            surfaceContainer = colors.paper, surfaceContainerHigh = colors.paper,
            surfaceContainerHighest = colors.fill, surfaceContainerLow = colors.paper,
            outline = colors.rule, outlineVariant = colors.rule,
            error = colors.stampRed, onError = Color.White,
            inverseSurface = colors.ink, inverseOnSurface = colors.paper
        )
    } else {
        lightColorScheme(
            primary = colors.accent, onPrimary = colors.onAccent,
            secondary = colors.accent, onSecondary = colors.onAccent,
            background = colors.board, onBackground = colors.onBoard,
            surface = colors.paper, onSurface = colors.ink,
            surfaceVariant = colors.fill, onSurfaceVariant = colors.inkSecondary,
            surfaceContainer = colors.paper, surfaceContainerHigh = colors.paper,
            surfaceContainerHighest = colors.fill, surfaceContainerLow = colors.paper,
            outline = colors.rule, outlineVariant = colors.rule,
            error = colors.stampRed, onError = Color.White,
            inverseSurface = colors.ink, inverseOnSurface = colors.paper
        )
    }

    val density = LocalDensity.current
    val scaledDensity = Density(density.density, density.fontScale * appearance.textSize.scale)

    CompositionLocalProvider(
        LocalOrionColors provides colors,
        LocalAppearance provides appearance,
        LocalDensity provides scaledDensity
    ) {
        MaterialTheme(
            colorScheme = scheme,
            typography = Typography(
                bodyLarge = OrionType.body,
                bodyMedium = OrionType.body,
                bodySmall = OrionType.caption,
                titleLarge = OrionType.sheetTitle,
                titleMedium = OrionType.section,
                labelLarge = OrionType.button
            ),
            content = content
        )
    }
}
