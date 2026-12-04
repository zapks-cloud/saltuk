package com.zapks.saltuk.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.zapks.saltuk.R
import com.zapks.saltuk.domain.AlertType
import com.zapks.saltuk.domain.Prayer
import com.zapks.saltuk.ui.*
import com.zapks.saltuk.ui.theme.*

fun prayerIcon(p: Prayer): ImageVector = when (p) {
    Prayer.FAJR -> Icons.Filled.WbTwilight
    Prayer.SUNRISE -> Icons.Filled.WbSunny
    Prayer.DHUHR -> Icons.Filled.LightMode
    Prayer.ASR -> Icons.Filled.WbCloudy
    Prayer.MAGHRIB -> Icons.Filled.NightsStay
    Prayer.ISHA -> Icons.Filled.DarkMode
}

/** الشاشة 4: الرئيسية، مواقيت اليوم والصلاة القادمة مع العد التنازلي. */
@Composable
fun HomeScreen(onChangeCity: () -> Unit, onRefresh: () -> Unit, onNoCity: () -> Unit, vm: HomeViewModel = hiltViewModel()) {
    val ui by vm.ui.collectAsState()
    val ar = isArabic()
    LaunchedEffect(ui) { if (ui is HomeUi.NoCity) onNoCity() }
    Column(Modifier.fillMaxSize()) {
        SaltukTopBar(stringResource(R.string.nav_prayers), actions = {
            IconButton(onClick = onRefresh) { Icon(Icons.Filled.Refresh, stringResource(R.string.common_refresh), tint = Primary) }
        })
        val r = ui as? HomeUi.Ready
        if (r == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Primary) }
            return@Column
        }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.LocationOn, null, tint = Primary, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("${cityName(r.city, ar)}، ${countryName(r.city.countryCode, ar)}", style = MaterialTheme.typography.titleMedium)
                    }
                    AssistChip(onClick = onChangeCity, label = { Text(stringResource(R.string.home_change_city)) },
                        leadingIcon = { Icon(Icons.Filled.EditLocationAlt, null, Modifier.size(18.dp)) })
                }
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.CalendarMonth, null, tint = Outline, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("${hijriString(r.day.date, ar)}  |  ${gregorianString(r.day.date, ar)}", style = MaterialTheme.typography.bodySmall, color = OnSurfaceVariant)
                }
            }
            item {
                Column(
                    Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(Primary, PrimaryContainer)), RoundedCornerShape(24.dp)).padding(20.dp)
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(formatTime(r.nextAt, ar), color = OnPrimaryContainer, style = MaterialTheme.typography.titleMedium)
                        Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.15f)) {
                            Text(stringResource(R.string.home_next_prayer), Modifier.padding(horizontal = 12.dp, vertical = 4.dp), color = Color.White, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(stringResource(prayerNameRes(r.next)), color = Color.White, style = MaterialTheme.typography.headlineMedium)
                    Text(formatCountdown(r.remainingSeconds, ar), color = Color.White, style = MaterialTheme.typography.displayLarge)
                    Text(stringResource(R.string.home_remaining), color = OnPrimaryContainer, style = MaterialTheme.typography.bodySmall)
                }
            }
            item {
                Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(stringResource(R.string.home_today), style = MaterialTheme.typography.titleLarge)
                    Text(stringResource(R.string.home_local_tz), style = MaterialTheme.typography.bodySmall, color = Outline)
                }
            }
            val order = listOf(Prayer.FAJR, Prayer.SUNRISE, Prayer.DHUHR, Prayer.ASR, Prayer.MAGHRIB, Prayer.ISHA)
            items(order.size) { i ->
                val p = order[i]
                val isNext = p == r.next
                val alert = r.settings.alerts.getValue(p)
                Surface(shape = RoundedCornerShape(18.dp), color = if (isNext) SecondaryContainer else Color.White, border = androidx.compose.foundation.BorderStroke(1.dp, OutlineVariant.copy(alpha = 0.5f))) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(prayerIcon(p), null, tint = Primary)
                        Spacer(Modifier.width(12.dp))
                        Text(stringResource(prayerNameRes(p)), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        if (isNext) {
                            Surface(shape = CircleShape, color = Primary) {
                                Text(stringResource(R.string.home_next_badge), Modifier.padding(horizontal = 10.dp, vertical = 2.dp), color = Color.White, style = MaterialTheme.typography.labelSmall)
                            }
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(formatTime(r.day.times.getValue(p), ar), style = MaterialTheme.typography.titleMedium, color = if (isNext) Primary else OnSurface)
                        Spacer(Modifier.width(10.dp))
                        Icon(if (alert.enabled && alert.type != AlertType.SILENT || alert.enabled) Icons.Filled.NotificationsActive else Icons.Filled.NotificationsOff, null, tint = Outline, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
}
