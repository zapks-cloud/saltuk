package com.zapks.saltuk.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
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

/** الشاشة 5: جدول أسبوعي أو شهري مع تفاصيل اليوم بالتمرير بين الأيام. */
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
    Column(Modifier.fillMaxSize()) {
        SaltukTopBar(stringResource(R.string.tt_title))
        if (c == null) return@Column
        val zone = PrayerCalculator.zone(s, c)
        val today = ZonedDateTime.now(zone).toLocalDate()
        val base = anchor ?: today
        val start = if (monthly) base.withDayOfMonth(1) else base.with(TemporalAdjusters.previousOrSame(DayOfWeek.SATURDAY))
        val length = if (monthly) start.lengthOfMonth() else 7
        val days: List<DayTimes> = remember(c, s, start, length) { (0 until length).map { PrayerCalculator.compute(c, s, start.plusDays(it.toLong())) } }
        Column(Modifier.padding(horizontal = 16.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                FilterChip(selected = !monthly, onClick = { monthly = false }, label = { Text(stringResource(R.string.tt_week)) })
                Spacer(Modifier.width(8.dp))
                FilterChip(selected = monthly, onClick = { monthly = true }, label = { Text(stringResource(R.string.tt_month)) })
            }
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                IconButton(onClick = { anchor = if (monthly) start.minusMonths(1) else start.minusDays(7) }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, stringResource(R.string.tt_prev))
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        if (monthly) gregorianString(start, ar, "MMMM yyyy") else "${gregorianString(start, ar, "d MMM")} - ${gregorianString(start.plusDays(6), ar, "d MMM yyyy")}",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(hijriString(start, ar), style = MaterialTheme.typography.bodySmall, color = OnSurfaceVariant)
                }
                IconButton(onClick = { anchor = if (monthly) start.plusMonths(1) else start.plusDays(7) }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, stringResource(R.string.tt_next))
                }
            }
            Text(stringResource(R.string.tt_tap_hint), style = MaterialTheme.typography.bodySmall, color = Outline)
            Spacer(Modifier.height(8.dp))
        }
        // رأس الجدول
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp).background(SurfaceContainer, RoundedCornerShape(12.dp)).padding(vertical = 8.dp)) {
            Text(stringResource(R.string.tt_day), Modifier.weight(1.3f), style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
            cols.forEach { Text(stringResource(prayerNameRes(it)), Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center, maxLines = 1) }
        }
        LazyColumn(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(days.size) { i ->
                val d = days[i]
                val isToday = d.date == today
                Row(
                    Modifier.fillMaxWidth().background(if (isToday) SecondaryContainer else Color.White, RoundedCornerShape(12.dp))
                        .clickable { detailIndex = i }.padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1.3f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(gregorianString(d.date, ar, "EEE"), style = MaterialTheme.typography.labelMedium, color = if (isToday) Primary else OnSurface)
                        Text(gregorianString(d.date, ar, "d/M"), style = MaterialTheme.typography.bodySmall, color = OnSurfaceVariant)
                    }
                    cols.forEach {
                        Text(formatTime(d.times.getValue(it), ar).substringBefore(' '), Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center, maxLines = 1)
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
        Surface(shape = RoundedCornerShape(24.dp), color = Surface) {
            Column(Modifier.padding(16.dp)) {
                HorizontalPager(pager) { page ->
                    val d = days[page]
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(gregorianString(d.date, ar), style = MaterialTheme.typography.titleLarge, color = Primary)
                        Text(hijriString(d.date, ar), style = MaterialTheme.typography.bodyMedium, color = OnSurfaceVariant)
                        if (d.date == today) Text(stringResource(R.string.tt_today), style = MaterialTheme.typography.labelMedium, color = Tertiary)
                        Spacer(Modifier.height(12.dp))
                        cols.forEach { p ->
                            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(stringResource(prayerNameRes(p)), style = MaterialTheme.typography.titleMedium)
                                Text(formatTime(d.times.getValue(p), ar), style = MaterialTheme.typography.titleMedium, color = Primary)
                            }
                            HorizontalDivider(color = OutlineVariant.copy(alpha = 0.4f))
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    IconButton(enabled = pager.currentPage > 0, onClick = { scope.launch { pager.animateScrollToPage(pager.currentPage - 1) } }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, stringResource(R.string.tt_prev))
                    }
                    TextButton(onClick = onClose) { Text(stringResource(R.string.tt_close), color = Primary) }
                    IconButton(enabled = pager.currentPage < days.size - 1, onClick = { scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, stringResource(R.string.tt_next))
                    }
                }
            }
        }
    }
}
