package com.zapks.saltuk.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.hilt.navigation.compose.hiltViewModel
import com.zapks.saltuk.R
import com.zapks.saltuk.domain.DayTimes
import com.zapks.saltuk.domain.Prayer
import com.zapks.saltuk.domain.PrayerCalculator
import com.zapks.saltuk.ui.*
import com.zapks.saltuk.ui.theme.*
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.temporal.TemporalAdjusters

private val cols = listOf(Prayer.FAJR, Prayer.SUNRISE, Prayer.DHUHR, Prayer.ASR, Prayer.MAGHRIB, Prayer.ISHA)

/** الشاشة 5: جدول أسبوعي أو شهري بصفوف داكنة وتمييز فيروزي لليوم الحالي. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TimetableScreen(onNoCity: () -> Unit, vm: SettingsViewModel = hiltViewModel()) {
    val city by vm.city.collectAsState()
    val s by vm.settings.collectAsState()
    val ar = isArabic()
    val c = city
    LaunchedEffect(c) { if (c == null) { kotlinx.coroutines.delay(400); if (vm.city.value == null) onNoCity() } }
    var monthly by rememberSaveable { mutableStateOf(false) }
    var anchor by rememberSaveable { mutableStateOf<LocalDate?>(null) }
    var detailIndex by remember { mutableStateOf<Int?>(null) }
    Column(Modifier.fillMaxSize().background(MintBg)) {
        SaltukTopBar(stringResource(R.string.tt_title))
        if (c == null) return@Column
        val zone = PrayerCalculator.zone(s, c)
        val today = ZonedDateTime.now(zone).toLocalDate()
        val base = anchor ?: today
        val start = if (monthly) base.withDayOfMonth(1) else base.with(TemporalAdjusters.previousOrSame(DayOfWeek.SATURDAY))
        val length = if (monthly) start.lengthOfMonth() else 7
        val days: List<DayTimes> = remember(c, s, start, length) { (0 until length).map { PrayerCalculator.compute(c, s, start.plusDays(it.toLong())) } }
        // بطاقة التحكم العلوية الداكنة
        DarkCard(Modifier.padding(horizontal = 16.dp)) {
            if (anchor != null) {
                // زر عودة سريع إلى الفترة الحالية
                TextButton(onClick = { anchor = null }, modifier = Modifier.align(Alignment.End)) {
                    Text(stringResource(R.string.tt_today), color = GoldLight)
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                FilterChip(
                    selected = !monthly, onClick = { monthly = false }, label = { Text(stringResource(R.string.tt_week)) },
                    colors = FilterChipDefaults.filterChipColors(containerColor = Color.Transparent, labelColor = Color.White, selectedContainerColor = Teal, selectedLabelColor = Color.White),
                    border = FilterChipDefaults.filterChipBorder(borderColor = Color.White.copy(alpha = 0.3f), selectedBorderColor = Teal, enabled = true, selected = !monthly)
                )
                Spacer(Modifier.width(8.dp))
                FilterChip(
                    selected = monthly, onClick = { monthly = true }, label = { Text(stringResource(R.string.tt_month)) },
                    colors = FilterChipDefaults.filterChipColors(containerColor = Color.Transparent, labelColor = Color.White, selectedContainerColor = Teal, selectedLabelColor = Color.White),
                    border = FilterChipDefaults.filterChipBorder(borderColor = Color.White.copy(alpha = 0.3f), selectedBorderColor = Teal, enabled = true, selected = monthly)
                )
            }
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                IconButton(onClick = { anchor = if (monthly) start.minusMonths(1) else start.minusDays(7) }) {
                    Icon(chevronBack(), stringResource(R.string.tt_prev), tint = MaterialTheme.colorScheme.onSurface)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        if (monthly) gregorianString(start, ar, "MMMM yyyy") else "${gregorianString(start, ar, "d MMM")} - ${gregorianString(start.plusDays(6), ar, "d MMM yyyy")}",
                        style = MaterialTheme.typography.titleMedium, color = Color.White
                    )
                    // في العرض الشهري: نطاق الشهرين الهجريين اللذين يغطيهما الشهر الميلادي
                    val hijriLabel = if (monthly) {
                        val a = hijriDayMonth(start, ar).substringAfter(' ')
                        val b = hijriDayMonth(start.plusDays(length - 1L), ar).substringAfter(' ')
                        val year = hijriYear(start, ar)
                        if (a == b) "$a $year" else "$a – $b $year"
                    } else hijriString(start, ar)
                    Text(hijriLabel, style = MaterialTheme.typography.bodySmall, color = GoldLight)
                }
                IconButton(onClick = { anchor = if (monthly) start.plusMonths(1) else start.plusDays(7) }) {
                    Icon(chevronForward(), stringResource(R.string.tt_next), tint = MaterialTheme.colorScheme.onSurface)
                }
            }
        }
        Text(stringResource(R.string.tt_tap_hint), style = MaterialTheme.typography.bodySmall, color = MutedText, modifier = Modifier.padding(16.dp))
        // رأس الجدول
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp).background(DarkCardAlt, RoundedCornerShape(14.dp)).border(1.dp, CardLine, RoundedCornerShape(14.dp)).padding(vertical = 9.dp)) {
            Text(stringResource(R.string.tt_day), Modifier.weight(1.3f), style = MaterialTheme.typography.labelMedium, color = MutedTextStrong, textAlign = TextAlign.Center)
            cols.forEach { Text(stringResource(prayerNameRes(it)), Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, color = MutedTextStrong, textAlign = TextAlign.Center, maxLines = 1) }
        }
        if (!com.zapks.saltuk.ui.TimeFormatState.use24) {
            // صيغة الوقت معلنة في الرأس لأن الأعمدة تعرض الأرقام وحدها
            Text(stringResource(R.string.tt_12h_note), style = MaterialTheme.typography.labelSmall, color = MutedText,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
        }
        Spacer(Modifier.height(6.dp))
        LazyColumn(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(days.size) { i ->
                val d = days[i]
                val isToday = d.date == today
                Row(
                    Modifier.fillMaxWidth()
                        .background(if (isToday) DeepTeal else DarkCard, RoundedCornerShape(14.dp))
                        .then(if (isToday) Modifier.border(1.5.dp, Gold, RoundedCornerShape(14.dp)) else Modifier)
                        .clickable { detailIndex = i }.padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1.3f), horizontalAlignment = Alignment.CenterHorizontally) {
                        // اليوم الحالي: اسم اليوم ذهبي وإطار ذهبي حول الصف
                        Text(gregorianString(d.date, ar, "EEE"), style = MaterialTheme.typography.labelMedium,
                            color = if (isToday) GoldBright else Color.White,
                            fontWeight = if (isToday) androidx.compose.ui.text.font.FontWeight.Bold else null)
                        Text(gregorianString(d.date, ar, "d/M"), style = MaterialTheme.typography.bodySmall,
                            color = if (isToday) Color.White else MutedText)
                    }
                    cols.forEach { p ->
                        Text(
                            formatTime(d.times.getValue(p), ar).substringBefore(' '), Modifier.weight(1f),
                            style = MaterialTheme.typography.bodySmall,
                            // لون واحد لكل الأوقات: لا تمييز ذهبي بلا سبب
                            color = if (isToday) GoldBright else MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center, maxLines = 1
                        )
                    }
                }
            }
        }
        detailIndex?.let { start0 ->
            DayDetailDialog(days, start0, ar, today) { detailIndex = null }
        }
    }
}

/** تفاصيل يوم واحد مع التمرير الأفقي بين الأيام. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DayDetailDialog(days: List<DayTimes>, startIndex: Int, ar: Boolean, today: LocalDate, onClose: () -> Unit) {
    val pager = rememberPagerState(initialPage = startIndex) { days.size }
    val scope = rememberCoroutineScope()
    Dialog(onDismissRequest = onClose) {
        Surface(shape = RoundedCornerShape(24.dp), color = DarkCard) {
            Column(Modifier.padding(16.dp)) {
                HorizontalPager(pager) { page ->
                    val d = days[page]
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(gregorianString(d.date, ar), style = MaterialTheme.typography.titleLarge, color = InkText)
                        Text(hijriString(d.date, ar), style = MaterialTheme.typography.bodyMedium, color = MutedText)
                        if (d.date == today) GoldChip(stringResource(R.string.tt_today), Modifier.padding(top = 6.dp))
                        Spacer(Modifier.height(12.dp))
                        cols.forEach { p ->
                            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                IconCircle(prayerIcon(p), size = 34.dp)
                                Spacer(Modifier.width(10.dp))
                                Text(stringResource(prayerNameRes(p)), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, color = InkText)
                                Text(formatTime(d.times.getValue(p), ar), style = MaterialTheme.typography.titleMedium, color = GoldLight)
                            }
                            HorizontalDivider(color = MintLine)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    IconButton(enabled = pager.currentPage > 0, onClick = { scope.launch { pager.animateScrollToPage(pager.currentPage - 1) } }) {
                        Icon(chevronBack(), stringResource(R.string.tt_prev), tint = Teal)
                    }
                    TextButton(onClick = onClose) { Text(stringResource(R.string.tt_close), color = Teal) }
                    IconButton(enabled = pager.currentPage < days.size - 1, onClick = { scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } }) {
                        Icon(chevronForward(), stringResource(R.string.tt_next), tint = Teal)
                    }
                }
            }
        }
    }
}
