package com.zapks.saltuk.ui.screens

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.batoulapps.adhan.CalculationMethod
import com.batoulapps.adhan.HighLatitudeRule
import com.zapks.saltuk.R
import com.zapks.saltuk.data.SettingsRepository
import com.zapks.saltuk.domain.AlertType
import com.zapks.saltuk.domain.Prayer
import com.zapks.saltuk.domain.PrayerCalculator
import com.zapks.saltuk.ui.*
import com.zapks.saltuk.ui.theme.*
import java.time.ZoneId
import java.util.Locale

fun methodNameRes(m: CalculationMethod): Int = when (m) {
    CalculationMethod.UMM_AL_QURA -> R.string.method_UMM_AL_QURA
    CalculationMethod.MUSLIM_WORLD_LEAGUE -> R.string.method_MUSLIM_WORLD_LEAGUE
    CalculationMethod.EGYPTIAN -> R.string.method_EGYPTIAN
    CalculationMethod.KARACHI -> R.string.method_KARACHI
    CalculationMethod.NORTH_AMERICA -> R.string.method_NORTH_AMERICA
    CalculationMethod.DUBAI -> R.string.method_DUBAI
    CalculationMethod.KUWAIT -> R.string.method_KUWAIT
    CalculationMethod.QATAR -> R.string.method_QATAR
    CalculationMethod.SINGAPORE -> R.string.method_SINGAPORE
    CalculationMethod.MOON_SIGHTING_COMMITTEE -> R.string.method_MOON_SIGHTING_COMMITTEE
    else -> R.string.method_MUSLIM_WORLD_LEAGUE
}

private fun hlNameRes(r: HighLatitudeRule) = when (r) {
    HighLatitudeRule.MIDDLE_OF_THE_NIGHT -> R.string.hl_middle
    HighLatitudeRule.SEVENTH_OF_THE_NIGHT -> R.string.hl_seventh
    else -> R.string.hl_twilight
}

private val methods = listOf(
    CalculationMethod.UMM_AL_QURA, CalculationMethod.MUSLIM_WORLD_LEAGUE, CalculationMethod.EGYPTIAN, CalculationMethod.KARACHI,
    CalculationMethod.NORTH_AMERICA, CalculationMethod.DUBAI, CalculationMethod.KUWAIT, CalculationMethod.QATAR,
    CalculationMethod.SINGAPORE, CalculationMethod.MOON_SIGHTING_COMMITTEE
)

@Composable
private fun NavRow(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, onClick: () -> Unit) {
    SoftCard(Modifier.clickable(onClick = onClick)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(icon)
            Spacer(Modifier.width(12.dp))
            Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, null, tint = Outline)
        }
    }
}

