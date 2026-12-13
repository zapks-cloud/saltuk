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
import java.util.Locale

// لوحة ألوان التصميم الجديد (مستخرجة من تصميم Islamic Provider، رخصة CC BY 4.0)
val Teal = Color(0xFF12A594)          // الفيروزي الأساسي
val DeepTeal = Color(0xFF0B6E64)      // الفيروزي الداكن
val DarkCard = Color(0xFF12302D)      // بطاقات داكنة
val DarkCardAlt = Color(0xFF1A3E3A)   // عناصر داخل البطاقات الداكنة
val Gold = Color(0xFFF5B83D)          // الذهبي
val GoldLight = Color(0xFFF7CF6B)     // الذهبي الفاتح
val GoldDark = Color(0xFFC98206)      // الذهبي الغامق
val MintBg = Color(0xFFF6FBF9)        // خلفية الشاشات
val MintCard = Color(0xFFE3F5F0)      // بطاقات النعناع
val MintSoft = Color(0xFFE8F3EF)      // عناصر فاتحة
val MintLine = Color(0xFFDCEBE6)      // حدود فاتحة
val InkText = Color(0xFF12302D)       // نص داكن
val MutedText = Color(0xFF5E7673)     // نص ثانوي
val MutedTextStrong = Color(0xFF3F5754) // نص ثانوي بتباين 7.4:1 على الخلفية الفاتحة
val Cream = Color(0xFFFDF6E3)         // بطاقات كريمية
val ErrorRed = Color(0xFFE2573E)      // أحمر الأخطاء
val AccessibleTeal = Color(0xFF0B6E64) // فيروزي أغمق للنص على الأبيض (تباين أعلى من 4.5)
val OnDarkMuted = Color(0xFF9DBDB6)   // نص ثانوي على الداكن

// أسماء قديمة تُبقى للتوافق مع الشاشات الأخرى أثناء الترحيل
val Primary = Teal
val PrimaryContainer = DeepTeal
val OnPrimaryContainer = Color(0xFFA3FAEF)
val PrimaryFixed = Color(0xFF9CF2E8)
val SecondaryContainer = MintCard
val Surface = MintBg
val SurfaceLow = MintSoft
val SurfaceContainer = MintCard
val SurfaceHighest = MintLine
val OnSurface = InkText
val OnSurfaceVariant = MutedText
val Outline = MutedText
val OutlineVariant = MintLine
val ErrorColor = ErrorRed
val ErrorContainer = Color(0xFFFBE4DE)
val Tertiary = GoldDark

private val NotoSansArabic = FontFamily(
    Font(R.font.noto_sans_arabic, FontWeight.Normal),
    Font(R.font.noto_sans_arabic, FontWeight.Medium),
    Font(R.font.noto_sans_arabic, FontWeight.Bold)
)

// خط العناوين: أميري للعربية (طابع خطي كلاسيكي) ولورا للإنجليزية، كما في التصميم
val HeadingFont: FontFamily
    get() = if (Locale.getDefault().language == "ar")
        FontFamily(Font(R.font.amiri_bold, FontWeight.Bold))
    else
        FontFamily(Font(R.font.lora_bold, FontWeight.Bold))

val AmiriFont = FontFamily(
    Font(R.font.amiri_regular, FontWeight.Normal),
    Font(R.font.amiri_bold, FontWeight.Bold)
)

private val colors = lightColorScheme(
    primary = Teal, onPrimary = Color.White,
    primaryContainer = DeepTeal, onPrimaryContainer = Color(0xFFA3FAEF),
    secondary = DeepTeal, secondaryContainer = MintCard, onSecondaryContainer = DeepTeal,
    tertiary = GoldDark, background = MintBg, onBackground = InkText,
    surface = MintBg, onSurface = InkText, surfaceVariant = MintCard, onSurfaceVariant = MutedText,
    surfaceContainer = MintCard, surfaceContainerLow = MintSoft, surfaceContainerLowest = Color.White,
    outline = MutedText, outlineVariant = MintLine, error = ErrorRed, errorContainer = Color(0xFFFBE4DE)
)

private fun ts(size: Int, weight: FontWeight = FontWeight.Normal, family: FontFamily = NotoSansArabic) =
    TextStyle(fontFamily = family, fontSize = size.sp, fontWeight = weight, lineHeight = (size * 1.5).sp)

@Composable
private fun headingTs(size: Int) = ts(size, FontWeight.Bold, HeadingFont)

private fun staticHeadingTs(size: Int) = ts(size, FontWeight.Bold, HeadingFont)

@Composable
private fun buildTypography() = Typography(
    displayLarge = staticHeadingTs(44), headlineLarge = staticHeadingTs(30),
    headlineMedium = staticHeadingTs(26), headlineSmall = staticHeadingTs(22),
    titleLarge = staticHeadingTs(20), titleMedium = ts(17, FontWeight.Medium), titleSmall = ts(15, FontWeight.Medium),
    bodyLarge = ts(16), bodyMedium = ts(14), bodySmall = ts(14),
    labelLarge = ts(15, FontWeight.Medium), labelMedium = ts(14, FontWeight.Medium), labelSmall = ts(12, FontWeight.Medium)
)

@Composable
fun SaltukTheme(content: @Composable () -> Unit) {
    // التصميم المعتمد فاتح فقط
    @Suppress("UNUSED_VARIABLE") val dark = isSystemInDarkTheme()
    MaterialTheme(colorScheme = colors, typography = buildTypography(), content = content)
}
