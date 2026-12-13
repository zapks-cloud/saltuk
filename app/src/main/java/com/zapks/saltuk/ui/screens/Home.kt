package com.zapks.saltuk.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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

/** الشاشة 4: الرئيسية، بطاقة داكنة للصلاة القادمة وقائمة مواقيت اليوم بنمط التصميم الجديد. */
@Composable
fun HomeScreen(onChangeCity: () -> Unit, onRefresh: () -> Unit, onNoCity: () -> Unit, vm: HomeViewModel = hiltViewModel()) {
    val ui by vm.ui.collectAsState()
    val ar = isArabic()
    LaunchedEffect(ui) { if (ui is HomeUi.NoCity) onNoCity() }
    Column(Modifier.fillMaxSize().background(MintBg)) {
        SaltukTopBar(stringResource(R.string.nav_prayers), actions = {
            Surface(shape = CircleShape, color = DarkCard, border = androidx.compose.foundation.BorderStroke(1.dp, CardLine), modifier = Modifier.padding(end = 12.dp).size(40.dp)) {
                IconButton(onClick = onRefresh) { Icon(Icons.Filled.Refresh, stringResource(R.string.common_refresh), tint = InkText) }
            }
        })
        val r = ui as? HomeUi.Ready
        if (r == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Teal) }
            return@Column
        }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(Spacing.page), verticalArrangement = Arrangement.spacedBy(Spacing.cardGap)) {
            // البطاقة الداكنة الرئيسية: المدينة والتاريخ والصلاة القادمة
            item {
                DarkCard {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.LocationOn, null, tint = GoldLight, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("${cityName(r.city, ar)}، ${countryName(r.city.countryCode, ar)}", style = MaterialTheme.typography.titleSmall, color = Color.White)
                        }
                        Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.12f), onClick = onChangeCity) {
                            Text(stringResource(R.string.home_change_city), Modifier.padding(horizontal = 12.dp, vertical = 5.dp), color = GoldLight, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("${gregorianString(r.day.date, ar)}  ·  ${hijriString(r.day.date, ar)}", style = MaterialTheme.typography.bodySmall, color = OnDarkMuted)
                    Spacer(Modifier.height(18.dp))
                    // التسلسل: اسم الصلاة الأكبر، ثم العدّ التنازلي، ثم الوقت
                    Column(Modifier.fillMaxWidth()) {
                        Text(stringResource(prayerNameRes(r.next)), color = Color.White, style = MaterialTheme.typography.displayLarge)
                        Spacer(Modifier.height(Spacing.xs))
                        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                            // العدّاد أبيض ناصع وثقيل، لا رمادي
                            Text(formatCountdown(r.remainingSeconds, ar), color = Color.White,
                                style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, fontSize = 32.sp)
                            Text(stringResource(R.string.home_remaining), color = MutedTextStrong, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(bottom = 5.dp))
                        }
                        Spacer(Modifier.height(Spacing.xs))
                        Text(formatTime(r.nextAt, ar), color = Gold, style = MaterialTheme.typography.titleLarge)
                    }
                }
            }
            // ترويسة مواقيت اليوم
            item {
                Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.home_today), style = MaterialTheme.typography.titleLarge, color = InkText)
                    Text(stringResource(R.string.home_local_tz), style = MaterialTheme.typography.bodySmall, color = MutedTextStrong)
                }
            }
            val order = listOf(Prayer.FAJR, Prayer.SUNRISE, Prayer.DHUHR, Prayer.ASR, Prayer.MAGHRIB, Prayer.ISHA)
            items(order.size) { i ->
                val p = order[i]
                val isNext = p == r.next
                val alert = r.settings.alerts.getValue(p)
                val bg = if (isNext) Teal else DarkCard
                val nameColor = Color.White
                val timeColor = if (isNext) Color.White else GoldBright
                val bellOn = alert.enabled
                val alertLabel = stringResource(R.string.home_alert_for, stringResource(prayerNameRes(p)))
                Surface(shape = RoundedCornerShape(20.dp), color = bg) {
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 56.dp)
                            // الصف كله هدف لمس (48dp على الأقل) يبدّل التنبيه
                            .toggleable(value = bellOn, role = Role.Switch, onValueChange = { vm.setAlert(p, it) })
                            .semantics { contentDescription = alertLabel }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isNext) {
                            // شريط لون يميّز الصلاة القادمة
                            Box(Modifier.width(4.dp).height(32.dp).background(Gold, CircleShape))
                            Spacer(Modifier.width(Spacing.s))
                        }
                        IconCircle(prayerIcon(p), tint = if (isNext) Teal else DeepTeal, bg = Color.White, size = 40.dp)
                        Spacer(Modifier.width(12.dp))
                        Text(stringResource(prayerNameRes(p)), style = MaterialTheme.typography.titleMedium, color = nameColor, modifier = Modifier.weight(1f))
                        if (isNext) {
                            Surface(shape = CircleShape, color = Gold) {
                                Text(stringResource(R.string.home_next_badge), Modifier.padding(horizontal = 10.dp, vertical = 3.dp), color = DarkCard, style = MaterialTheme.typography.labelSmall)
                            }
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(formatTime(r.day.times.getValue(p), ar), style = MaterialTheme.typography.titleMedium, color = timeColor)
                        Spacer(Modifier.width(10.dp))
                        Switch(
                            checked = bellOn, onCheckedChange = null,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = DarkCard, checkedTrackColor = Gold,
                                uncheckedThumbColor = OnDarkMuted, uncheckedTrackColor = Color.Transparent, uncheckedBorderColor = OnDarkMuted
                            )
                        )
                    }
                }
            }
        }
    }
}