/** الشاشة 6: الإعدادات العامة (اللغة، المنطقة الزمنية، طريقة الحساب، الزوايا، خطوط العرض العليا). */
@Composable
fun SettingsScreen(
    onNotifications: () -> Unit, onPermissions: () -> Unit, onRefresh: () -> Unit, onUpdate: () -> Unit, onAbout: () -> Unit,
    vm: SettingsViewModel = hiltViewModel()
) {
    val s by vm.settings.collectAsState()
    val city by vm.city.collectAsState()
    val ctx = LocalContext.current
    val ar = isArabic()
    var showMethods by remember { mutableStateOf(false) }
    var showTz by remember { mutableStateOf(false) }
    val countryCode = city?.countryCode ?: ""
    val effective = s.method ?: PrayerCalculator.defaultMethod(countryCode)
    val defaults = remember(effective) { effective.parameters }
    val fajr = s.fajrAngle ?: defaults.fajrAngle
    val isha = s.ishaAngle ?: defaults.ishaAngle
    Column(Modifier.fillMaxSize()) {
        SaltukTopBar(stringResource(R.string.settings_title))
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 24.dp)) {
            SectionLabel(stringResource(R.string.set_lang_section))
            SoftCard {
                Text(stringResource(R.string.set_language), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.set_language_sub), style = MaterialTheme.typography.bodySmall, color = OnSurfaceVariant)
                Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("ar" to R.string.set_lang_ar, "en" to R.string.set_lang_en).forEach { (code, label) ->
                        FilterChip(selected = s.language == code, label = { Text(stringResource(label)) }, onClick = {
                            if (s.language != code) vm.set(SettingsRepository.KEY_LANG, code) { (ctx as? Activity)?.recreate() }
                        })
                    }
                }
                HorizontalDivider(Modifier.padding(vertical = 12.dp), color = OutlineVariant.copy(alpha = 0.4f))
                Text(stringResource(R.string.set_timezone), style = MaterialTheme.typography.titleMedium)
                Text(s.timezone ?: city?.timezone ?: "-", style = MaterialTheme.typography.bodySmall, color = OnSurfaceVariant)
                Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = s.timezone == null, label = { Text(stringResource(R.string.set_tz_auto)) }, onClick = { vm.set(SettingsRepository.KEY_TZ, null) })
                    FilterChip(selected = s.timezone != null, label = { Text(stringResource(R.string.set_tz_manual)) }, onClick = { showTz = true })
                }
            }
            SectionLabel(stringResource(R.string.set_calc_section))
            SoftCard(Modifier.clickable { showMethods = true }) {
                Text(stringResource(R.string.set_method), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(methodNameRes(effective)) + if (s.method == null) "  (${stringResource(R.string.set_method_auto)})" else "",
                    style = MaterialTheme.typography.bodyMedium, color = Primary)
            }
            Spacer(Modifier.height(10.dp))
            SoftCard {
                Text(stringResource(R.string.set_angles), style = MaterialTheme.typography.titleMedium)
                if (s.ishaAngle == null && defaults.ishaInterval > 0) {
                    Text(stringResource(R.string.set_isha_interval, "${defaults.ishaInterval}".localDigits(ar)), style = MaterialTheme.typography.bodySmall, color = OnSurfaceVariant)
                }
                AngleRow(stringResource(R.string.set_fajr_angle), fajr) { vm.set(SettingsRepository.KEY_FAJR, it.toString()) }
                AngleRow(stringResource(R.string.set_isha_angle), isha) { vm.set(SettingsRepository.KEY_ISHA, it.toString()) }
                TextButton(onClick = { vm.set(SettingsRepository.KEY_FAJR, null); vm.set(SettingsRepository.KEY_ISHA, null) }) {
                    Text(stringResource(R.string.set_angle_reset), color = Primary)
                }
            }
            Spacer(Modifier.height(10.dp))
            SoftCard {
                Text(stringResource(R.string.set_high_lat), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.set_high_lat_sub), style = MaterialTheme.typography.bodySmall, color = OnSurfaceVariant)
                Row(Modifier.padding(top = 8.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(HighLatitudeRule.MIDDLE_OF_THE_NIGHT, HighLatitudeRule.SEVENTH_OF_THE_NIGHT, HighLatitudeRule.TWILIGHT_ANGLE).forEach { r ->
                        FilterChip(selected = s.highLatitudeRule == r, label = { Text(stringResource(hlNameRes(r))) },
                            onClick = { vm.set(SettingsRepository.KEY_HL, r.name) })
                    }
                }
            }
            SectionLabel(stringResource(R.string.set_more))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                NavRow(Icons.Filled.Notifications, stringResource(R.string.set_notifications), onNotifications)
                NavRow(Icons.Filled.Security, stringResource(R.string.set_permissions), onPermissions)
                NavRow(Icons.Filled.Refresh, stringResource(R.string.set_refresh), onRefresh)
                NavRow(Icons.Filled.SystemUpdate, stringResource(R.string.set_update), onUpdate)
                NavRow(Icons.Filled.Info, stringResource(R.string.set_about), onAbout)
            }
        }
    }
    if (showMethods) {
        AlertDialog(
            onDismissRequest = { showMethods = false }, confirmButton = {},
            dismissButton = { TextButton(onClick = { showMethods = false }) { Text(stringResource(R.string.common_cancel)) } },
            title = { Text(stringResource(R.string.set_method)) },
            text = {
                LazyColumn {
                    items(methods) { m ->
                        Row(Modifier.fillMaxWidth().clickable {
                            // تغيير الطريقة يلغي الزوايا المخصصة القديمة
                            vm.set(SettingsRepository.KEY_METHOD, m.name); vm.set(SettingsRepository.KEY_FAJR, null); vm.set(SettingsRepository.KEY_ISHA, null)
                            showMethods = false
                        }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = effective == m, onClick = null)
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(methodNameRes(m)))
                        }
                    }
                }
            }
        )
    }
    if (showTz) {
        var q by remember { mutableStateOf("") }
        val zones = remember { ZoneId.getAvailableZoneIds().filter { it.contains('/') && !it.startsWith("Etc") }.sorted() }
        val shown = remember(q) { zones.filter { it.contains(q.trim(), ignoreCase = true) }.take(60) }
        AlertDialog(
            onDismissRequest = { showTz = false }, confirmButton = {},
            dismissButton = { TextButton(onClick = { showTz = false }) { Text(stringResource(R.string.common_cancel)) } },
            title = { Text(stringResource(R.string.set_tz_pick)) },
            text = {
                Column {
                    OutlinedTextField(q, { q = it }, singleLine = true, placeholder = { Text(stringResource(R.string.set_tz_search)) })
                    LazyColumn(Modifier.heightIn(max = 320.dp)) {
                        items(shown) { z ->
                            Text(z, Modifier.fillMaxWidth().clickable { vm.set(SettingsRepository.KEY_TZ, z); showTz = false }.padding(vertical = 10.dp))
                        }
                    }
                }
            }
        )
    }
}

