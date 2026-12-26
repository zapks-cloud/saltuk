package com.zapks.saltuk.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.zapks.saltuk.R

// لوحة ألوان واحدة داكنة لكل الشاشات (مستخرجة من تصميم Islamic Provider، رخصة CC BY 4.0)
// خلفية الشاشة داكنة، والبطاقات أفتح منها بدرجة، فلا توجد أي خلفية بيضاء في التطبيق.
val AppBg = Color(0xFF0A1E1C)          // خلفية كل الشاشات
val AppBgDeep = Color(0xFF071614)      // خلفية النوافذ والطبقات العميقة
val DarkCard = Color(0xFF12302D)       // البطاقات
val DarkCardAlt = Color(0xFF173834)    // بطاقة داخل بطاقة، وعناصر مختارة
val CardLine = Color(0xFF23504A)       // حدود البطاقات والأسطر
val Teal = Color(0xFF12A594)           // الفيروزي الأساسي
val DeepTeal = Color(0xFF0B6E64)       // الفيروزي الداكن
val Gold = Color(0xFFF5B83D)           // الذهبي
val GoldLight = Color(0xFFF7CF6B)      // الذهبي الفاتح
val GoldBright = Color(0xFFFFE3A8)     // الذهبي الأفتح: أرقام الجدول على الداكن
val GoldDark = Color(0xFFC98206)       // الذهبي الغامق
val InkText = Color(0xFFF4F9F7)        // النص الأساسي على الداكن
val MutedText = Color(0xFFA9C6C0)      // النص الثانوي على الداكن
val MutedTextStrong = Color(0xFFCBDED9) // النص الثانوي المهم (على البطاقات)
val OnDarkMuted = Color(0xFFA9C6C0)    // نص ثانوي فوق البطاقة الداكنة
val Cream = Color(0xFFFDF6E3)          // عناصر الودجات
val ErrorRed = Color(0xFFE2573E)       // أحمر الأخطاء
val ErrorContainerDark = Color(0xFF4A1D16)
// أدوار التنبيه: بطاقة تنبيه داكنة ونصّها، فلا تبقى أي بطاقة كريمية بنص فاتح غير مقروء.
val WarningContainer = Color(0xFF3A2C0E)
val OnWarningContainer = Color(0xFFF6DFB2)
val DangerText = Color(0xFFFF8A80)
// نص فوق الفيروزي: داكن، لأن الأبيض على #12A594 تباينه 2.6:1 فقط.
val OnTeal = Color(0xFF04211D)
// سماء الفجر: أعلى الشاشة في منبه الفجر
val FajrSkyTop = Color(0xFF241638)
val AccessibleTeal = Color(0xFF0B6E64) // فيروزي أغمق للنص على الأبيض

// أسماء قديمة تُبقى للتوافق مع الشاشات الأخرى أثناء الترحيل.
// كل ما كان «فاتحاً» صار داكناً هنا، فلا تحتاج الشاشات إلى تعديل ألوانها واحداً واحداً.
val Primary = Teal
val PrimaryContainer = DeepTeal
val OnPrimaryContainer = Color(0xFFA3FAEF)
val PrimaryFixed = Color(0xFF9CF2E8)
val SecondaryContainer = DarkCardAlt
val Surface = AppBg
val SurfaceLow = Color(0xFF0D2422)
val SurfaceContainer = DarkCard
val SurfaceHighest = CardLine
val OnSurface = InkText
val OnSurfaceVariant = MutedText
val Outline = MutedText
val OutlineVariant = CardLine
val ErrorColor = ErrorRed
val ErrorContainer = ErrorContainerDark
val Tertiary = GoldLight
val MintBg = AppBg
val MintCard = DarkCardAlt
val MintSoft = Color(0xFF0F2926)
val MintLine = CardLine

/**
 * عائلة الخط العربي الوحيدة في التطبيق: IBM Plex Sans Arabic (رخصة OFL).
 * لا يُستعمل خط النظام في أي شاشة. لتغيير العائلة لاحقاً يُستبدل هذا التعريف وحده.
 */
val AppFont = FontFamily(
    Font(R.font.ibm_plex_sans_arabic_regular, FontWeight.Normal),
    Font(R.font.ibm_plex_sans_arabic_medium, FontWeight.Medium),
    Font(R.font.ibm_plex_sans_arabic_semibold, FontWeight.SemiBold),
    Font(R.font.ibm_plex_sans_arabic_bold, FontWeight.Bold)
)

/** اسم قديم كان لخط العناوين؛ صار يشير إلى عائلة الخط الوحيدة. */
val HeadingFont: FontFamily get() = AppFont

/** اسم قديم كان لخط أميري؛ صار يشير إلى عائلة الخط الوحيدة. */
val AmiriFont: FontFamily get() = AppFont

private val colors = darkColorScheme(
    primary = Teal, onPrimary = Color(0xFF04101A),
    primaryContainer = DeepTeal, onPrimaryContainer = Color(0xFFD6F5EF),
    secondary = GoldLight, onSecondary = Color(0xFF1A1200), secondaryContainer = DarkCardAlt, onSecondaryContainer = GoldLight,
    tertiary = GoldLight, onTertiary = Color(0xFF1A1200),
    background = AppBg, onBackground = InkText,
    surface = AppBg, onSurface = InkText,
    surfaceVariant = DarkCardAlt, onSurfaceVariant = MutedText,
    surfaceContainer = DarkCard, surfaceContainerHigh = DarkCardAlt, surfaceContainerHighest = CardLine,
    surfaceContainerLow = SurfaceLow, surfaceContainerLowest = AppBgDeep,
    outline = MutedText, outlineVariant = CardLine,
    error = ErrorRed, onError = Color(0xFF200A06), errorContainer = ErrorContainerDark, onErrorContainer = Color(0xFFFFD9D2)
)

private fun ts(size: Int, weight: FontWeight = FontWeight.Normal) =
    TextStyle(fontFamily = AppFont, fontSize = size.sp, fontWeight = weight, lineHeight = (size * 1.45).sp)

private fun headingTs(size: Int) = ts(size, FontWeight.Bold)

private fun buildTypography() = Typography(
    displayLarge = headingTs(44), headlineLarge = headingTs(30),
    headlineMedium = headingTs(26), headlineSmall = headingTs(22),
    titleLarge = headingTs(20), titleMedium = ts(17, FontWeight.Medium), titleSmall = ts(15, FontWeight.Medium),
    bodyLarge = ts(16), bodyMedium = ts(14), bodySmall = ts(14),
    labelLarge = ts(15, FontWeight.Medium), labelMedium = ts(14, FontWeight.Medium), labelSmall = ts(12, FontWeight.Medium)
)

@Composable
fun SaltukTheme(content: @Composable () -> Unit) {
    // نمط داكن واحد دائماً، لا يتبع نمط النظام
    MaterialTheme(colorScheme = colors, typography = buildTypography(), content = content)
}
