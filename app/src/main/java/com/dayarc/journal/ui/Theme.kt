package com.dayarc.journal.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.dayarc.journal.R

val Paper = Color(0xFFFAF6EF)
val Ink = Color(0xFF23201B)
val Muted = Color(0xFF6E675C)
val Clay = Color(0xFFB4552D)
val ClayDark = Color(0xFF943E17)
val Sage = Color(0xFF5F7161)
val SageDeep = Color(0xFF46584A)
val Hairline = Color(0xFFE7DECF)
val PosterDark = Color(0xFF14201A)
val BreathDark = PosterDark // one dark token for poster + breathing
val Cream = Color(0xFFF3EDE1)

val Serif = FontFamily(Font(R.font.newsreader, FontWeight.Normal), Font(R.font.newsreader, FontWeight.Medium), Font(R.font.newsreader, FontWeight.SemiBold), Font(R.font.newsreader, FontWeight.Bold))
val Sans = FontFamily(Font(R.font.inter, FontWeight.Normal), Font(R.font.inter, FontWeight.Medium), Font(R.font.inter, FontWeight.SemiBold), Font(R.font.inter, FontWeight.Bold))

enum class ThemeMode { LIGHT, DARK, SUNLIGHT }

private val LightColors = lightColorScheme(
    primary = Clay, onPrimary = Color.White, secondary = Sage, onSecondary = Color.White,
    background = Paper, onBackground = Ink, surface = Color.White, onSurface = Ink,
    surfaceVariant = Color(0xFFF3EDE1), onSurfaceVariant = Muted, outline = Hairline,
    outlineVariant = Hairline, error = ClayDark, onError = Color.White
)
private val DarkColors = darkColorScheme(
    primary = Color(0xFFD97B4F), onPrimary = Color(0xFF2A1408), secondary = Color(0xFF9DB3A2),
    onSecondary = Color(0xFF14201A), background = Color(0xFF171512), onBackground = Color(0xFFEDE6DA),
    surface = Color(0xFF221E19), onSurface = Color(0xFFEDE6DA),
    surfaceVariant = Color(0xFF2C2721), onSurfaceVariant = Color(0xFFB8AE9E), outline = Color(0xFF3A342C),
    outlineVariant = Color(0xFF3A342C)
)
private val SunlightColors = lightColorScheme(
    primary = Color(0xFF8F3A14), onPrimary = Color.White, secondary = Color(0xFF2F4234), onSecondary = Color.White,
    background = Color.White, onBackground = Color.Black, surface = Color.White, onSurface = Color.Black,
    surfaceVariant = Color(0xFFF0F0F0), onSurfaceVariant = Color(0xFF222222), outline = Color(0xFF555555),
    outlineVariant = Color(0xFF888888)
)

val DayarcTypography = Typography(
    displayLarge = TextStyle(fontFamily = Serif, fontWeight = FontWeight.SemiBold, fontSize = 44.sp, lineHeight = 50.sp, fontFeatureSettings = "tnum"),
    displayMedium = TextStyle(fontFamily = Serif, fontWeight = FontWeight.SemiBold, fontSize = 36.sp, lineHeight = 40.sp, fontFeatureSettings = "tnum"),
    headlineLarge = TextStyle(fontFamily = Serif, fontWeight = FontWeight.SemiBold, fontSize = 32.sp, lineHeight = 36.sp, fontFeatureSettings = "tnum"),
    headlineMedium = TextStyle(fontFamily = Serif, fontWeight = FontWeight.SemiBold, fontSize = 24.sp, lineHeight = 32.sp),
    titleLarge = TextStyle(fontFamily = Serif, fontWeight = FontWeight.SemiBold, fontSize = 22.sp, lineHeight = 28.sp),
    titleMedium = TextStyle(fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, lineHeight = 24.sp),
    bodyLarge = TextStyle(fontFamily = Sans, fontSize = 17.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontFamily = Sans, fontSize = 15.sp, lineHeight = 22.sp, fontFeatureSettings = "tnum"),
    labelLarge = TextStyle(fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 20.sp, fontFeatureSettings = "tnum"),
    labelMedium = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Medium, fontSize = 13.sp, lineHeight = 18.sp, fontFeatureSettings = "tnum"),
    labelSmall = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp, fontFeatureSettings = "tnum")
)

@Composable
fun DayarcTheme(mode: ThemeMode, content: @Composable () -> Unit) {
    val colors = when (mode) {
        ThemeMode.LIGHT -> LightColors
        ThemeMode.DARK -> DarkColors
        ThemeMode.SUNLIGHT -> SunlightColors
    }
    MaterialTheme(colorScheme = colors, typography = DayarcTypography, content = content)
}

@Composable
fun defaultThemeMode(): ThemeMode = if (isSystemInDarkTheme()) ThemeMode.DARK else ThemeMode.LIGHT