@Composable
private fun AngleRow(label: String, value: Double, onChange: (Double) -> Unit) {
    val ar = isArabic()
    Column(Modifier.padding(top = 8.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text("%.1f°".format(Locale.ENGLISH, value).localDigits(ar), style = MaterialTheme.typography.titleSmall, color = Primary)
        }
        Slider(value = value.toFloat(), onValueChange = { onChange(Math.round(it * 2) / 2.0) }, valueRange = 10f..22f, steps = 23,
            colors = SliderDefaults.colors(thumbColor = Primary, activeTrackColor = Primary))
    }
}

/** الشاشة 7: إعدادات الإشعارات لكل صلاة. */
@Composable
fun NotificationSettingsScreen(onBack: () -> Unit, vm: SettingsViewModel = hiltViewModel()) {
    val s by vm.settings.collectAsState()
    val ctx = LocalContext.current
    val ar = isArabic()
    Scaffold(topBar = { SaltukTopBar(stringResource(R.string.notif_title), onBack) }, containerColor = Surface) { pad ->
        Column(Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 24.dp)) {
            SoftCard(container = SecondaryContainer) {
                Text(stringResource(R.string.notif_banner_title), style = MaterialTheme.typography.titleMedium, color = Primary)
                Text(stringResource(R.string.notif_banner_body), style = MaterialTheme.typography.bodySmall, color = OnSurfaceVariant, modifier = Modifier.padding(vertical = 6.dp))
                PrimaryButton(stringResource(R.string.notif_open_exact), Icons.Filled.Alarm, onClick = { openExactAlarmSettings(ctx) })
            }
            SectionLabel(stringResource(R.string.notif_daily))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Prayer.values().forEach { p ->
                    val a = s.alerts.getValue(p)
                    SoftCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(prayerIcon(p), null, tint = Primary)
                            Spacer(Modifier.width(10.dp))
                            Text(stringResource(prayerNameRes(p)), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                            Switch(checked = a.enabled, onCheckedChange = { vm.set("n_${p.name}_on", if (it) "1" else "0") })
                        }
                        if (a.enabled) {
                            Text(stringResource(R.string.notif_type), style = MaterialTheme.typography.labelMedium, color = Outline, modifier = Modifier.padding(top = 8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(AlertType.NOTIFICATION to R.string.type_notification, AlertType.SOUND to R.string.type_sound, AlertType.SILENT to R.string.type_silent).forEach { (t, l) ->
                                    FilterChip(selected = a.type == t, label = { Text(stringResource(l)) }, onClick = { vm.set("n_${p.name}_type", t.name) })
                                }
                            }
                            Text(stringResource(R.string.notif_advance), style = MaterialTheme.typography.labelMedium, color = Outline)
                            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(0, 5, 10, 15, 30).forEach { m ->
                                    FilterChip(selected = a.advanceMinutes == m,
                                        label = { Text(if (m == 0) stringResource(R.string.adv_exact) else stringResource(R.string.adv_fmt, "$m".localDigits(ar))) },
                                        onClick = { vm.set("n_${p.name}_adv", m.toString()) })
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** يفتح إعدادات التنبيهات الدقيقة في النظام، أو تفاصيل التطبيق على الإصدارات الأقدم. */
fun openExactAlarmSettings(ctx: android.content.Context) {
    val i = if (Build.VERSION.SDK_INT >= 31) Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${ctx.packageName}"))
    else Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}"))
    runCatching { ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
}
