package com.zapks.saltuk.ui.screens

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
import com.zapks.saltuk.feature.Phase2Settings
import com.zapks.saltuk.feature.adhan.AdhanManifest
import com.zapks.saltuk.feature.adhan.AdhanPlayerService
import com.zapks.saltuk.domain.PrayerCalculator
import kotlinx.coroutines.launch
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

/** صف داخل بطاقة داكنة: أيقونة دائرية، عنوان، سطر توضيحي اختياري، وقيمة أو سهم. */
@Composable
private fun DarkRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector, title: String,
    sub: String? = null, value: String? = null,
    onClick: (() -> Unit)? = null, trailing: (@Composable () -> Unit)? = null
) {
    Row(
        Modifier.fillMaxWidth().then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier).padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconCircle(icon, bg = Color.White, size = 40.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = Color.White)
            if (sub != null) Text(sub, style = MaterialTheme.typography.bodySmall, color = OnDarkMuted)
        }
        if (trailing != null) trailing()
        else {
            if (value != null) {
                Spacer(Modifier.width(8.dp))
                Text(value, style = MaterialTheme.typography.bodyMedium, color = GoldLight)
            }
            if (onClick != null) {
                Spacer(Modifier.width(4.dp))
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, null, tint = OnDarkMuted)
            }
        }
    }
}

