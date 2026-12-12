package com.zapks.saltuk.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zapks.saltuk.R
import com.zapks.saltuk.ui.theme.AmiriFont
import com.zapks.saltuk.domain.Prayer
import com.zapks.saltuk.ui.theme.Spacing

/**
 * شاشة تنبيه وقت الصلاة بملء الشاشة.
 * الشاشة واحدة لكل الثيمات: الثيم يحدد الخلفية والرسم والخط واللون المميز وشكل البطاقة،
 * ووقت الصلاة واسمها وأرقام الإعداد ونظام ٢٤ ساعة والإغلاق بلمسة واحدة في كل الثيمات.
 */
@Composable
fun PrayerAlertScreen(
    theme: AlertTheme,
    prayer: Prayer?,
    prayerName: String,
    timeText: String,
    locked: Boolean = false,
    onClose: () -> Unit
) {
    // ثيم «حسب الصلاة» له تخطيطه الخاص كما في تصميمه: شعار أعلى، بطاقة في النصف السفلي
    if (theme == AlertTheme.DYNAMIC) {
        DynamicAlertScreen(prayer, prayerName, timeText, locked, onClose)
        return
    }
    // المشهد يُبنى من الصلاة نفسها التي بُنِي منها الاسم والوقت
    val spec = theme.spec(prayer)
    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(*spec.gradient.toTypedArray()))
    ) {
        // طبقة زخرفية خاصة ببعض الثيمات (نمط هندسي خفيف مثلاً)
        spec.overlay()

        Column(Modifier.fillMaxSize()) {
            // المشهد يأخذ ما يتبقى بعد البطاقة والزر
            Box(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 140.dp)
                    .weight(1f)
            ) { spec.scene(Modifier.fillMaxSize()) }

            val density = LocalDensity.current
            // حجم اسم الصلاة لا يتأثر بتكبير خط النظام، فلا ينقصّ داخل البطاقة
            val nameSize = (spec.nameSizeSp / density.fontScale.coerceAtLeast(1f)).sp

            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp)
            ) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .background(spec.cardFill, spec.cardShape(density))
                        .then(
                            if (spec.cardBorderWidthDp > 0f)
                                Modifier.border(spec.cardBorderWidthDp.dp, spec.cardBorder, spec.cardShape(density))
                            else Modifier
                        )
                        .padding(start = 24.dp, end = 24.dp, top = 38.dp, bottom = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    // رمز مسجد ولون الثيم المميز وخطان رفيعان على الجانبين
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RuleLine(spec.accent)
                        Icon(
                            Icons.Filled.Mosque, contentDescription = null,
                            tint = spec.accent, modifier = Modifier.padding(horizontal = Spacing.m).size(26.dp)
                        )
                        RuleLine(spec.accent)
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
                        fontFamily = spec.nameFont,
                        fontWeight = spec.nameWeight,
                        fontSize = nameSize,
                        lineHeight = nameSize * 1.45f,
                        maxLines = 1,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(Spacing.m))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Outlined.Schedule, contentDescription = null,
                            tint = spec.accent, modifier = Modifier.size(28.dp)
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
                // خيط الضوء الرقيق على حافة البطاقة السفلية
                Box(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth(0.82f)
                        .height(2.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color.Transparent, spec.accent.copy(alpha = 0.55f), Color.Transparent)
                            )
                        )
                )
            }

            Spacer(Modifier.height(Spacing.xl))
            if (locked) RunningLine(spec.accent, prayerName, Modifier.padding(horizontal = 40.dp))
            else ClosePill(spec.accent, onClose, Modifier.padding(horizontal = 40.dp))
            Spacer(Modifier.height(Spacing.xl))
        }
    }
}

@Composable
private fun RuleLine(accent: Color) {
    Box(
        Modifier
            .height(1.dp)
            .width(70.dp)
            .background(accent.copy(alpha = 0.45f))
    )
}

