package com.zapks.saltuk.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zapks.saltuk.R
import com.zapks.saltuk.domain.Prayer
import com.zapks.saltuk.ui.StarPattern
import com.zapks.saltuk.ui.theme.AmiriFont
import com.zapks.saltuk.ui.theme.Gold
import com.zapks.saltuk.ui.theme.GoldLight
import kotlin.math.cos
import kotlin.math.sin

/**
 * ثيمات صفحة تنبيه الصلاة: كل ثيم يوصف بكائن واحد (خلفية، رسم، خط، لون مميز، شكل بطاقة)،
 * والشاشة نفسها واحدة لكل الثيمات. الألوان كلها من عائلة التطبيق.
 */
enum class AlertTheme(val key: String, val nameRes: Int) {
    CLASSIC("classic", R.string.theme_classic),
    ARABESQUE("arabesque", R.string.theme_arabesque),
    NIGHT("night", R.string.theme_night),
    CALLIGRAPHY("calligraphy", R.string.theme_calligraphy),
    DYNAMIC("dynamic", R.string.theme_dynamic);

    companion object {
        const val PREF_KEY = "alert_theme"
        fun parse(v: String?): AlertTheme = values().firstOrNull { it.key == v } ?: CLASSIC
    }
}

/** مواصفات ثيم واحد. */
data class AlertThemeSpec(
    val gradient: List<Pair<Float, Color>>,
    val accent: Color,
    val cardFill: Color,
    val cardBorder: Color,
    val cardBorderWidthDp: Float,
    val cardShape: (Density) -> Shape,
    val nameFont: FontFamily,
    val nameWeight: FontWeight,
    val nameSizeSp: Float,
    val scene: @Composable (Modifier) -> Unit,
    /** طبقة زخرفية تغطي الشاشة كلها فوق الخلفية */
    val overlay: @Composable () -> Unit = {}
)

// ألوان عائلة الفيروزي المستخدمة في التطبيق
internal val AlertTop = Color(0xFF061E1C)
internal val AlertMid = Color(0xFF0D4E48)
internal val AlertBottom = Color(0xFF051917)
internal val AlertSky = Color(0xFF0A3A35)
internal val MosqueBody = Color(0xFF0E3A36)
internal val MosqueLight = Color(0xFF16504A)
internal val MosqueDark = Color(0xFF082B28)
internal val WindowGlow = Color(0xFF9BF2E4)
internal val MoonColor = Color(0xFFEDFCF8)
internal val CardFill = Color(0xFF0A2A27)
// لوحة الزيتوني (الزخرفة الهندسية)
internal val OliveTop = Color(0xFF151D0C)
internal val OliveMid = Color(0xFF3A4A22)
internal val OliveDeep = Color(0xFF26331A)
internal val OliveBottom = Color(0xFF0F150A)
internal val OliveCard = Color(0xFF1B2412)
// لوحة الأزرق الليلي
internal val BlueDeep = Color(0xFF050A16)
internal val BlueTop = Color(0xFF0D1B33)
internal val BlueMid = Color(0xFF16305C)
internal val BlueCard = Color(0xFF081226)
internal val BlueAccent = Color(0xFF9CC8FF)
// لوحة الرمادي الداكن مع الذهب
internal val GreyTop = Color(0xFF141416)
internal val GreyMid = Color(0xFF2C2C30)
internal val GreyBottom = Color(0xFF0E0E10)