/**
 * الشاشة 6: الإعدادات العامة، بوضوح أعلى: كل صف يشرح نفسه بسطر توضيحي،
 * الاختيارات تفتح في نوافذ، والإعدادات المتقدمة (الزوايا) مطوية افتراضياً.
 */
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
    var showLang by remember { mutableStateOf(false) }
    var showHl by remember { mutableStateOf(false) }
    var showAngles by remember { mutableStateOf(false) }
    val countryCode = city?.countryCode ?: ""
    val effective = s.method ?: PrayerCalculator.defaultMethod(countryCode)
    val defaults = remember(effective) { effective.parameters }
    val fajr = s.fajrAngle ?: defaults.fajrAngle
    val isha = s.ishaAngle ?: defaults.ishaAngle
    Column(Modifier.fillMaxSize().background(MintBg)) {
        SaltukTopBar(stringResource(R.string.settings_title))
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 24.dp)) {
            SectionLabel(stringResource(R.string.set_lang_section))
            DarkCard {
                DarkRow(Icons.Filled.Language, stringResource(R.string.set_language),
                    sub = stringResource(R.string.set_language_sub),
                    value = stringResource(if (s.language == "ar") R.string.set_lang_ar else R.string.set_lang_en)) { showLang = true }
                HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                DarkRow(Icons.Filled.Schedule, stringResource(R.string.set_timezone),
                    sub = stringResource(R.string.set_timezone_sub),
                    value = s.timezone ?: city?.timezone ?: stringResource(R.string.set_tz_auto)) { showTz = true }
            }
            SectionLabel(stringResource(R.string.set_calc_section))
            DarkCard {
                DarkRow(Icons.Filled.Calculate, stringResource(R.string.set_method),
                    sub = stringResource(R.string.set_method_sub),
                    value = stringResource(methodNameRes(effective)) + if (s.method == null) " (${stringResource(R.string.set_method_auto)})" else "") { showMethods = true }
                HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                DarkRow(Icons.Filled.Tune, stringResource(R.string.set_angles),
                    sub = stringResource(R.string.set_angles_sub),
                    value = "${"%.1f".format(Locale.ENGLISH, fajr)}° / ${"%.1f".format(Locale.ENGLISH, isha)}°".localDigits(ar),
                    onClick = { showAngles = !showAngles },
                    trailing = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("${"%.1f".format(Locale.ENGLISH, fajr)}° / ${"%.1f".format(Locale.ENGLISH, isha)}°".localDigits(ar),
                                style = MaterialTheme.typography.bodyMedium, color = GoldLight)
                            Icon(if (showAngles) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, null, tint = OnDarkMuted)
                        }
                    })
                if (showAngles) {
                    Column(Modifier.padding(start = 52.dp, end = 4.dp)) {
                        if (s.ishaAngle == null && defaults.ishaInterval > 0) {
                            Text(stringResource(R.string.set_isha_interval, "${defaults.ishaInterval}".localDigits(ar)), style = MaterialTheme.typography.bodySmall, color = OnDarkMuted)
                        }
                        AngleRow(stringResource(R.string.set_fajr_angle), fajr) { vm.set(SettingsRepository.KEY_FAJR, it.toString()) }
                        AngleRow(stringResource(R.string.set_isha_angle), isha) { vm.set(SettingsRepository.KEY_ISHA, it.toString()) }
                        TextButton(onClick = { vm.set(SettingsRepository.KEY_FAJR, null); vm.set(SettingsRepository.KEY_ISHA, null) }) {
                            Text(stringResource(R.string.set_angle_reset), color = GoldLight)
                        }
                    }
                }
                HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                DarkRow(Icons.Filled.North, stringResource(R.string.set_high_lat),
                    sub = stringResource(R.string.set_high_lat_sub),
                    value = stringResource(hlNameRes(s.highLatitudeRule))) { showHl = true }
            }
            SectionLabel(stringResource(R.string.set_more))
            DarkCard {
                DarkRow(Icons.Filled.Notifications, stringResource(R.string.set_notifications),
                    sub = stringResource(R.string.set_notifications_sub), onClick = onNotifications)
                HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                DarkRow(Icons.Filled.Security, stringResource(R.string.set_permissions),
                    sub = stringResource(R.string.set_permissions_sub), onClick = onPermissions)
                HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                DarkRow(Icons.Filled.Refresh, stringResource(R.string.set_refresh),
                    sub = stringResource(R.string.set_refresh_sub), onClick = onRefresh)
                HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                DarkRow(Icons.Filled.SystemUpdate, stringResource(R.string.set_update),
                    sub = stringResource(R.string.set_update_sub, com.zapks.saltuk.BuildConfig.VERSION_NAME.localDigits(ar)), onClick = onUpdate)
                HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                DarkRow(Icons.Filled.Info, stringResource(R.string.set_about),
                    sub = stringResource(R.string.set_about_sub), onClick = onAbout)
            }
        }
    }
    if (showLang) {
        AlertDialog(
            onDismissRequest = { showLang = false }, confirmButton = {},
            dismissButton = { TextButton(onClick = { showLang = false }) { Text(stringResource(R.string.common_cancel)) } },
            title = { Text(stringResource(R.string.set_language)) },
            text = {
                Column {
                    listOf("ar" to R.string.set_lang_ar, "en" to R.string.set_lang_en).forEach { (code, label) ->
                        Row(Modifier.fillMaxWidth().clickable {
                            if (s.language != code) vm.set(SettingsRepository.KEY_LANG, code) { (ctx as? Activity)?.recreate() }
                            showLang = false
                        }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = s.language == code, onClick = null, colors = RadioButtonDefaults.colors(selectedColor = Teal))
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(label))
                        }
                    }
                }
            }
        )
    }
    if (showHl) {
        AlertDialog(
            onDismissRequest = { showHl = false }, confirmButton = {},
            dismissButton = { TextButton(onClick = { showHl = false }) { Text(stringResource(R.string.common_cancel)) } },
            title = { Text(stringResource(R.string.set_high_lat)) },
            text = {
                Column {
                    listOf(HighLatitudeRule.MIDDLE_OF_THE_NIGHT, HighLatitudeRule.SEVENTH_OF_THE_NIGHT, HighLatitudeRule.TWILIGHT_ANGLE).forEach { r ->
                        Row(Modifier.fillMaxWidth().clickable { vm.set(SettingsRepository.KEY_HL, r.name); showHl = false }
                            .padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = s.highLatitudeRule == r, onClick = null, colors = RadioButtonDefaults.colors(selectedColor = Teal))
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(hlNameRes(r)))
                        }
                    }
                }
            }
        )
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
                            RadioButton(selected = effective == m, onClick = null, colors = RadioButtonDefaults.colors(selectedColor = Teal))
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
            Text(label, style = MaterialTheme.typography.bodyMedium, color = Color.White)
            Text("%.1f°".format(Locale.ENGLISH, value).localDigits(ar), style = MaterialTheme.typography.titleSmall, color = GoldLight)
        }
        Slider(value = value.toFloat(), onValueChange = { onChange(Math.round(it * 2) / 2.0) }, valueRange = 10f..22f, steps = 23,
            colors = SliderDefaults.colors(thumbColor = Gold, activeTrackColor = Teal, inactiveTrackColor = Color.White.copy(alpha = 0.2f)))
    }
}