/** زر إغلاق واحد: تعبئة بلون الثيم المميز ونص داكن، مع فاصل رفيع قبل أيقونة X. */
@Composable
private fun ClosePill(accent: Color, onClose: () -> Unit, modifier: Modifier = Modifier) {
    val label = AlertTop
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .background(accent, RoundedCornerShape(percent = 50))
            .clickable(onClick = onClose)
            .padding(horizontal = 24.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Text(
            text = stringResource(R.string.adhan_stop_alarm),
            color = label,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Box(
            Modifier
                .padding(horizontal = 18.dp)
                .width(1.dp)
                .height(26.dp)
                .background(label.copy(alpha = 0.35f))
        )
        Icon(Icons.Filled.NotificationsOff, contentDescription = null, tint = label, modifier = Modifier.size(22.dp))
    }
}

/**
 * ثيم «حسب الصلاة»: صورة خلفية لكل صلاة (سماء المسجد في ذلك الوقت)،
 * شعار التطبيق في الأعلى، البطاقة في النصف السفلي، وزر «إيقاف الأذان».
 */
@Composable
private fun DynamicAlertScreen(
    prayer: Prayer?,
    prayerName: String,
    timeText: String,
    locked: Boolean,
    onClose: () -> Unit
) {
    val sky = skyFor(prayer)
    val accent = sky.accent
    val dark = Color(0xFF04101A)
    val density = LocalDensity.current
    val nameSize = (58f / density.fontScale.coerceAtLeast(1f)).sp

    Box(Modifier.fillMaxSize().background(dark)) {
        Image(
            painter = painterResource(alertBackground(prayer)),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alignment = Alignment.Center,
            modifier = Modifier.fillMaxSize()
        )
        // تعتيم تدريجي أسفل الصورة ليقرأ النص والبطاقة بوضوح
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        *listOf(
                            0f to Color.Transparent,
                            0.38f to Color.Transparent,
                            0.58f to dark.copy(alpha = 0.55f),
                            0.72f to dark.copy(alpha = 0.88f),
                            1f to dark
                        ).toTypedArray()
                    )
                )
        )

        Column(Modifier.fillMaxSize()) {
            Spacer(Modifier.height(22.dp))
            // شعار التطبيق واسمه
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Image(
                    painter = painterResource(R.drawable.saltuk_logo),
                    contentDescription = null,
                    modifier = Modifier.size(46.dp)
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "SALTUK",
                    color = accent,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 4.sp
                )
            }

            Spacer(Modifier.height(Spacing.xl))
            Spacer(Modifier.weight(1f))

            // البطاقة في النصف السفلي: قوس عريض ضحل ورمزه الصغير في القمة
            val archShape = ArchCardShape(cornerPx = with(density) { 30.dp.toPx() }, archPx = with(density) { 26.dp.toPx() })
            Box(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .background(dark.copy(alpha = 0.55f), archShape)
                        .border(1.dp, accent.copy(alpha = 0.55f), archShape)
                        .padding(start = 22.dp, end = 22.dp, top = 34.dp, bottom = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RuleLine(accent)
                        Spacer(Modifier.width(Spacing.m))
                        Text(
                            text = stringResource(R.string.adhan_time_for),
                            color = Color.White.copy(alpha = 0.95f),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(Modifier.width(Spacing.m))
                        RuleLine(accent)
                    }
                    Spacer(Modifier.height(Spacing.s))
                    Text(
                        text = prayerName,
                        color = Color.White,
                        fontFamily = AmiriFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = nameSize,
                        lineHeight = nameSize * 1.45f,
                        maxLines = 1,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(Spacing.s))
                    // الوقت داخل كبسولة داكنة مع أيقونة ساعة
                    Row(
                        Modifier
                            .background(dark.copy(alpha = 0.75f), RoundedCornerShape(percent = 50))
                            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(percent = 50))
                            .padding(horizontal = 18.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.Schedule, null, tint = accent, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(Spacing.s))
                        Text(timeText, color = Color.White, fontWeight = FontWeight.Medium, fontSize = 26.sp)
                    }
                }
                // زخرفة صغيرة في قمة القوس
                Box(
                    Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 2.dp)
                        .size(8.dp)
                        .rotate(45f)
                        .background(accent)
                )
            }

            Spacer(Modifier.height(18.dp))
            if (locked) {
                RunningLine(accent, prayerName, Modifier.padding(horizontal = 32.dp))
                Spacer(Modifier.weight(0.16f))
                return@Column
            }
            // زر واحد يوقف الأذان ويغلق الصفحة
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 32.dp)
                    .heightIn(min = 58.dp)
                    .background(accent, RoundedCornerShape(percent = 50))
                    .clickable(onClick = onClose),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = stringResource(R.string.adhan_stop_alarm),
                    color = dark,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.width(Spacing.s))
                Icon(Icons.Filled.NotificationsOff, null, tint = dark, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.height(Spacing.xl))
        }
    }
}

/** سطر غير تفاعلي أثناء القفل: «الأذان جارٍ» مع اسم الصلاة، بدل زر الإيقاف. */
@Composable
private fun RunningLine(accent: Color, prayerName: String, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().heightIn(min = 58.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Filled.NotificationsActive, null, tint = accent, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(Spacing.s))
        Text(
            text = stringResource(R.string.adhan_running) + " · " + prayerName,
            color = Color.White.copy(alpha = 0.92f),
            style = MaterialTheme.typography.titleMedium
        )
    }
}