/** يبني مواصفات الثيم المختار؛ ثيم «حسب الصلاة» يبني نفسه من الصلاة المعروضة نفسها. */
@Composable
fun AlertTheme.spec(prayer: Prayer? = null): AlertThemeSpec = when (this) {
    AlertTheme.CLASSIC -> AlertThemeSpec(
        gradient = listOf(0f to AlertTop, 0.45f to AlertMid, 0.72f to AlertSky, 1f to AlertBottom),
        accent = Gold,
        cardFill = CardFill.copy(alpha = 0.55f),
        cardBorder = Gold.copy(alpha = 0.55f),
        cardBorderWidthDp = 1f,
        cardShape = { d -> ArchCardShape(cornerPx = with(d) { 28.dp.toPx() }, archPx = with(d) { 54.dp.toPx() }) },
        nameFont = AmiriFont,
        nameWeight = FontWeight.Bold,
        nameSizeSp = 62f,
        scene = { m -> MosqueScene(m) },
        overlay = {}
    )

    AlertTheme.ARABESQUE -> AlertThemeSpec(
        gradient = listOf(0f to OliveTop, 0.40f to OliveMid, 0.75f to OliveDeep, 1f to OliveBottom),
        accent = GoldLight,
        cardFill = OliveCard.copy(alpha = 0.72f),
        cardBorder = GoldLight.copy(alpha = 0.65f),
        cardBorderWidthDp = 1.5f,
        cardShape = { d -> RoundedCardShape(with(d) { 26.dp.toPx() }) },
        nameFont = AmiriFont,
        nameWeight = FontWeight.Bold,
        nameSizeSp = 60f,
        scene = { m -> ArabesqueScene(m) },
        overlay = { StarPattern(Modifier.fillMaxSize(), color = Color.White.copy(alpha = 0.045f), cell = 64.dp) }
    )

    AlertTheme.NIGHT -> AlertThemeSpec(
        gradient = listOf(0f to BlueDeep, 0.35f to BlueTop, 0.70f to BlueMid, 1f to BlueDeep),
        accent = BlueAccent,
        cardFill = BlueCard.copy(alpha = 0.78f),
        cardBorder = BlueAccent.copy(alpha = 0.45f),
        cardBorderWidthDp = 1f,
        cardShape = { d -> RoundedCardShape(with(d) { 34.dp.toPx() }) },
        nameFont = AmiriFont,
        nameWeight = FontWeight.Bold,
        nameSizeSp = 58f,
        scene = { m -> NightScene(m) },
        overlay = {}
    )

    AlertTheme.CALLIGRAPHY -> AlertThemeSpec(
        gradient = listOf(0f to GreyTop, 0.55f to GreyMid, 1f to GreyBottom),
        accent = Gold,
        cardFill = Color.Transparent,
        cardBorder = Color.Transparent,
        cardBorderWidthDp = 0f,
        cardShape = { d -> RoundedCardShape(with(d) { 18.dp.toPx() }) },
        nameFont = AmiriFont,
        nameWeight = FontWeight.Bold,
        nameSizeSp = 96f,
        scene = { m -> CalligraphyScene(m) },
        overlay = {}
    )

    AlertTheme.DYNAMIC -> {
        // المشهد واللوحة يُختاران من الصلاة المعروضة، وإن كانت غير معروفة فسماء العشاء
        val sky = skyFor(prayer)
        AlertThemeSpec(
            gradient = sky.gradient,
            accent = sky.accent,
            cardFill = sky.cardFill,
            cardBorder = sky.accent.copy(alpha = sky.borderAlpha),
            cardBorderWidthDp = 1.2f,
            cardShape = { d -> RoundedCardShape(with(d) { 28.dp.toPx() }) },
            nameFont = AmiriFont,
            nameWeight = FontWeight.Bold,
            nameSizeSp = 60f,
            scene = { m -> SkyScene(prayer ?: Prayer.ISHA, m) },
            overlay = {}
        )
    }
}

// ─────────────────────────── ثيم «حسب الصلاة»: خمس سموات ───────────────────────────

/** لوحة سماء واحدة: التدرج واللون المميز ولون البطاقة. */
internal data class Sky(
    val gradient: List<Pair<Float, Color>>,
    val accent: Color,
    val cardFill: Color,
    val borderAlpha: Float = 0.55f
)

// ألوان السموات الخمس
private val DawnIndigo = Color(0xFF0B1030)
private val DawnViolet = Color(0xFF2A2350)
private val DawnRose = Color(0xFF6E4A6A)
private val DawnPink = Color(0xFFC97A8A)
private val DawnSand = Color(0xFFF0B49B)
private val DayPale = Color(0xFF7FC6D9)
private val DayLight = Color(0xFFA9DCEA)
private val DayBright = Color(0xFFE8F4F6)
private val AsrBlue = Color(0xFF2E6E86)
private val AsrSoft = Color(0xFF6FA6B0)
private val AsrGold = Color(0xFFE4C089)
private val DuskPlum = Color(0xFF17102B)
private val DuskWine = Color(0xFF5A2A44)
private val DuskRed = Color(0xFFC4573C)
private val DuskOrange = Color(0xFFF2913F)
private val DuskPeach = Color(0xFFFFC27A)
private val NightInk = Color(0xFF03070F)
private val NightBlue = Color(0xFF0A1526)
private val NightHorizon = Color(0xFF0B1F2E)

private val SunCream = Color(0xFFFFF9E6)
private val SunWarm = Color(0xFFFFD79A)

