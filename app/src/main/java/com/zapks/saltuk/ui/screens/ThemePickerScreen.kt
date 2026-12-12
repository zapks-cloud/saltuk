package com.zapks.saltuk.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zapks.saltuk.R
import com.zapks.saltuk.domain.Prayer
import com.zapks.saltuk.ui.prayerNameRes
import com.zapks.saltuk.ui.theme.Gold

/**
 * منتقي الثيمات بملء الشاشة: صفحة لكل ثيم، وكل صفحة هي شاشة الأذان الحقيقية
 * نفسها معروضة بالبيانات الفعلية للصلاة القادمة — بلا صور مصغّرة ولا نسخة ثانية
 * من الشاشة، فما يراه هو نفسه ما سيحصل عليه.
 */
@Composable
fun ThemePickerScreen(
    current: AlertTheme,
    prayerName: String,
    timeText: String,
    nextPrayer: Prayer,
    times: Map<Prayer, String> = emptyMap(),
    onPick: (AlertTheme) -> Unit,
    onClose: () -> Unit
) {
    val themes = AlertTheme.values()
    val pager = rememberPagerState(pageCount = { themes.size })
    // صلاة المعاينة في الثيم الديناميكي، مشتركة بين الصفحة وشريط الأزرار
    var previewPrayer by remember { mutableIntStateOf(nextPrayer.ordinal) }

    Box(Modifier.fillMaxSize().background(Color(0xFF05121A))) {
        HorizontalPager(state = pager, modifier = Modifier.fillMaxSize()) { page ->
            val theme = themes[page]
            // الصلاة المعروضة في المعاينة: القادمة، أو ما يختاره المستخدم في ثيم «حسب الصلاة»
            val shown = if (theme == AlertTheme.DYNAMIC) Prayer.values()[previewPrayer] else nextPrayer
            Box(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxSize().padding(bottom = if (theme == AlertTheme.DYNAMIC) 176.dp else 124.dp)) {
                    PrayerAlertScreen(
                        theme = theme,
                        prayer = shown,
                        prayerName = if (theme == AlertTheme.DYNAMIC) stringResource(prayerNameRes(shown)) else prayerName,
                        timeText = times[shown] ?: timeText,
                        locked = false,
                        onClose = {}
                    )
                }
            }
        }

        // اسم الثيم أعلى الصفحة وزر الرجوع بلا حفظ
        Row(
            Modifier.fillMaxWidth().padding(top = 28.dp, start = 12.dp, end = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onClose) {
                Icon(Icons.Filled.Close, stringResource(R.string.common_back), tint = Color.White)
            }
            Text(
                text = stringResource(themes[pager.currentPage].nameRes),
                modifier = Modifier.weight(1f),
                color = Color.White,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.width(48.dp))
        }

        // شريط التحكم السفلي: أزرار الصلوات في الثيم الديناميكي، ثم المؤشر ثم زر الاختيار
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(Color(0xFF04101A).copy(alpha = 0.94f))
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (themes[pager.currentPage] == AlertTheme.DYNAMIC) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf(Prayer.FAJR, Prayer.DHUHR, Prayer.ASR, Prayer.MAGHRIB, Prayer.ISHA).forEach { p ->
                        val selected = Prayer.values().indexOf(p) == previewPrayer
                        Surface(
                            shape = RoundedCornerShape(percent = 50),
                            color = if (selected) Gold else Color.White.copy(alpha = 0.10f),
                            modifier = Modifier.weight(1f).clickable { previewPrayer = Prayer.values().indexOf(p) }
                        ) {
                            Text(
                                text = stringResource(prayerNameRes(p)),
                                modifier = Modifier.padding(vertical = 8.dp),
                                color = if (selected) Color(0xFF04101A) else Color.White,
                                style = MaterialTheme.typography.labelMedium,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.theme_dynamic_note),
                    color = Color.White.copy(alpha = 0.72f),
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(8.dp))
            }

            // مؤشر الصفحات
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                repeat(themes.size) { i ->
                    Box(
                        Modifier
                            .size(if (i == pager.currentPage) 9.dp else 7.dp)
                            .background(
                                if (i == pager.currentPage) Gold else Color.White.copy(alpha = 0.30f),
                                CircleShape
                            )
                    )
                }
            }
            Spacer(Modifier.height(10.dp))

            val isCurrent = themes[pager.currentPage] == current
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 54.dp)
                    .background(
                        if (isCurrent) Color.White.copy(alpha = 0.12f) else Gold,
                        RoundedCornerShape(percent = 50)
                    )
                    .clickable(enabled = !isCurrent) { onPick(themes[pager.currentPage]) },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = stringResource(if (isCurrent) R.string.theme_current else R.string.theme_choose),
                    color = if (isCurrent) Color.White.copy(alpha = 0.75f) else Color(0xFF04101A),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
