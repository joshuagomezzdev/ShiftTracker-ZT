package com.joshuagomez.shifttracker.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Paleta exacta del diseño HTML
val HtmlNavy = Color(0xFF0B1F44)
val HtmlNavy2 = Color(0xFF16367A)
val HtmlBlue = Color(0xFF2F5BFF)
val HtmlSoft = Color(0xFFE8EDFF)
val HtmlBg = Color(0xFFEEF1F7)
val HtmlInk = Color(0xFF0E1A33)
val HtmlMute = Color(0xFF667391)
val HtmlLine = Color(0xFFDFE4EE)
val HtmlOk = Color(0xFF0E9F6E)
val HtmlOkBg = Color(0xFFE0F5EC)
val HtmlErr = Color(0xFFE0434B)
val HtmlErrBg = Color(0xFFFDEAEB)
val HtmlWarn = Color(0xFFA96A08)
val HtmlWarnBg = Color(0xFFFDF1D6)
val HtmlAmberBorder = Color(0xFFE8A317)

private val HtmlLightColorScheme = lightColorScheme(
    primary = HtmlBlue,
    onPrimary = Color.White,
    primaryContainer = HtmlSoft,
    onPrimaryContainer = HtmlNavy,
    secondary = HtmlNavy,
    onSecondary = Color.White,
    background = HtmlBg,
    onBackground = HtmlInk,
    surface = Color.White,
    onSurface = HtmlInk,
    surfaceVariant = Color(0xFFE1E6F1),
    onSurfaceVariant = HtmlMute,
    outline = HtmlLine,
    error = HtmlErr,
    onError = Color.White
)

private val HtmlDarkColorScheme = darkColorScheme(
    primary = HtmlBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF1A2E5A),
    onPrimaryContainer = Color.White,
    secondary = Color(0xFF93C5FD),
    onSecondary = HtmlNavy,
    background = Color(0xFF091326),
    onBackground = Color.White,
    surface = Color(0xFF10203F),
    onSurface = Color.White,
    surfaceVariant = Color(0xFF192D54),
    onSurfaceVariant = Color(0xFF9AA8C7),
    outline = Color(0xFF283F6E),
    error = HtmlErr,
    onError = Color.White
)

@Composable
fun ShiftTrackerTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) HtmlDarkColorScheme else HtmlLightColorScheme,
        typography = Typography(),
        content = content
    )
}