/** لوحة كل صلاة: من الفجر إلى العشاء. */
internal fun skyFor(prayer: Prayer?): Sky = when (prayer) {
    Prayer.FAJR, Prayer.SUNRISE -> Sky(
        gradient = listOf(0f to DawnIndigo, 0.42f to DawnViolet, 0.70f to DawnRose, 0.88f to DawnPink, 1f to DawnSand),
        accent = Color(0xFFFFD9B0),
        cardFill = Color(0xFF1A1230).copy(alpha = 0.78f)
    )
    Prayer.DHUHR -> Sky(
        gradient = listOf(0f to DayPale, 0.50f to DayLight, 1f to DayBright),
        accent = Color(0xFFFFE08A),
        cardFill = Color(0xFF0E3A36).copy(alpha = 0.88f),
        borderAlpha = 0.75f
    )
    Prayer.ASR -> Sky(
        gradient = listOf(0f to AsrBlue, 0.55f to AsrSoft, 1f to AsrGold),
        accent = SunWarm,
        cardFill = Color(0xFF16323A).copy(alpha = 0.84f),
        borderAlpha = 0.7f
    )
    Prayer.MAGHRIB -> Sky(
        gradient = listOf(0f to DuskPlum, 0.40f to DuskWine, 0.72f to DuskRed, 0.90f to DuskOrange, 1f to DuskPeach),
        accent = Color(0xFFFFC98A),
        cardFill = Color(0xFF2A1220).copy(alpha = 0.80f)
    )
    else -> Sky(
        gradient = listOf(0f to NightInk, 0.45f to NightBlue, 1f to NightHorizon),
        accent = Color(0xFF9CC8FF),
        cardFill = Color(0xFF061320).copy(alpha = 0.82f)
    )
}

/** سماء الصلاة المعروضة: فجر أو ظهر أو عصر أو مغرب أو عشاء. */
@Composable
internal fun SkyScene(prayer: Prayer, modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        when (prayer) {
            Prayer.FAJR, Prayer.SUNRISE -> {
                // شريط ضوء رقيق عند الأفق والسماء ما زالت داكنة
                drawRect(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color(0xFFFFE3CB).copy(alpha = 0.55f)),
                        startY = h * 0.60f, endY = h * 0.88f
                    ),
                    topLeft = Offset(0f, h * 0.60f), size = Size(w, h * 0.28f)
                )
                drawLine(
                    Color(0xFFFFEBD8).copy(alpha = 0.75f),
                    Offset(0f, h * 0.88f), Offset(w, h * 0.88f), strokeWidth = 1.5.dp.toPx()
                )
                // هلال صغير يخفت في الفجر
                drawPath(taperedCrescent(Offset(w * 0.62f, h * 0.20f), w * 0.034f), MoonColor.copy(alpha = 0.5f))
            }
            Prayer.DHUHR -> {
                // شمس عالية في المنتصف وأشعة قصيرة
                val c = Offset(w * 0.5f, h * 0.30f)
                drawCircle(
                    Brush.radialGradient(
                        listOf(SunCream.copy(alpha = 0.85f), Color.Transparent), center = c, radius = w * 0.34f
                    ),
                    radius = w * 0.34f, center = c
                )
                drawCircle(SunCream, radius = w * 0.072f, center = c)
                repeat(12) { i ->
                    val a = Math.PI * 2 * i / 12
                    drawLine(
                        SunCream.copy(alpha = 0.40f),
                        Offset(c.x + (w * 0.100f * cos(a)).toFloat(), c.y + (w * 0.100f * sin(a)).toFloat()),
                        Offset(c.x + (w * 0.145f * cos(a)).toFloat(), c.y + (w * 0.145f * sin(a)).toFloat()),
                        strokeWidth = 2.dp.toPx()
                    )
                }
            }
            Prayer.ASR -> {
                // شمس أخفض وأدفأ، وضوء مائل
                val c = Offset(w * 0.60f, h * 0.50f)
                drawCircle(
                    Brush.radialGradient(
                        listOf(SunWarm.copy(alpha = 0.80f), Color.Transparent), center = c, radius = w * 0.40f
                    ),
                    radius = w * 0.40f, center = c
                )
                drawCircle(SunWarm, radius = w * 0.068f, center = c)
                repeat(7) { i ->
                    val dy = h * (0.10f + 0.085f * i)
                    drawLine(
                        SunWarm.copy(alpha = 0.16f),
                        Offset(0f, dy), Offset(w, dy - h * 0.06f), strokeWidth = (2.5f - i * 0.2f).dp.toPx()
                    )
                }
            }
            Prayer.MAGHRIB -> {
                // الشمس على الأفق والسماء العليا بدأت تُظلم
                val c = Offset(w * 0.5f, h * 0.78f)
                drawCircle(
                    Brush.radialGradient(
                        listOf(Color(0xFFFFD9A0).copy(alpha = 0.85f), Color.Transparent), center = c, radius = w * 0.55f
                    ),
                    radius = w * 0.55f, center = c
                )
                drawCircle(Color(0xFFFFE2B0), radius = w * 0.075f, center = c)
                drawLine(
                    Color(0xFFFFE2B0).copy(alpha = 0.5f),
                    Offset(0f, h * 0.82f), Offset(w, h * 0.82f), strokeWidth = 1.2.dp.toPx()
                )
            }
            else -> {
                // العشاء: أعمق سماء، نجوم وهلال
                val rnd = java.util.Random(20261212L)
                repeat(80) {
                    val x = rnd.nextFloat() * w
                    val y = rnd.nextFloat() * h * 0.90f
                    val r = (0.6f + rnd.nextFloat() * 1.8f) * (w / 400f)
                    val a = 0.22f + rnd.nextFloat() * 0.6f
                    drawCircle(MoonColor.copy(alpha = a), radius = r, center = Offset(x, y))
                }
                val c = Offset(w * 0.5f, h * 0.42f)
                val r = w * 0.115f
                drawCircle(
                    Brush.radialGradient(
                        listOf(Color(0xFF9CC8FF).copy(alpha = 0.25f), Color.Transparent), center = c, radius = r * 2.3f
                    ),
                    radius = r * 2.3f, center = c
                )
                drawPath(taperedCrescent(c, r), MoonColor)
            }
        }
    }
}