/** الشاشة 7: إعدادات الإشعارات لكل صلاة بنمط «الأذان والتذكيرات». */
@Composable
fun NotificationSettingsScreen(onBack: () -> Unit, vm: SettingsViewModel = hiltViewModel()) {
    val s by vm.settings.collectAsState()
    val ctx = LocalContext.current
    val ar = isArabic()
    Scaffold(topBar = { SaltukTopBar(stringResource(R.string.notif_title), onBack) }, containerColor = MintBg) { pad ->
        Column(Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 24.dp)) {
            // البطاقة الذهبية العلوية للتنبيهات الدقيقة
            Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = Cream), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconCircle(Icons.Filled.Alarm, tint = GoldDark, bg = Color.White)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(stringResource(R.string.notif_banner_title), style = MaterialTheme.typography.titleMedium, color = InkText)
                            Text(stringResource(R.string.notif_banner_body), style = MaterialTheme.typography.bodySmall, color = MutedText)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    PrimaryButton(stringResource(R.string.notif_open_exact), Icons.Filled.Alarm, onClick = { openExactAlarmSettings(ctx) })
                }
            }
            SectionLabel(stringResource(R.string.adhan_section))
            AdhanCard(vm)
            SectionLabel(stringResource(R.string.notif_daily))
            DarkCard {
                Prayer.values().forEachIndexed { idx, p ->
                    val a = s.alerts.getValue(p)
                    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconCircle(prayerIcon(p), bg = Color.White, size = 40.dp)
                        Spacer(Modifier.width(12.dp))
                        Text(stringResource(prayerNameRes(p)), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, color = Color.White)
                        Switch(
                            checked = a.enabled, onCheckedChange = { vm.set("n_${p.name}_on", if (it) "1" else "0") },
                            colors = SwitchDefaults.colors(checkedTrackColor = Teal, checkedThumbColor = Color.White, uncheckedTrackColor = Color.White.copy(alpha = 0.2f), uncheckedThumbColor = Color.White)
                        )
                    }
                    if (a.enabled) {
                        Column(Modifier.padding(start = 52.dp, bottom = 8.dp)) {
                            Text(stringResource(R.string.notif_type), style = MaterialTheme.typography.labelMedium, color = OnDarkMuted)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(AlertType.NOTIFICATION to R.string.type_notification, AlertType.SOUND to R.string.type_sound, AlertType.SILENT to R.string.type_silent).forEach { (t, l) ->
                                    FilterChip(
                                        selected = a.type == t, label = { Text(stringResource(l)) }, onClick = { vm.set("n_${p.name}_type", t.name) },
                                        colors = FilterChipDefaults.filterChipColors(containerColor = Color.Transparent, labelColor = Color.White, selectedContainerColor = Teal, selectedLabelColor = Color.White),
                                        border = FilterChipDefaults.filterChipBorder(borderColor = Color.White.copy(alpha = 0.3f), selectedBorderColor = Teal, enabled = true, selected = a.type == t)
                                    )
                                }
                            }
                            Text(stringResource(R.string.notif_advance), style = MaterialTheme.typography.labelMedium, color = OnDarkMuted)
                            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(0, 5, 10, 15, 30).forEach { m ->
                                    FilterChip(
                                        selected = a.advanceMinutes == m,
                                        label = { Text(if (m == 0) stringResource(R.string.adv_exact) else stringResource(R.string.adv_fmt, "$m".localDigits(ar))) },
                                        onClick = { vm.set("n_${p.name}_adv", m.toString()) },
                                        colors = FilterChipDefaults.filterChipColors(containerColor = Color.Transparent, labelColor = Color.White, selectedContainerColor = Teal, selectedLabelColor = Color.White),
                                        border = FilterChipDefaults.filterChipBorder(borderColor = Color.White.copy(alpha = 0.3f), selectedBorderColor = Teal, enabled = true, selected = a.advanceMinutes == m)
                                    )
                                }
                            }
                        }
                    }
                    if (idx < Prayer.values().size - 1) HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                }
            }
        }
    }
}

