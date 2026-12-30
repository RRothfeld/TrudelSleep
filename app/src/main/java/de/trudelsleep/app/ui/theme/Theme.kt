package de.trudelsleep.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import de.trudelsleep.app.data.prefs.ThemeMode

data class TrudelSleepColors(
    val sleepPrimary: Color,
    val sleepOnPrimary: Color,
    val sleepSoft: Color,
    val sleepAccent: Color,
    val awakePrimary: Color,
    val awakeOnPrimary: Color,
    val awakeSoft: Color,
    val awakeAccent: Color,
    val napBar: Color,
    val nightBar: Color,
    val subtleSurface: Color
)

private val DarkTrudelColors = TrudelSleepColors(
    sleepPrimary = Color(0xFF46509A),
    sleepOnPrimary = Color(0xFFFFFFFF),
    sleepSoft = Color(0x297C8AFF),
    sleepAccent = Color(0xFFB7C1FF),
    awakePrimary = Color(0xFFD98A36),
    awakeOnPrimary = Color(0xFF1B1206),
    awakeSoft = Color(0x29F2B366),
    awakeAccent = Color(0xFFF4BE7E),
    napBar = Color(0xFF8093FF),
    nightBar = Color(0xFF4E58A8),
    subtleSurface = Color(0xFF24293C)
)

private val LightTrudelColors = TrudelSleepColors(
    sleepPrimary = Color(0xFF46509A),
    sleepOnPrimary = Color(0xFFFFFFFF),
    sleepSoft = Color(0x1C46509A),
    sleepAccent = Color(0xFF3F4994),
    awakePrimary = Color(0xFFE08A2E),
    awakeOnPrimary = Color(0xFFFFFFFF),
    awakeSoft = Color(0x21E08A2E),
    awakeAccent = Color(0xFFB66412),
    napBar = Color(0xFF6A7BE8),
    nightBar = Color(0xFF3B448A),
    subtleSurface = Color(0xFFEEF0F8)
)

val LocalTrudelColors = staticCompositionLocalOf { DarkTrudelColors }

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF46509A),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF2A3163),
    onPrimaryContainer = Color(0xFFB7C1FF),
    secondary = Color(0xFFD98A36),
    onSecondary = Color(0xFF1B1206),
    secondaryContainer = Color(0xFF3E2E1D),
    onSecondaryContainer = Color(0xFFF4BE7E),
    background = Color(0xFF11131C),
    onBackground = Color(0xFFEDF0FA),
    surface = Color(0xFF1B1E2C),
    onSurface = Color(0xFFEDF0FA),
    surfaceVariant = Color(0xFF24293C),
    onSurfaceVariant = Color(0xFF9BA3BE),
    outline = Color(0xFF343B54),
    outlineVariant = Color(0xFF282E42)
)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF46509A),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE3E6FA),
    onPrimaryContainer = Color(0xFF2E3675),
    secondary = Color(0xFFE08A2E),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFBE9D4),
    onSecondaryContainer = Color(0xFF8C4D0A),
    background = Color(0xFFF6F7FB),
    onBackground = Color(0xFF1A1D29),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1A1D29),
    surfaceVariant = Color(0xFFEEF0F8),
    onSurfaceVariant = Color(0xFF5C647E),
    outline = Color(0xFFD0D5E6),
    outlineVariant = Color(0xFFE3E6F0)
)

@Composable
fun TrudelSleepTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }

    val colorScheme = if (isDark) DarkColorScheme else LightColorScheme
    val trudelColors = if (isDark) DarkTrudelColors else LightTrudelColors

    CompositionLocalProvider(LocalTrudelColors provides trudelColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content
        )
    }
}