// ─────────────────────────── أشكال البطاقات ───────────────────────────

/** بطاقة بقوس علوي مدبب وزوايا سفلية مستديرة (تصميم المستخدم). */
internal class ArchCardShape(private val cornerPx: Float, private val archPx: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val w = size.width
        val h = size.height
        val r = cornerPx.coerceAtMost(h / 2f)
        val a = archPx.coerceAtMost(h / 2f)
        val p = Path().apply {
            moveTo(0f, h - r)
            lineTo(0f, a)
            cubicTo(w * 0.10f, a * 0.74f, w * 0.34f, 0f, w * 0.5f, 0f)
            cubicTo(w * 0.66f, 0f, w * 0.90f, a * 0.74f, w, a)
            lineTo(w, h - r)
            quadraticBezierTo(w, h, w - r, h)
            lineTo(r, h)
            quadraticBezierTo(0f, h, 0f, h - r)
            close()
        }
        return Outline.Generic(p)
    }
}

/** بطاقة مستديرة الزوايا، لبقية الثيمات. */
internal class RoundedCardShape(private val radiusPx: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val r = radiusPx.coerceAtMost(minOf(size.width, size.height) / 2f)
        val p = Path().apply {
            moveTo(r, 0f)
            lineTo(size.width - r, 0f)
            quadraticBezierTo(size.width, 0f, size.width, r)
            lineTo(size.width, size.height - r)
            quadraticBezierTo(size.width, size.height, size.width - r, size.height)
            lineTo(r, size.height)
            quadraticBezierTo(0f, size.height, 0f, size.height - r)
            lineTo(0f, r)
            quadraticBezierTo(0f, 0f, r, 0f)
            close()
        }
        return Outline.Generic(p)
    }
}

// ─────────────────────────── ثيم 1: تصميم المستخدم (كما في 1.6.2) ───────────────────────────

/** موجات ناعمة في الأعلى والأسفل تعطي عمقاً للخلفية. */
internal fun DrawScope.drawSoftWaves() {
    val w = size.width
    val h = size.height
    val wave = Path().apply {
        moveTo(0f, 0f)
        lineTo(w * 0.42f, 0f)
        cubicTo(w * 0.26f, h * 0.05f, w * 0.12f, h * 0.10f, 0f, h * 0.16f)
        close()
    }
    drawPath(wave, Color.White.copy(alpha = 0.045f))

    val bottom = Path().apply {
        moveTo(0f, h * 0.93f)
        cubicTo(w * 0.30f, h * 0.97f, w * 0.62f, h * 0.885f, w, h * 0.94f)
        lineTo(w, h)
        lineTo(0f, h)
        close()
    }
    drawPath(bottom, Color.White.copy(alpha = 0.05f))

    val bottom2 = Path().apply {
        moveTo(0f, h * 0.965f)
        cubicTo(w * 0.34f, h * 0.995f, w * 0.68f, h * 0.925f, w, h * 0.975f)
        lineTo(w, h)
        lineTo(0f, h)
        close()
    }
    drawPath(bottom2, Color.White.copy(alpha = 0.035f))
}

