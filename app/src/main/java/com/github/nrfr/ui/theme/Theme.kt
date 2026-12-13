package com.github.nrfr.ui.theme

import android.app.Activity
import android.content.SharedPreferences
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.tappableElement
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.github.nrfr.R

val LocalMiuix = staticCompositionLocalOf { false }
val LocalAppearance = staticCompositionLocalOf<Appearance> { error("Missing theme") }
val LocalDark = staticCompositionLocalOf { false }

enum class Display(val label: Int) {
    System(R.string.follow), Light(R.string.light), Dark(R.string.dark), Black(R.string.black)
}

enum class Accent(val label: Int, val light: Color, val dark: Color) {
    Teal(R.string.teal, Color(0xFF006F70), Color(0xFF63DAD6)),
    Ocean(R.string.ocean, Color(0xFF185CB4), Color(0xFF96C3FF)),
    Lavender(R.string.lilac, Color(0xFF6743A3), Color(0xFFCBB2FF)),
    Pink(R.string.sakura, Color(0xFFA82F65), Color(0xFFFFA8CD)),
    Amber(R.string.amber, Color(0xFF905000), Color(0xFFFFBF63)),
    Orange(R.string.orange, Color(0xFFAC4700), Color(0xFFFFAB77)),
    Green(R.string.green, Color(0xFF23743D), Color(0xFF88DB99)),
    Red(R.string.red, Color(0xFFB12636), Color(0xFFFFA1AB)),
    Mono(R.string.mono, Color.Black, Color.White),
    Graphite(R.string.graphite, Color(0xFF464F5F), Color(0xFFBDC8DA))
}

data class Appearance(val display: Display, val accent: Accent, val dynamic: Boolean, val badge: Int,
                      val geometry: Boolean, val pastel: Boolean) {
    fun save(prefs: SharedPreferences) {
        prefs.edit().putString("display", display.name).putString("accent", accent.name)
            .putBoolean("geometry", geometry).putBoolean("pastel", pastel)
            .putInt("badge", badge).putBoolean("dynamic", dynamic).apply()
    }
    companion object {
        fun load(prefs: SharedPreferences) = Appearance(
            Display.entries.find { it.name == prefs.getString("display", null) } ?: Display.System,
            Accent.entries.find { it.name == prefs.getString("accent", null) } ?: Accent.Teal,
            Build.VERSION.SDK_INT >= 31 && prefs.getBoolean("dynamic", false), prefs.getInt("badge", 0),
            prefs.getBoolean("geometry", false), prefs.getBoolean("pastel", false)
        )
    }
}

private fun palette(accent: Accent, dark: Boolean, miuix: Boolean): ColorScheme {
    val primary = if (dark) accent.dark else accent.light
    val ink = if (dark) Color(0xFFE5EDF8) else Color(0xFF10253F)
    val secondary = if (dark) Color(0xFFB0C8E7) else Color(0xFF385574)
    val bg = if (dark) Color(0xFF101922) else Color(0xFFF5F8FC)
    val surface = if (dark) Color(0xFF1A2533) else Color.White
    val muted = if (dark) Color(0xFFB6C4D4) else Color(0xFF52647A)
    val variant = if (miuix) lerp(surface, ink, .08f) else lerp(bg, secondary, .065f)
    val tint = lerp(surface, primary, if (dark) .18f else .11f)
    val contrast = if (dark) Color(0xFF071523) else Color.White
    return (if (dark) darkColorScheme() else lightColorScheme()).copy(
        primary = primary, onPrimary = contrast, primaryContainer = tint, onPrimaryContainer = ink,
        secondary = secondary, onSecondary = contrast, secondaryContainer = variant, onSecondaryContainer = ink,
        tertiary = primary, onTertiary = contrast, tertiaryContainer = lerp(surface, secondary, .15f),
        onTertiaryContainer = ink, background = bg, onBackground = ink, surface = surface,
        onSurface = ink, surfaceVariant = variant, onSurfaceVariant = muted, surfaceTint = primary,
        inverseSurface = ink, inverseOnSurface = bg, inversePrimary = if (dark) accent.light else accent.dark,
        outline = muted, outlineVariant = lerp(surface, muted, .29f)
    )
}

@Composable
fun NrfrTheme(activity: Activity, miuix: Boolean, appearance: Appearance, content: @Composable () -> Unit) {
    val dark = when (appearance.display) {
        Display.System -> isSystemInDarkTheme()
        Display.Light -> false
        else -> true
    }
    val context = LocalContext.current
    val base = if (appearance.dynamic && Build.VERSION.SDK_INT >= 31) {
        if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else palette(appearance.accent, dark, miuix)
    val styled = if (miuix) base.copy(
        surfaceVariant = lerp(base.surface, base.onSurface, .08f),
        background = lerp(base.surface, base.secondary, if (dark) .045f else .055f),
        primaryContainer = lerp(base.surface, base.primary, if (dark) .18f else .13f),
        onPrimaryContainer = base.onSurface
    ) else base
    val scheme = if (appearance.display == Display.Black)
        styled.copy(background = Color.Black, surface = Color(0xFF131416), surfaceVariant = Color(0xFF1C1E21))
    else styled
    val view = LocalView.current
    // Some three-button SystemUI builds keep white glyphs even with LIGHT_NAVIGATION_BARS.
    // Give button navigation a dark backing. Gesture navigation stays edge-to-edge.
    val density = LocalDensity.current
    val buttons = WindowInsets.tappableElement.run {
        getBottom(density) > 0 || getLeft(density, LayoutDirection.Ltr) > 0 ||
            getRight(density, LayoutDirection.Ltr) > 0
    }
    // On API 35 the button tint can follow system night mode independently of app night mode.
    val lightButtonsBar = buttons && Build.VERSION.SDK_INT <= 35 && !isSystemInDarkTheme()
    DisposableEffect(activity, view, dark, scheme.background, buttons, lightButtonsBar) {
        val window = activity.window
        window.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(scheme.background.toArgb()))
        window.navigationBarColor = when {
            !buttons -> android.graphics.Color.TRANSPARENT
            lightButtonsBar -> Color(0xFFF5F8FC).toArgb()
            dark -> scheme.background.toArgb()
            else -> Color(0xFF20344C).toArgb()
        }
        if (Build.VERSION.SDK_INT >= 29) window.isNavigationBarContrastEnforced = false
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = !dark
            isAppearanceLightNavigationBars = if (buttons) lightButtonsBar else !dark
        }
        onDispose { }
    }
    CompositionLocalProvider(LocalAppearance provides appearance, LocalMiuix provides miuix, LocalDark provides dark) {
        MaterialTheme(colorScheme = scheme, typography = Typography, content = content)
    }
}
