package com.zapks.saltuk.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.zapks.saltuk.R
import com.zapks.saltuk.domain.Prayer
import com.zapks.saltuk.ui.prayerNameRes
import com.zapks.saltuk.ui.theme.Gold

/** مقاس مرجعي ثابت تُرسم عليه المعاينة ثم تُقاس إلى مساحة الصفحة، مثل شاشة هاتف حقيقية. */
private val REF_WIDTH = 360.dp
private val REF_HEIGHT = 760.dp

/**
 * منتقي الثيمات بملء الشاشة: صفحة لكل ثيم، وكل صفحة هي شاشة الأذان الحقيقية
 * مرسومة بمقاس مرجعي ثابت ثم مصغّرة لتلائم الصفحة، فلا يتغيّر تناسبها ولا تُقصّ نصوصها.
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
    var previewPrayer by remember { mutableIntStateOf(nextPrayer.ordinal) }
    val page = pager.currentPage
    val dynamicPage = themes[page] == AlertTheme.DYNAMIC
    val isCurrent = themes[page] == current

    Box(Modifier.fillMaxSize().background(Color(0xFF04101A))) {
        // مساحة المعاينة: البطاقة السفلية محجوزة دائماً، والمعاينة تُقاس لما تبقّى
        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .padding(top = 64.dp)
                .padding(bottom = if (dynamicPage) 196.dp else 132.dp)
        ) {
            val scale = minOf(maxWidth.value / REF_WIDTH.value, maxHeight.value / REF_HEIGHT.value)
            HorizontalPager(state = pager, modifier = Modifier.fillMaxSize()) { i ->
                val theme = themes[i]
                val shown = if (theme == AlertTheme.DYNAMIC) Prayer.values()[previewPrayer] else nextPrayer
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Box(
                        Modifier
                            .size(REF_WIDTH, REF_HEIGHT)
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                transformOrigin = TransformOrigin(0.5f, 0.5f)
                            }
                            .background(Color(0xFF04101A))
                    ) {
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
        }

        // الشريط العلوي: زر الرجوع واسم الثيم خارج المعاينة تماماً
        Row(
            Modifier
                .fillMaxWidth()
                .background(Color(0xFF04101A))
                .statusBarsPadding()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onClose) {
                Icon(Icons.Filled.Close, stringResource(R.string.common_back), tint = Color.White)
            }
            Text(
                text = stringResource(themes[page].nameRes),
                modifier = Modifier.weight(1f),
                color = Color.White,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.width(48.dp))
        }

        // اللوحة السفلية: أزرار الصلوات (الثيم الديناميكي)، ثم النقاط، ثم الزر — مثبتة فوق شريط النظام
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(Color(0xFF04101A))
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (dynamicPage) {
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
                                modifier = Modifier.padding(vertical = 7.dp),
                                color = if (selected) Color(0xFF04101A) else Color.White,
                                style = MaterialTheme.typography.labelMedium,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
                Spacer(Modifier.height(5.dp))
                Text(
                    text = stringResource(R.string.theme_dynamic_note),
                    color = Color.White.copy(alpha = 0.72f),
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(7.dp))
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                repeat(themes.size) { i ->
                    Box(
                        Modifier
                            .size(if (i == page) 9.dp else 7.dp)
                            .background(if (i == page) Gold else Color.White.copy(alpha = 0.30f), CircleShape)
                    )
                }
            }
            Spacer(Modifier.height(8.dp))

            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .background(
                        if (isCurrent) Color.White.copy(alpha = 0.12f) else Gold,
                        RoundedCornerShape(percent = 50)
                    )
                    .clickable(enabled = !isCurrent) { onPick(themes[page]) },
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
