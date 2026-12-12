package com.zapks.saltuk.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zapks.saltuk.R
import com.zapks.saltuk.ui.theme.AmiriFont
import com.zapks.saltuk.ui.theme.Gold
import com.zapks.saltuk.ui.theme.Spacing

/**
 * شاشة تنبيه وقت الصلاة بملء الشاشة، على تصميم المستخدم نفسه:
 * خلفية متدرجة من عائلة الفيروزي، مسجد مرسوم داخل التطبيق (بلا صور)،
 * بطاقة بقوس علوي وإطار رفيع، ثم زر إغلاق واحد بعرض الشاشة.
 * الشاشة داكنة بطبيعتها فتبدو نفسها في الوضعين الفاتح والداكن.
 */

// ألوان الشاشة، كلها من عائلة الفيروزي المستخدمة في التطبيق
private val AlertTop = Color(0xFF061E1C)
private val AlertMid = Color(0xFF0D4E48)
private val AlertBottom = Color(0xFF051917)
private val AlertSky = Color(0xFF0A3A35)
private val MosqueBody = Color(0xFF0E3A36)
private val MosqueLight = Color(0xFF16504A)
private val MosqueDark = Color(0xFF082B28)
private val WindowGlow = Color(0xFF9BF2E4)
private val MoonColor = Color(0xFFEDFCF8)
private val CardFill = Color(0xFF0A2A27)

private val AlertGradient = listOf(
    0f to AlertTop,
    0.45f to AlertMid,
    0.72f to AlertSky,
    1f to AlertBottom
)

@Composable
fun PrayerAlertScreen(prayerName: String, timeText: String, onClose: () -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(*AlertGradient.toTypedArray()))
    ) {
        // موجات خفيفة أعلى اليسار وأسفل الشاشة، كما في التصميم
        Canvas(Modifier.fillMaxSize()) { drawSoftWaves() }

        Column(Modifier.fillMaxSize()) {
            // الرسم يشغل النصف الأعلى تقريباً
            MosqueScene(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 220.dp)
                    .weight(0.47f)
            )

            val archPx = with(LocalDensity.current) { 44.dp.toPx() }
            val cornerPx = with(LocalDensity.current) { 28.dp.toPx() }
            val archShape = ArchCardShape(cornerPx = cornerPx, archPx = archPx)

            Column(
                Modifier
                    .fillMaxWidth()
                    .weight(0.33f)
                    .padding(horizontal = 22.dp)
                    .background(CardFill.copy(alpha = 0.55f), archShape)
                    .border(1.dp, Gold.copy(alpha = 0.55f), archShape)
                    .padding(start = 24.dp, end = 24.dp, top = 30.dp, bottom = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // رمز مسجد ذهبي وخطان رفيعان على الجانبين
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RuleLine()
                    Icon(
                        Icons.Filled.Mosque, contentDescription = null,
                        tint = Gold, modifier = Modifier.padding(horizontal = Spacing.m).size(26.dp)
                    )
                    RuleLine()
                }
                Spacer(Modifier.height(Spacing.l))
                Text(
                    text = stringResource(R.string.adhan_time_for),
                    color = Color.White.copy(alpha = 0.92f),
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(Spacing.s))
                Text(
                    text = prayerName,
                    color = Color.White,
                    fontFamily = AmiriFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 62.sp,
                    lineHeight = 76.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(Spacing.m))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Outlined.Schedule, contentDescription = null,
                        tint = Gold, modifier = Modifier.size(28.dp)
                    )
                    Spacer(Modifier.width(Spacing.m))
                    Text(
                        text = timeText,
                        color = Color.White,
                        fontWeight = FontWeight.Medium,
                        fontSize = 34.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(Modifier.height(Spacing.xl))
            ClosePill(onClose, Modifier.padding(horizontal = 40.dp))
            Spacer(Modifier.weight(0.20f))
        }
    }
}

@Composable
private fun RuleLine() {
    Box(
        Modifier
            .height(1.dp)
            .width(70.dp)
            .background(Gold.copy(alpha = 0.45f))
    )
}

/** زر إغلاق واحد: تعبئة ذهبية ونص فيروزي داكن مع فاصل رفيع قبل أيقونة X. */
@Composable
private fun ClosePill(onClose: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .background(Gold, RoundedCornerShape(percent = 50))
            .clickable(onClick = onClose)
            .padding(horizontal = 24.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Text(
            text = stringResource(R.string.adhan_dismiss),
            color = AlertTop,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Box(
            Modifier
                .padding(horizontal = 18.dp)
                .width(1.dp)
                .height(26.dp)
                .background(AlertTop.copy(alpha = 0.35f))
        )
        Icon(Icons.Filled.Close, contentDescription = null, tint = AlertTop, modifier = Modifier.size(24.dp))
    }
}

/** بطاقة بقوس علوي مدبب من المنتصف وزوايا سفلية مستديرة. */
private class ArchCardShape(private val cornerPx: Float, private val archPx: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val w = size.width
        val h = size.height
        val r = cornerPx.coerceAtMost(h / 2f)
        val a = archPx.coerceAtMost(h / 2f)
        val p = Path().apply {
            moveTo(0f, h - r)
            lineTo(0f, a)
            cubicTo(w * 0.16f, a * 0.62f, w * 0.33f, 0f, w * 0.5f, 0f)
            cubicTo(w * 0.67f, 0f, w * 0.84f, a * 0.62f, w, a)
            lineTo(w, h - r)
            quadraticBezierTo(w, h, w - r, h)
            lineTo(r, h)
            quadraticBezierTo(0f, h, 0f, h - r)
            close()
        }
        return Outline.Generic(p)
    }
}

