package com.schoolsystem.app.designsystem.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.platform.Font
import androidx.compose.ui.unit.dp

val LocalIsDarkMode = compositionLocalOf { false }

private val CairoFontFamily: FontFamily by lazy {
    val loader = Thread.currentThread().contextClassLoader
    val fonts = listOf(
        "fonts/Cairo-Regular.ttf" to FontWeight.Normal,
        "fonts/Cairo-Medium.ttf" to FontWeight.Medium,
        "fonts/Cairo-SemiBold.ttf" to FontWeight.SemiBold,
        "fonts/Cairo-Bold.ttf" to FontWeight.Bold
    ).filter { (path, _) -> loader.getResource(path) != null }
        .map { (path, weight) -> Font(path, weight = weight) }
    if (fonts.isEmpty()) FontFamily.Default else FontFamily(fonts)
}

val LightSchoolColors = lightColorScheme(
    primary = Color(0xFF1D4ED8),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDBEAFE),
    onPrimaryContainer = Color(0xFF1E3A8A),
    secondary = Color(0xFF059669),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD1FAE5),
    onSecondaryContainer = Color(0xFF064E3B),
    tertiary = Color(0xFF0284C7),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFE0F2FE),
    onTertiaryContainer = Color(0xFF0C4A6E),
    background = Color(0xFFF8FAFC),
    onBackground = Color(0xFF0F172A),
    surface = Color.White,
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFF1F5F9),
    onSurfaceVariant = Color(0xFF475569),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFAFBFD),
    surfaceContainer = Color(0xFFF1F5F9),
    surfaceContainerHigh = Color(0xFFE2E8F0),
    surfaceContainerHighest = Color(0xFFCBD5E1),
    error = Color(0xFFDC2626),
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D),
    outline = Color(0xFF94A3B8),
    outlineVariant = Color(0xFFE2E8F0)
)

val DarkSchoolColors = darkColorScheme(
    primary = Color(0xFF60A5FA),
    onPrimary = Color(0xFF0F172A),
    primaryContainer = Color(0xFF1E3A8A),
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = Color(0xFF34D399),
    onSecondary = Color(0xFF022C22),
    secondaryContainer = Color(0xFF065F46),
    onSecondaryContainer = Color(0xFFD1FAE5),
    tertiary = Color(0xFF38BDF8),
    onTertiary = Color(0xFF082F49),
    tertiaryContainer = Color(0xFF075985),
    onTertiaryContainer = Color(0xFFE0F2FE),
    background = Color(0xFF0B1120),
    onBackground = Color(0xFFF1F5F9),
    surface = Color(0xFF111827),
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF1E293B),
    onSurfaceVariant = Color(0xFFA8B5C9),
    surfaceContainerLowest = Color(0xFF090E1A),
    surfaceContainerLow = Color(0xFF131C2E),
    surfaceContainer = Color(0xFF182235),
    surfaceContainerHigh = Color(0xFF1F2A40),
    surfaceContainerHighest = Color(0xFF28354F),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = Color(0xFFFEE2E2),
    outline = Color(0xFF64748B),
    outlineVariant = Color(0xFF28354F)
)

object SchoolSpacing {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 24.dp
}

private val SchoolShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

private fun TextStyle.withCairo() = copy(fontFamily = CairoFontFamily, lineHeight = lineHeight * 1.15f)

private val CairoTypography: Typography by lazy {
    val base = Typography()
    Typography(
        displayLarge = base.displayLarge.withCairo(),
        displayMedium = base.displayMedium.withCairo(),
        displaySmall = base.displaySmall.withCairo(),
        headlineLarge = base.headlineLarge.withCairo(),
        headlineMedium = base.headlineMedium.withCairo(),
        headlineSmall = base.headlineSmall.withCairo(),
        titleLarge = base.titleLarge.withCairo(),
        titleMedium = base.titleMedium.withCairo(),
        titleSmall = base.titleSmall.withCairo(),
        bodyLarge = base.bodyLarge.withCairo(),
        bodyMedium = base.bodyMedium.withCairo(),
        bodySmall = base.bodySmall.withCairo(),
        labelLarge = base.labelLarge.withCairo(),
        labelMedium = base.labelMedium.withCairo(),
        labelSmall = base.labelSmall.withCairo()
    )
}

@Composable
fun SchoolSystemTheme(
    isDarkMode: Boolean = false,
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalIsDarkMode provides isDarkMode) {
        MaterialTheme(
            colorScheme = if (isDarkMode) DarkSchoolColors else LightSchoolColors,
            typography = CairoTypography,
            shapes = SchoolShapes,
            content = content
        )
    }
}

fun isSystemInDarkTheme(): Boolean {
    return try {
        val os = System.getProperty("os.name").lowercase()
        if (os.contains("win")) {
            val process = Runtime.getRuntime().exec("reg query HKCU\\Software\\Microsoft\\Windows\\CurrentVersion\\Themes\\Personalize /v AppsUseLightTheme")
            val reader = java.io.BufferedReader(java.io.InputStreamReader(process.inputStream))
            var line: String?
            var isLight = true
            while (reader.readLine().also { line = it } != null) {
                if (line?.contains("AppsUseLightTheme") == true) {
                    val parts = line.trim().split(Regex("\\s+"))
                    if (parts.isNotEmpty()) {
                        val valStr = parts.last()
                        val v = if (valStr.startsWith("0x", ignoreCase = true)) {
                            valStr.substring(2).toIntOrNull(16) ?: 1
                        } else {
                            valStr.toIntOrNull() ?: 1
                        }
                        isLight = (v == 1)
                    }
                }
            }
            process.waitFor()
            !isLight
        } else if (os.contains("mac")) {
            val process = Runtime.getRuntime().exec(arrayOf("defaults", "read", "-g", "AppleInterfaceStyle"))
            val reader = java.io.BufferedReader(java.io.InputStreamReader(process.inputStream))
            val output = reader.readLine()?.trim()
            process.waitFor()
            output.equals("Dark", ignoreCase = true)
        } else {
            false
        }
    } catch (_: Exception) {
        false
    }
}
