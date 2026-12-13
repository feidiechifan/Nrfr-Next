package com.github.nrfr.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color

val LocalMiuix = staticCompositionLocalOf { false }

@Composable
fun NrfrTheme(miuix: Boolean, content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val scheme = when {
        miuix && dark -> darkColorScheme(
            primary = Color(0xFF83AEFF), background = Color.Black, surface = Color(0xFF1D1D20),
            surfaceVariant = Color(0xFF303035), onSurfaceVariant = Color(0xFFB1B1B8),
            primaryContainer = Color(0xFF17365E), onPrimaryContainer = Color(0xFFDBE9FF))
        miuix -> lightColorScheme(
            primary = Color(0xFF1167E8), background = Color(0xFFF5F5F7), surface = Color.White,
            onSurface = Color(0xFF141416), onBackground = Color(0xFF141416),
            surfaceVariant = Color(0xFFE8E9EC), onSurfaceVariant = Color(0xFF65656C),
            primaryContainer = Color(0xFFEAF2FF), onPrimaryContainer = Color(0xFF1057BB))
        dark -> darkColorScheme(
            primary = Color(0xFF89DCC6), onPrimary = Color(0xFF00382F),
            background = Color(0xFF0E1514), surface = Color(0xFF182321),
            surfaceVariant = Color(0xFF253633), onSurfaceVariant = Color(0xFFC1D0CC),
            primaryContainer = Color(0xFF144F44), onPrimaryContainer = Color(0xFFC1FAE7),
            tertiaryContainer = Color(0xFF41466C), onTertiaryContainer = Color(0xFFE1E1FF))
        else -> lightColorScheme(
            primary = Color(0xFF006B58), background = Color(0xFFF5F9F7), surface = Color.White,
            onSurface = Color(0xFF102521), onBackground = Color(0xFF102521),
            surfaceVariant = Color(0xFFE4EFEB), onSurfaceVariant = Color(0xFF465C56),
            primaryContainer = Color(0xFFAAF1D8), onPrimaryContainer = Color(0xFF043F35),
            tertiaryContainer = Color(0xFFE2E2FF), onTertiaryContainer = Color(0xFF383C72))
    }
    CompositionLocalProvider(LocalMiuix provides miuix) {
        MaterialTheme(colorScheme = scheme, typography = Typography, content = content)
    }
}