/** موجات ناعمة في الأعلى والأسفل تعطي عمقاً للخلفية. */
private fun DrawScope.drawSoftWaves() {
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

/**
 * المسجد والقمر والسحاب، مرسومة بالكامل داخل Compose:
 * لا صورة ولا ملف إضافي، فحجم التطبيق لا يزيد.
 */
@Composable
private fun MosqueScene(modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val horizon = h * 0.80f
        val cx = w * 0.5f

        // هالة القمر
        val moonCenter = Offset(cx, h * 0.19f)
        val moonR = w * 0.045f
        drawCircle(
            Brush.radialGradient(
                colors = listOf(WindowGlow.copy(alpha = 0.30f), Color.Transparent),
                center = moonCenter,
                radius = w * 0.26f
            ),
            radius = w * 0.26f,
            center = moonCenter
        )
        // الهلال: قرص ناقص قرص
        val outer = Path().apply { addOval(Rect(center = moonCenter, radius = moonR)) }
        val inner = Path().apply {
            addOval(Rect(center = Offset(moonCenter.x + moonR * 0.42f, moonCenter.y - moonR * 0.20f), radius = moonR * 0.94f))
        }
        val crescent = Path().apply { op(outer, inner, PathOperation.Difference) }
        drawPath(crescent, MoonColor)

        // سحاب خفيف حول المسجد
        val cloud = Color.White.copy(alpha = 0.07f)
        drawOval(cloud, topLeft = Offset(w * 0.02f, h * 0.30f), size = Size(w * 0.30f, h * 0.09f))
        drawOval(cloud, topLeft = Offset(w * 0.12f, h * 0.34f), size = Size(w * 0.26f, h * 0.07f))
        drawOval(cloud, topLeft = Offset(w * 0.68f, h * 0.29f), size = Size(w * 0.30f, h * 0.09f))
        drawOval(cloud, topLeft = Offset(w * 0.62f, h * 0.35f), size = Size(w * 0.24f, h * 0.07f))

        // توهج عند قاعدة المسجد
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

private fun DrawScope.drawMosque(w: Float, h: Float, cx: Float, horizon: Float) {
    val bodyTop = h * 0.44f
    val bodyW = w * 0.44f
    val bodyLeft = cx - bodyW / 2f

    // جسم المسجد الرئيسي
    drawRect(MosqueBody, topLeft = Offset(bodyLeft, bodyTop), size = Size(bodyW, horizon - bodyTop))

    // القبة الكبيرة: قوس نصف دائري أعلى الجسم
    val domeR = bodyW * 0.34f
    val domeCenterY = bodyTop
    val dome = Path().apply {
        moveTo(cx - domeR, domeCenterY)
        cubicTo(cx - domeR, domeCenterY - domeR * 1.35f, cx + domeR, domeCenterY - domeR * 1.35f, cx + domeR, domeCenterY)
        close()
    }
    drawPath(dome, MosqueLight)
    // طاقم القبة
    drawRect(
        MosqueLight,
        topLeft = Offset(cx - domeR * 0.72f, domeCenterY - domeR * 0.12f),
        size = Size(domeR * 1.44f, domeR * 0.30f)
    )
    // هلال صغير فوق القبة
    drawCircle(MoonColor, radius = w * 0.008f, center = Offset(cx, domeCenterY - domeR * 1.42f))

    // قبتان جانبيتان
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

    // مئذنتان
    listOf(-1f, 1f).forEach { side ->
        val mCx = cx + side * (bodyW / 2f + w * 0.055f)
        val mW = w * 0.032f
        val mTop = h * 0.33f
        drawRect(MosqueLight, topLeft = Offset(mCx - mW / 2f, mTop), size = Size(mW, horizon - mTop))
        // شرفة المئذنة
        drawRect(
            MosqueLight,
            topLeft = Offset(mCx - mW * 0.95f, mTop + (horizon - mTop) * 0.30f),
            size = Size(mW * 1.9f, h * 0.012f)
        )
        // قبة المئذنة
        val mDomeR = mW * 0.75f
        val md = Path().apply {
            moveTo(mCx - mDomeR, mTop)
            cubicTo(mCx - mDomeR, mTop - mDomeR * 1.6f, mCx + mDomeR, mTop - mDomeR * 1.6f, mCx + mDomeR, mTop)
            close()
        }
        drawPath(md, MosqueLight)
        drawCircle(MoonColor, radius = w * 0.005f, center = Offset(mCx, mTop - mDomeR * 1.75f))
    }

    // مدخل مقوّس مضيء في الوسط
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
    drawPath(door, Brush.verticalGradient(
        colors = listOf(WindowGlow, WindowGlow.copy(alpha = 0.35f)),
        startY = doorTop - doorW * 0.5f, endY = horizon
    ))

    // نوافذ مضيئة على جانبَي المدخل
    val winW = bodyW * 0.055f
    val winH = winW * 1.7f
    listOf(0.28f, 0.20f).forEach { off ->
        listOf(-1f, 1f).forEach { side ->
            drawRoundRect(
                WindowGlow.copy(alpha = 0.85f),
                topLeft = Offset(cx + side * bodyW * off - winW / 2f, horizon - winH * 2.4f),
                size = Size(winW, winH),
                cornerRadius = CornerRadius(winW * 0.45f)
            )
        }
    }

    // خط الأرض
    drawRect(
        MosqueDark,
        topLeft = Offset(0f, horizon),
        size = Size(w, h - horizon)
    )
    drawRect(
        Brush.verticalGradient(listOf(WindowGlow.copy(alpha = 0.10f), Color.Transparent), startY = horizon, endY = h),
        topLeft = Offset(0f, horizon),
        size = Size(w, h - horizon)
    )
}

/** أشجار داكنة على الطرفين كما في التصميم. */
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
