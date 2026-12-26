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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zapks.saltuk.R
import com.zapks.saltuk.domain.Prayer
import com.zapks.saltuk.ui.theme.AppFont
import com.zapks.saltuk.ui.theme.Spacing

/**
 * شاشة تنبيه وقت الصلاة بملء الشاشة: صورة خلفية للسماء في وقت الصلاة نفسها،
 * شعار التطبيق في الأعلى، البطاقة في النصف السفلي، وزر «إيقاف الأذان» تحته مباشرة.
 * الزر ظاهر دائماً في كل الحالات؛ لا يوجد أي إعداد يخفيه.
 * ترتيب النصف السفلي: اسم الصلاة، ثم الزر، ثم كبسولة الوقت الصغيرة أسفله.
 */
@Composable
fun PrayerAlertScreen(
    prayer: Prayer?,
    prayerName: String,
    timeText: String,
    cityText: String? = null,
    dateText: String? = null,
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
        // تعتيم متدرّج من منتصف الشاشة إلى أسفلها، فيُقرأ النص على أي صورة سماء
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        *listOf(
                            0.00f to Color.Transparent,
                            0.44f to Color.Transparent,
                            0.56f to dark.copy(alpha = 0.38f),
                            0.68f to dark.copy(alpha = 0.74f),
                            0.82f to dark.copy(alpha = 0.92f),
                            1.00f to dark
                        ).toTypedArray()
                    )
                )
        )

        // المحتوى يبتعد عن شريط الحالة وشريط التنقل، والصورة وحدها تصل إلى الحافتين
        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
        ) {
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
                    // الاسم المعتمد إنجليزياً: SALATUK (صحّحه زيد سابقاً)
                    text = stringResource(R.string.app_name_en),
                    color = accent,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 4.sp
                )
            }

            Spacer(Modifier.height(Spacing.xl))
            Spacer(Modifier.weight(1f))

            // البطاقة: سطر «حان الآن وقت الصلاة» ثم اسم الصلاة، ولا شيء بعده حتى الزر
            val archShape = ArchCardShape(cornerPx = with(density) { 30.dp.toPx() }, archPx = with(density) { 26.dp.toPx() })
            Box(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .background(dark.copy(alpha = 0.58f), archShape)
                        .border(1.dp, accent.copy(alpha = sky.borderAlpha), archShape)
                        .padding(start = 22.dp, end = 22.dp, top = 34.dp, bottom = 24.dp),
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
                        fontFamily = AppFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = nameSize,
                        lineHeight = nameSize * 1.3f,
                        maxLines = 1,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(10.dp))
                    // الوقت تحت اسم الصلاة، ثم المدينة والتاريخ الهجري بخط صغير
                    TimeCapsule(accent, timeText)
                    if (!cityText.isNullOrBlank() || !dateText.isNullOrBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            listOfNotNull(cityText?.takeIf { it.isNotBlank() }, dateText?.takeIf { it.isNotBlank() }).joinToString(" · "),
                            color = Color.White.copy(alpha = 0.72f),
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.Center
                        )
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

            Spacer(Modifier.height(16.dp))
            // الزر آخر عنصر في الشاشة
            StopButton(accent, onClose, Modifier.padding(horizontal = 32.dp))
            Spacer(Modifier.height(Spacing.xl))
        }
    }
}

@Composable
private fun RuleLine(accent: Color) {
    Box(Modifier.height(1.dp).width(70.dp).background(accent.copy(alpha = 0.45f)))
}

/** زر واحد يوقف الأذان ويغلق الصفحة، بنفس الشكل في كل الشاشات. */
@Composable
private fun StopButton(accent: Color, onClose: () -> Unit, modifier: Modifier = Modifier) {
    val label = Color(0xFF04101A)
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .background(accent, RoundedCornerShape(percent = 50))
            .clickable(onClick = onClose),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Text(
            text = stringResource(R.string.adhan_stop_alarm),
            color = label,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.width(Spacing.s))
        Icon(Icons.Filled.NotificationsOff, null, tint = label, modifier = Modifier.size(22.dp))
    }
}

/** وقت الصلاة في كبسولة صغيرة هادئة تحت الزر. */
@Composable
private fun TimeCapsule(accent: Color, timeText: String) {
    Row(
        Modifier
            .background(Color(0xFF04101A).copy(alpha = 0.62f), RoundedCornerShape(percent = 50))
            .border(1.dp, accent.copy(alpha = 0.28f), RoundedCornerShape(percent = 50))
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Outlined.Schedule, null, tint = accent.copy(alpha = 0.85f), modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(
            timeText,
            color = Color.White.copy(alpha = 0.88f),
            fontWeight = FontWeight.Medium,
            fontSize = 15.sp
        )
    }
}