/** بطاقة الأذان عند دخول الصلاة: مفتاح عام، اختيار الصوت، ومعاينة. */
@Composable
private fun AdhanCard(vm: SettingsViewModel) {
    val p2 by vm.p2.collectAsState()
    val ctx = LocalContext.current
    val ar = isArabic()
    val adhans = remember { AdhanManifest.available(ctx) }
    val playing by AdhanPlayerService.running.collectAsState()
    val scope = rememberCoroutineScope()
    var showBatt by remember { mutableStateOf(false) }
    val prayers = Prayer.values().filter { it != Prayer.SUNRISE }
    // المفتاح العام: مفعّل إن كان الأذان موصولا لكل الصلوات الخمس
    val allOn = prayers.all { p2.adhanIds.containsKey(it) }
    val current = prayers.firstNotNullOfOrNull { p2.adhanIds[it] } ?: Phase2Settings.DEFAULT_ADHAN
    fun title(id: String) = adhans.firstOrNull { it.id == id }?.let { if (ar) it.titleAr.ifBlank { it.titleEn } else it.titleEn.ifBlank { it.titleAr } } ?: id
    DarkCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconCircle(Icons.Filled.Campaign, bg = Color.White, size = 40.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.adhan_master), style = MaterialTheme.typography.titleMedium, color = Color.White)
                Text(stringResource(R.string.adhan_master_sub), style = MaterialTheme.typography.bodySmall, color = OnDarkMuted)
            }
            Switch(
                checked = allOn,
                onCheckedChange = { on ->
                    prayers.forEach { p -> vm.set(Phase2Settings.adhanKey(p), if (on) current else "") }
                    // عند تفعيل الأذان أول مرة نسأل عن استثناء البطارية لضمان وصوله في وقته
                    if (on && !isIgnoringBatteryOptimizations(ctx)) {
                        scope.launch {
                            if (vm.rawPrefsNow()[SettingsRepository.KEY_BATT_ASKED] != "1") {
                                vm.set(SettingsRepository.KEY_BATT_ASKED, "1")
                                showBatt = true
                            }
                        }
                    }
                },
                colors = SwitchDefaults.colors(checkedTrackColor = Teal, checkedThumbColor = Color.White, uncheckedTrackColor = Color.White.copy(alpha = 0.2f), uncheckedThumbColor = Color.White)
            )
        }
        if (allOn && adhans.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Text(stringResource(R.string.adhan_sound), style = MaterialTheme.typography.labelMedium, color = OnDarkMuted)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                adhans.forEach { a ->
                    FilterChip(
                        selected = current == a.id, label = { Text(title(a.id)) },
                        onClick = { prayers.forEach { p -> vm.set(Phase2Settings.adhanKey(p), a.id) } },
                        colors = FilterChipDefaults.filterChipColors(containerColor = Color.Transparent, labelColor = Color.White, selectedContainerColor = Teal, selectedLabelColor = Color.White),
                        border = FilterChipDefaults.filterChipBorder(borderColor = Color.White.copy(alpha = 0.3f), selectedBorderColor = Teal, enabled = true, selected = current == a.id)
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            SecondaryButton(
                stringResource(if (playing) R.string.adhan_stop_preview else R.string.adhan_preview),
                if (playing) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                onClick = { if (playing) AdhanPlayerService.stop(ctx) else AdhanPlayerService.play(ctx, current, null, true) }
            )
        }
    }
    if (showBatt) BatteryOptDialog(onDismiss = { showBatt = false })
}

/** يفتح إعدادات التنبيهات الدقيقة في النظام، أو تفاصيل التطبيق على الإصدارات الأقدم. */
fun openExactAlarmSettings(ctx: android.content.Context) {
    val i = if (Build.VERSION.SDK_INT >= 31) Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${ctx.packageName}"))
    else Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}"))
    runCatching { ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
}