/** المسجد والقمر والسحاب والقوس المحيط، مرسومة بالكامل داخل Compose. */
@Composable
internal fun MosqueScene(modifier: Modifier) {
    Box(modifier) {
        Canvas(Modifier.fillMaxSize()) { drawSoftWaves() }
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val horizon = h * 0.80f
            val cx = w * 0.5f

            // القوس الرفيع الذي يحيط بالقمر والمسجد
            val frame = Path().apply {
                moveTo(w * 0.02f, h * 0.96f)
                lineTo(w * 0.02f, h * 0.34f)
                cubicTo(w * 0.02f, h * 0.13f, w * 0.30f, h * 0.075f, cx, h * 0.07f)
                cubicTo(w * 0.70f, h * 0.075f, w * 0.98f, h * 0.13f, w * 0.98f, h * 0.34f)
                lineTo(w * 0.98f, h * 0.96f)
            }
            drawPath(frame, Color.White.copy(alpha = 0.14f), style = Stroke(width = 1.2.dp.toPx()))

            val moonCenter = Offset(cx, h * 0.20f)
            val moonR = w * 0.048f
            drawCircle(
                Brush.radialGradient(
                    colors = listOf(WindowGlow.copy(alpha = 0.32f), Color.Transparent),
                    center = moonCenter, radius = w * 0.26f
                ),
                radius = w * 0.26f, center = moonCenter
            )
            drawPath(taperedCrescent(moonCenter, moonR), MoonColor)

            fun cloud(cx0: Float, cy0: Float, rx: Float, ry: Float, alpha: Float) {
                drawOval(
                    Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = alpha), Color.Transparent),
                        center = Offset(cx0, cy0), radius = maxOf(rx, ry)
                    ),
                    topLeft = Offset(cx0 - rx, cy0 - ry), size = Size(rx * 2f, ry * 2f)
                )
            }
            cloud(w * 0.16f, h * 0.33f, w * 0.16f, h * 0.055f, 0.13f)
            cloud(w * 0.26f, h * 0.36f, w * 0.13f, h * 0.045f, 0.10f)
            cloud(w * 0.84f, h * 0.32f, w * 0.16f, h * 0.055f, 0.13f)
            cloud(w * 0.74f, h * 0.36f, w * 0.13f, h * 0.045f, 0.10f)

            drawRect(
                Brush.verticalGradient(
                    colors = listOf(Color.Transparent, WindowGlow.copy(alpha = 0.16f)),
                    startY = h * 0.52f, endY = horizon
                ),
                topLeft = Offset(0f, h * 0.52f),
                size = Size(w, horizon - h * 0.52f)
            )

            drawMosque(w, h, cx, horizon)
            drawTreeLine(w, h, horizon)
        }
    }
}

/** هلال مدبب الطرفين: قوس خارجي عريض يعود بقوس أضيق. */
private fun taperedCrescent(center: Offset, r: Float): Path = Path().apply {
    moveTo(center.x + r * 0.42f, center.y - r)
    cubicTo(
        center.x - r * 0.95f, center.y - r * 0.80f,
        center.x - r * 0.95f, center.y + r * 0.80f,
        center.x + r * 0.42f, center.y + r
    )
    cubicTo(
        center.x - r * 0.28f, center.y + r * 0.52f,
        center.x - r * 0.28f, center.y - r * 0.52f,
        center.x + r * 0.42f, center.y - r
    )
    close()
}

