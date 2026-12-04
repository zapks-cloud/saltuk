package com.zapks.saltuk.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.zapks.saltuk.R

// ألوان التصميم المعتمد
val Primary = Color(0xFF005C55)
val PrimaryContainer = Color(0xFF0F766E)
val OnPrimaryContainer = Color(0xFFA3FAEF)
val PrimaryFixed = Color(0xFF9CF2E8)
val SecondaryContainer = Color(0xFFBDECE2)
val Surface = Color(0xFFF9F9FF)
val SurfaceLow = Color(0xFFF0F3FF)
val SurfaceContainer = Color(0xFFE7EEFF)
val SurfaceHighest = Color(0xFFD8E3FB)
val OnSurface = Color(0xFF111C2D)
val OnSurfaceVariant = Color(0xFF3E4947)
val Outline = Color(0xFF6E7977)
val OutlineVariant = Color(0xFFBDC9C6)
val ErrorColor = Color(0xFFBA1A1A)
val ErrorContainer = Color(0xFFFFDAD6)
val Tertiary = Color(0xFF7D4200)

private val NotoSansArabic = FontFamily(
    Font(R.font.noto_sans_arabic, FontWeight.Normal),
    Font(R.font.noto_sans_arabic, FontWeight.Medium),
    Font(R.font.noto_sans_arabic, FontWeight.Bold)
)

private val colors = lightColorScheme(
    primary = Primary, onPrimary = Color.White,
    primaryContainer = PrimaryContainer, onPrimaryContainer = OnPrimaryContainer,
    secondary = Color(0xFF3B665F), secondaryContainer = SecondaryContainer, onSecondaryContainer = Color(0xFF416C65),
    tertiary = Tertiary, background = Surface, onBackground = OnSurface,
    surface = Surface, onSurface = OnSurface, surfaceVariant = SurfaceHighest, onSurfaceVariant = OnSurfaceVariant,
    surfaceContainer = SurfaceContainer, surfaceContainerLow = SurfaceLow, surfaceContainerLowest = Color.White,
    outline = Outline, outlineVariant = OutlineVariant, error = ErrorColor, errorContainer = ErrorContainer
)

private fun ts(size: Int, weight: FontWeight = FontWeight.Normal) =
    TextStyle(fontFamily = NotoSansArabic, fontSize = size.sp, fontWeight = weight, lineHeight = (size * 1.5).sp)

private val typography = Typography(
    displayLarge = ts(44, FontWeight.Bold), headlineLarge = ts(30, FontWeight.Bold),
    headlineMedium = ts(26, FontWeight.Bold), headlineSmall = ts(22, FontWeight.Bold),
    titleLarge = ts(20, FontWeight.Bold), titleMedium = ts(17, FontWeight.Medium), titleSmall = ts(15, FontWeight.Medium),
    bodyLarge = ts(16), bodyMedium = ts(14), bodySmall = ts(12),
    labelLarge = ts(15, FontWeight.Medium), labelMedium = ts(13, FontWeight.Medium), labelSmall = ts(11, FontWeight.Medium)
)

@Composable
fun SaltukTheme(content: @Composable () -> Unit) {
    // التصميم المعتمد فاتح فقط
    @Suppress("UNUSED_VARIABLE") val dark = isSystemInDarkTheme()
    MaterialTheme(colorScheme = colors, typography = typography, content = content)
}