private fun DrawScope.drawMosque(w: Float, h: Float, cx: Float, horizon: Float) {
    val bodyTop = h * 0.44f
    val bodyW = w * 0.44f
    val bodyLeft = cx - bodyW / 2f

    drawRect(MosqueBody, topLeft = Offset(bodyLeft, bodyTop), size = Size(bodyW, horizon - bodyTop))

    val domeR = bodyW * 0.34f
    val domeCenterY = bodyTop
    val dome = Path().apply {
        moveTo(cx - domeR, domeCenterY)
        cubicTo(cx - domeR, domeCenterY - domeR * 1.35f, cx + domeR, domeCenterY - domeR * 1.35f, cx + domeR, domeCenterY)
        close()
    }
    drawPath(dome, MosqueLight)
    drawRect(
        MosqueLight,
        topLeft = Offset(cx - domeR * 0.72f, domeCenterY - domeR * 0.12f),
        size = Size(domeR * 1.44f, domeR * 0.30f)
    )
    drawCircle(MoonColor, radius = w * 0.008f, center = Offset(cx, domeCenterY - domeR * 1.42f))

    listOf(-1f, 1f).forEach { side ->
        val sCx = cx + side * bodyW * 0.36f
        val sR = bodyW * 0.13f
        val sBase = bodyTop + bodyW * 0.06f
        val sd = Path().apply {
            moveTo(sCx - sR, sBase)
            cubicTo(sCx - sR, sBase - sR * 1.3f, sCx + sR, sBase - sR * 1.3f, sCx + sR, sBase)
            close()
        }
        drawPath(sd, MosqueLight)
        drawCircle(MoonColor, radius = w * 0.005f, center = Offset(sCx, sBase - sR * 1.38f))
    }

    listOf(-1f, 1f).forEach { side ->
        val mCx = cx + side * (bodyW / 2f + w * 0.055f)
        val mW = w * 0.032f
        val mTop = h * 0.33f
        drawRect(MosqueLight, topLeft = Offset(mCx - mW / 2f, mTop), size = Size(mW, horizon - mTop))
        drawRect(
            MosqueLight,
            topLeft = Offset(mCx - mW * 0.95f, mTop + (horizon - mTop) * 0.30f),
            size = Size(mW * 1.9f, h * 0.012f)
        )
        val mDomeR = mW * 0.75f
        val md = Path().apply {
            moveTo(mCx - mDomeR, mTop)
            cubicTo(mCx - mDomeR, mTop - mDomeR * 1.6f, mCx + mDomeR, mTop - mDomeR * 1.6f, mCx + mDomeR, mTop)
            close()
        }
        drawPath(md, MosqueLight)
        drawCircle(MoonColor, radius = w * 0.005f, center = Offset(mCx, mTop - mDomeR * 1.75f))
    }

    val doorW = bodyW * 0.26f
    val doorTop = horizon - (horizon - bodyTop) * 0.46f
    val door = Path().apply {
        moveTo(cx - doorW / 2f, horizon)
        lineTo(cx - doorW / 2f, doorTop)
        cubicTo(
            cx - doorW / 2f, doorTop - doorW * 0.55f,
            cx + doorW / 2f, doorTop - doorW * 0.55f,
            cx + doorW / 2f, doorTop
        )
        lineTo(cx + doorW / 2f, horizon)
        close()
    }
    drawPath(
        door, Brush.verticalGradient(
            colors = listOf(WindowGlow, WindowGlow.copy(alpha = 0.35f)),
            startY = doorTop - doorW * 0.5f, endY = horizon
        )
    )

    val winW = bodyW * 0.048f
    val winH = winW * 1.8f
    val winY = horizon - (horizon - bodyTop) * 0.52f
    listOf(0.40f, 0.31f, 0.22f, 0.13f).forEach { off ->
        listOf(-1f, 1f).forEach { side ->
            val wx = cx + side * bodyW * off
            val win = Path().apply {
                moveTo(wx - winW / 2f, winY + winH)
                lineTo(wx - winW / 2f, winY + winW * 0.6f)
                cubicTo(
                    wx - winW / 2f, winY - winW * 0.1f,
                    wx + winW / 2f, winY - winW * 0.1f,
                    wx + winW / 2f, winY + winW * 0.6f
                )
                lineTo(wx + winW / 2f, winY + winH)
                close()
            }
            drawPath(win, WindowGlow.copy(alpha = 0.88f))
        }
    }

    drawRect(MosqueDark, topLeft = Offset(0f, horizon), size = Size(w, h - horizon))
    drawOval(
        Brush.radialGradient(
            colors = listOf(WindowGlow.copy(alpha = 0.26f), Color.Transparent),
            center = Offset(cx, horizon + (h - horizon) * 0.35f),
            radius = bodyW * 0.55f
        ),
        topLeft = Offset(cx - bodyW * 0.55f, horizon - (h - horizon) * 0.05f),
        size = Size(bodyW * 1.1f, (h - horizon) * 0.85f)
    )
}

private fun DrawScope.drawTreeLine(w: Float, h: Float, horizon: Float) {
    val tree = MosqueDark
    fun canopy(cx: Float, base: Float, r: Float) {
        drawCircle(tree, radius = r, center = Offset(cx, base - r * 0.4f))
        drawCircle(tree, radius = r * 0.8f, center = Offset(cx - r * 0.75f, base - r * 0.1f))
        drawCircle(tree, radius = r * 0.85f, center = Offset(cx + r * 0.8f, base - r * 0.15f))
    }
    canopy(w * 0.05f, horizon, w * 0.055f)
    canopy(w * 0.13f, horizon, w * 0.045f)
    canopy(w * 0.94f, horizon, w * 0.06f)
    canopy(w * 0.86f, horizon, w * 0.045f)
    drawRect(tree, topLeft = Offset(0f, horizon - h * 0.004f), size = Size(w, h * 0.004f))
}

// ─────────────────────────── ثيم 2: زخرفة هندسية ───────────────────────────

/** وردة هندسية إسلامية: نجوم متداخلة وحلقات، بلا أي صورة. */
@Composable
internal fun ArabesqueScene(modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.44f
        val base = w * 0.34f

        // هالة خفيفة في المنتصف
        drawCircle(
            Brush.radialGradient(
                colors = listOf(GoldLight.copy(alpha = 0.18f), Color.Transparent),
                center = Offset(cx, cy), radius = base * 1.7f
            ),
            radius = base * 1.7f, center = Offset(cx, cy)
        )

        // ثلاث حلقات نجوم ثمانية بأحجام مختلفة
        listOf(
            Triple(base, 0.26f, 8),
            Triple(base * 0.72f, 0.34f, 8),
            Triple(base * 0.46f, 0.46f, 16)
        ).forEach { (r, alpha, points) ->
            drawPath(starPath(cx, cy, points, r, r * 0.62f), Color.Transparent)
            drawPath(
                starPath(cx, cy, points, r, r * 0.62f),
                Color.White.copy(alpha = alpha * 0.5f),
                style = Stroke(width = 1.4.dp.toPx())
            )
        }
        drawCircle(GoldLight.copy(alpha = 0.20f), radius = base * 0.10f, center = Offset(cx, cy))
        drawCircle(GoldLight.copy(alpha = 0.45f), radius = base * 0.035f, center = Offset(cx, cy))

        // خطوط قطرية رفيعة تصل الوردة بأطراف الشاشة
        repeat(8) { i ->
            val ang = Math.PI / 4 * i
            drawLine(
                color = Color.White.copy(alpha = 0.07f),
                start = Offset(cx + (base * 1.02f * cos(ang)).toFloat(), cy + (base * 1.02f * sin(ang)).toFloat()),
                end = Offset(cx + (w * 0.62f * cos(ang)).toFloat(), cy + (w * 0.62f * sin(ang)).toFloat()),
                strokeWidth = 1.dp.toPx()
            )
        }
    }
}

/** مسار نجمة بعدد أضلاع معطى. */
private fun starPath(cx: Float, cy: Float, points: Int, outer: Float, inner: Float): Path = Path().apply {
    for (i in 0 until points * 2) {
        val ang = Math.PI / points * i - Math.PI / 2
        val r = if (i % 2 == 0) outer else inner
        val x = cx + (r * cos(ang)).toFloat()
        val y = cy + (r * sin(ang)).toFloat()
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

// ─────────────────────────── ثيم 3: سماء الليل ───────────────────────────

/** سماء داكنة بنجوم وقمر وهلال وأفق متوهج. */
@Composable
internal fun NightScene(modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height

        // توهج الأفق أسفل الرسم
        drawRect(
            Brush.verticalGradient(
                colors = listOf(Color.Transparent, BlueAccent.copy(alpha = 0.14f)),
                startY = h * 0.45f, endY = h
            ),
            topLeft = Offset(0f, h * 0.45f), size = Size(w, h * 0.55f)
        )

        // نجوم بأحجام وشفافية متفاوتة، بمواضع ثابتة لا تتغير
        val rnd = java.util.Random(20261212L)
        repeat(90) {
            val x = rnd.nextFloat() * w
            val y = rnd.nextFloat() * h * 0.92f
            val r = (0.6f + rnd.nextFloat() * 1.9f) * (w / 400f)
            val a = 0.25f + rnd.nextFloat() * 0.65f
            drawCircle(MoonColor.copy(alpha = a), radius = r, center = Offset(x, y))
        }
        // نجمتان أكبران بهالة
        listOf(Offset(w * 0.22f, h * 0.22f), Offset(w * 0.78f, h * 0.16f)).forEach { p ->
            drawCircle(
                Brush.radialGradient(
                    colors = listOf(MoonColor.copy(alpha = 0.25f), Color.Transparent),
                    center = p, radius = w * 0.06f
                ),
                radius = w * 0.06f, center = p
            )
            drawCircle(MoonColor, radius = w * 0.006f, center = p)
        }

        // الهلال الكبير في المنتصف
        val c = Offset(w * 0.5f, h * 0.42f)
        val r = w * 0.13f
        drawCircle(
            Brush.radialGradient(
                colors = listOf(BlueAccent.copy(alpha = 0.28f), Color.Transparent),
                center = c, radius = r * 2.4f
            ),
            radius = r * 2.4f, center = c
        )
        drawPath(taperedCrescent(c, r), MoonColor)
    }
}

// ─────────────────────────── ثيم 4: خط عربي ───────────────────────────

/** خلفية هادئة بسيطة: هالة ناعمة وقوس رفيع، ليبقى الخط هو البطل. */
@Composable
internal fun CalligraphyScene(modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f

        drawCircle(
            Brush.radialGradient(
                colors = listOf(GoldLight.copy(alpha = 0.10f), Color.Transparent),
                center = Offset(cx, h * 0.55f), radius = w * 0.55f
            ),
            radius = w * 0.55f, center = Offset(cx, h * 0.55f)
        )
        // قوس رفيع واحد يحيط بالمشهد
        val arc = Path().apply {
            moveTo(w * 0.06f, h * 0.95f)
            lineTo(w * 0.06f, h * 0.40f)
            cubicTo(w * 0.06f, h * 0.18f, w * 0.34f, h * 0.12f, cx, h * 0.115f)
            cubicTo(w * 0.66f, h * 0.12f, w * 0.94f, h * 0.18f, w * 0.94f, h * 0.40f)
            lineTo(w * 0.94f, h * 0.95f)
        }
        drawPath(arc, Color.White.copy(alpha = 0.10f), style = Stroke(width = 1.dp.toPx()))
        // هلال صغير أعلى القوس
        drawPath(taperedCrescent(Offset(cx, h * 0.20f), w * 0.035f), GoldLight.copy(alpha = 0.9f))
    }
}

// ─────────────────────────── خلفيات ثيم «حسب الصلاة» ───────────────────────────

/**
 * صورة خلفية واحدة لكل صلاة. الملفات ثابتة الأسماء في res/drawable-nodpi
 * (bg_fajr.jpg، bg_dhuhr.jpg، bg_asr.jpg، bg_maghrib.jpg، bg_isha.jpg)
 * بمقاس 1080×2340، فيمكن استبدال أي واحدة بنفس الاسم دون تغيير الشيفرة.
 */
fun alertBackground(prayer: Prayer?): Int = when (prayer) {
    Prayer.FAJR, Prayer.SUNRISE -> R.drawable.bg_fajr
    Prayer.DHUHR -> R.drawable.bg_dhuhr
    Prayer.ASR -> R.drawable.bg_asr
    Prayer.MAGHRIB -> R.drawable.bg_maghrib
    else -> R.drawable.bg_isha
}

// ─────────────────────────── معاينة مصغّرة للثيم ───────────────────────────

/**
 * معاينة صغيرة للثيم داخل قائمة الاختيار: نفس الخلفية ونفس الرسم،
 * بحجم صغير فقط، فما يراه المستخدم هنا هو ما سيظهر في صفحة التنبيه.
 */
@Composable
fun AlertThemePreview(theme: AlertTheme, prayer: Prayer? = null, modifier: Modifier = Modifier) {
    val spec = theme.spec(prayer)
    if (theme == AlertTheme.DYNAMIC) {
        // الثيم الديناميكي: صورته الحقيقية نفسها، مصغّرة
        Box(modifier) {
            Image(
                painter = painterResource(alertBackground(prayer)),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .fillMaxSize(0.66f)
                        .background(Color(0xFF061320).copy(alpha = 0.55f), RoundedCardShape(0f))
                ) {
                    Text(
                        text = "العصر", modifier = Modifier.align(Alignment.Center),
                        color = Color.White, fontFamily = AmiriFont, fontWeight = FontWeight.Bold, fontSize = 13.sp
                    )
                }
            }
        }
        return
    }
    Box(modifier.background(Brush.verticalGradient(*spec.gradient.toTypedArray()))) {
        spec.overlay()
        spec.scene(Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Box(
                Modifier
                    .fillMaxSize(0.74f)
                    .background(spec.cardFill, spec.cardShape(androidx.compose.ui.platform.LocalDensity.current))
            ) {
                Text(
                    text = "العصر",
                    modifier = Modifier.align(Alignment.Center),
                    color = Color.White,
                    fontFamily = spec.nameFont,
                    fontWeight = spec.nameWeight,
                    fontSize = 14.sp
                )
            }
        }
    }
}
