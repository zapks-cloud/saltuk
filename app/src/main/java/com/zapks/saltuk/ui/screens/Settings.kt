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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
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
import com.zapks.saltuk.data.SavedCity
import com.zapks.saltuk.domain.AppSettings
import com.zapks.saltuk.notify.AdhanTestRunner
import com.zapks.saltuk.notify.SystemReadiness
import com.zapks.saltuk.feature.adhan.AdhanLock
import com.zapks.saltuk.feature.adhan.lockAfterConfirmation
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
internal fun DarkRow(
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
    onPermissions: () -> Unit, onRefresh: () -> Unit, onUpdate: () -> Unit, onAbout: () -> Unit,
    onAdhan: () -> Unit = {}, onReminder: () -> Unit = {},
    vm: SettingsViewModel = hiltViewModel()
) {
    val s by vm.settings.collectAsState()
    val city by vm.city.collectAsState()
    val ctx = LocalContext.current
    val ar = isArabic()
    var showMethods by remember { mutableStateOf(false) }
    var showTz by remember { mutableStateOf(false) }
    var showLang by remember { mutableStateOf(false) }
    var showDigits by remember { mutableStateOf(false) }
    var showHl by remember { mutableStateOf(false) }
    var showAngles by remember { mutableStateOf(false) }
    var showThemes by remember { mutableStateOf(false) }
    var showLockConfirm by remember { mutableStateOf(false) }
    var showReady by remember { mutableStateOf(false) }
    var testLeft by remember { mutableIntStateOf(-1) }
    var readyTick by remember { mutableIntStateOf(0) }
    var linkFailed by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val alertTheme by vm.alertTheme.collectAsState()
    var lockOn by remember { mutableStateOf(AdhanLock.isEnabled(ctx)) }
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
                    value = stringResource(if (s.language == "ar") R.string.set_lang_ar else R.string.set_lang_en), onClick = { showLang = true })
                HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                DarkRow(Icons.Filled.Pin, stringResource(R.string.set_digits),
                    sub = stringResource(R.string.set_digits_sub),
                    value = stringResource(if (DigitState.system == DigitSystem.EASTERN) R.string.set_digits_eastern else R.string.set_digits_western),
                    onClick = { showDigits = true })
                HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                DarkRow(Icons.Filled.Schedule, stringResource(R.string.set_timezone),
                    sub = stringResource(R.string.set_timezone_sub),
                    value = s.timezone ?: city?.timezone ?: stringResource(R.string.set_tz_auto), onClick = { showTz = true })
            }
            SectionLabel(stringResource(R.string.set_calc_section))
            DarkCard {
                DarkRow(Icons.Filled.Calculate, stringResource(R.string.set_method),
                    sub = stringResource(R.string.set_method_sub),
                    value = stringResource(methodNameRes(effective)) + if (s.method == null) " (${stringResource(R.string.set_method_auto)})" else "", onClick = { showMethods = true })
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
                            Text(com.zapks.saltuk.ui.digits(stringResource(R.string.set_isha_interval, "${defaults.ishaInterval}".localDigits(ar))), style = MaterialTheme.typography.bodySmall, color = OnDarkMuted)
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
                    value = stringResource(hlNameRes(s.highLatitudeRule)), onClick = { showHl = true })
            }
            SectionLabel(stringResource(R.string.set_more))
            DarkCard {
                DarkRow(Icons.Filled.NotificationsActive, stringResource(R.string.adhan_test_title),
                    sub = if (testLeft >= 0) stringResource(R.string.adhan_test_countdown, testLeft)
                    else stringResource(R.string.adhan_test_sub),
                    onClick = {
                        if (testLeft < 0) {
                            val pr = nextPrayerForTest(city, s)
                            AdhanTestRunner.notify(ctx, pr)
                            testLeft = AdhanTestRunner.COUNTDOWN_SECONDS
                            scope.launch {
                                var left = AdhanTestRunner.COUNTDOWN_SECONDS
                                while (left > 0) {
                                    kotlinx.coroutines.delay(1000)
                                    left -= 1
                                    testLeft = left
                                }
                                testLeft = -1
                                AdhanTestRunner.start(ctx, pr)
                            }
                        }
                    })
                HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                DarkRow(
                    if (SystemReadiness.allGood(ctx)) Icons.Filled.CheckCircle else Icons.Filled.BatteryAlert,
                    stringResource(R.string.ready_title),
                    sub = readinessSummary(ctx, readyTick),
                    onClick = { showReady = true }
                )
                HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                DarkRow(Icons.Filled.Lock, stringResource(R.string.lock_title),
                    sub = stringResource(R.string.lock_sub),
                    trailing = {
                        Switch(
                            checked = lockOn,
                            onCheckedChange = { want ->
                                // التفعيل يحتاج تأكيداً صريحاً، والإطفاء فوري
                                if (want) showLockConfirm = true
                                else vm.set(AdhanLock.PREF_KEY, "0")
                            },
                            colors = SwitchDefaults.colors(checkedTrackColor = Teal, uncheckedTrackColor = Color.White.copy(alpha = 0.25f))
                        )
                    })
                HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                DarkRow(Icons.Filled.Palette, stringResource(R.string.set_themes),
                    sub = stringResource(R.string.set_themes_sub),
                    value = stringResource(alertTheme.nameRes), onClick = { showThemes = true })
                HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                DarkRow(Icons.Filled.Campaign, stringResource(R.string.adhan_page_title),
                    sub = stringResource(R.string.adhan_page_sub), onClick = onAdhan)
                HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                DarkRow(Icons.Filled.NotificationsActive, stringResource(R.string.rem_page_title),
                    sub = stringResource(R.string.rem_page_sub), onClick = onReminder)
                HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                DarkRow(Icons.Filled.Security, stringResource(R.string.set_permissions),
                    sub = stringResource(R.string.set_permissions_sub), onClick = onPermissions)
                HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                DarkRow(Icons.Filled.Refresh, stringResource(R.string.set_refresh),
                    sub = stringResource(R.string.set_refresh_sub), onClick = onRefresh)
                HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                DarkRow(Icons.Filled.SystemUpdate, stringResource(R.string.set_update),
                    sub = com.zapks.saltuk.ui.digits(stringResource(R.string.set_update_sub, com.zapks.saltuk.BuildConfig.VERSION_NAME.localDigits(ar)))
                        + " · " + stringResource(
                            when (UpdateStatus.last) {
                                UpdateStatus.Result.UP_TO_DATE -> R.string.update_state_current
                                UpdateStatus.Result.AVAILABLE -> R.string.update_state_available
                                UpdateStatus.Result.FAILED -> R.string.update_state_failed
                                else -> R.string.update_state_unknown
                            }
                        ), onClick = onUpdate)
                HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                DarkRow(Icons.Filled.Info, stringResource(R.string.set_about),
                    sub = stringResource(R.string.set_about_sub), onClick = onAbout)
            }
        }
    }
    // نافذة اختيار واحدة فقط في كل مرة، وتُغلق بالاختيار أو الإلغاء أو اللمس خارجها
    if (showLang) {
        ChoiceDialog(
            Icons.Filled.Language, stringResource(R.string.set_language),
            listOf("ar", "en"), { ctx.getString(if (it == "ar") R.string.set_lang_ar else R.string.set_lang_en) }, { s.language == it },
            onPick = { code ->
                showLang = false
                if (s.language != code) vm.set(SettingsRepository.KEY_LANG, code) { (ctx as? Activity)?.recreate() }
            },
            onDismiss = { showLang = false }
        )
    }
    if (showDigits) {
        ChoiceDialog(
            Icons.Filled.Pin, stringResource(R.string.set_digits),
            listOf(DigitSystem.WESTERN, DigitSystem.EASTERN),
            { ctx.getString(if (it == DigitSystem.EASTERN) R.string.set_digits_eastern else R.string.set_digits_western) },
            { DigitState.system == it },
            onPick = { d -> showDigits = false; vm.set(DigitSystem.PREF_KEY, d.key) },
            onDismiss = { showDigits = false }
        )
    }
    if (showHl) {
        val rules = listOf(HighLatitudeRule.MIDDLE_OF_THE_NIGHT, HighLatitudeRule.SEVENTH_OF_THE_NIGHT, HighLatitudeRule.TWILIGHT_ANGLE)
        ChoiceDialog(
            Icons.Filled.North, stringResource(R.string.set_high_lat), rules, { ctx.getString(hlNameRes(it)) }, { s.highLatitudeRule == it },
            onPick = { r -> showHl = false; vm.set(SettingsRepository.KEY_HL, r.name) },
            onDismiss = { showHl = false }
        )
    }
    if (showMethods) {
        ChoiceDialog(
            Icons.Filled.Calculate, stringResource(R.string.set_method), methods, { ctx.getString(methodNameRes(it)) }, { effective == it },
            onPick = { m ->
                showMethods = false
                // تغيير الطريقة يلغي الزوايا المخصصة القديمة
                vm.set(SettingsRepository.KEY_METHOD, m.name); vm.set(SettingsRepository.KEY_FAJR, null); vm.set(SettingsRepository.KEY_ISHA, null)
            },
            onDismiss = { showMethods = false }
        )
    }
    if (showLockConfirm) {
        AlertDialog(
            onDismissRequest = { showLockConfirm = false; lockOn = AdhanLock.isEnabled(ctx) },
            containerColor = DarkCard,
            title = { Text(stringResource(R.string.lock_confirm_title), color = Color.White, style = MaterialTheme.typography.titleLarge) },
            text = { Text(stringResource(R.string.lock_confirm_body), color = OnDarkMuted, style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                TextButton(onClick = {
                    showLockConfirm = false
                    lockOn = lockAfterConfirmation(confirmed = true, previous = false)
                    vm.set(AdhanLock.PREF_KEY, "1")
                }) { Text(stringResource(R.string.lock_enable), color = GoldLight, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = {
                    showLockConfirm = false
                    // الإلغاء لا يفعّل الإعداد
                    lockOn = lockAfterConfirmation(confirmed = false, previous = false)
                }) { Text(stringResource(R.string.common_cancel), color = OnDarkMuted) }
            }
        )
    }
    if (showReady) {
        ReadinessDialog(
            exact = SystemReadiness.exactAlarmsAllowed(ctx),
            battery = SystemReadiness.batteryUnrestricted(ctx),
            notif = SystemReadiness.notificationsEnabled(ctx),
            onExact = { if (!SystemReadiness.openExactAlarmSettings(ctx)) linkFailed = true },
            onBattery = { if (!SystemReadiness.openBatterySettings(ctx)) linkFailed = true },
            onNotif = { if (!SystemReadiness.openNotificationSettings(ctx)) linkFailed = true },
            linkFailed = linkFailed,
            onDismiss = { showReady = false; linkFailed = false; readyTick++ }
        )
    }
    if (showThemes) {
        // منتقي بملء الشاشة: صفحة لكل ثيم، وكل صفحة هي شاشة الأذان الحقيقية
        val next = remember(city, s) { city?.let { PrayerCalculator.next(it, s, java.time.ZonedDateTime.now()) } }
        val nextPrayer = next?.first ?: Prayer.DHUHR
        val times = remember(city, s) {
            city?.let {
                val day = PrayerCalculator.compute(it, s, java.time.LocalDate.now(PrayerCalculator.zone(s, it)))
                day.times.mapValues { (_, t) -> hhmm(t) }
            } ?: emptyMap()
        }
        Dialog(
            onDismissRequest = { showThemes = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            ThemePickerScreen(
                current = alertTheme,
                prayerName = ctx.getString(prayerNameRes(nextPrayer)),
                // لا تُعرض معاينة بلا وقت أبداً
                timeText = next?.second?.let { hhmm(it) } ?: hhmm(java.time.ZonedDateTime.now()),
                nextPrayer = nextPrayer,
                times = times,
                onPick = { t -> vm.set(AlertTheme.PREF_KEY, t.key); showThemes = false },
                onClose = { showThemes = false }
            )
        }
    }
    if (showTz) {
        val zones = remember { ZoneId.getAvailableZoneIds().filter { it.contains('/') && !it.startsWith("Etc") }.sorted() }
        ChoiceDialog(
            Icons.Filled.Schedule, stringResource(R.string.set_tz_pick), zones, { it }, { (s.timezone ?: city?.timezone) == it },
            onPick = { z -> showTz = false; vm.set(SettingsRepository.KEY_TZ, z) },
            onDismiss = { showTz = false }, searchHint = stringResource(R.string.set_tz_search)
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

/** يفتح إعدادات التنبيهات الدقيقة في النظام، أو تفاصيل التطبيق على الإصدارات الأقدم. */
fun openExactAlarmSettings(ctx: android.content.Context) {
    val i = if (Build.VERSION.SDK_INT >= 31) Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${ctx.packageName}"))
    else Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}"))
    runCatching { ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
}

/** نافذة اختيار ثيم صفحة التنبيه: معاينة صغيرة حقيقية لكل ثيم مع اسمه. */
@Composable
private fun ThemePickerDialog(current: AlertTheme, onPick: (AlertTheme) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DarkCard,
        title = { Text(stringResource(R.string.theme_pick_title), color = Color.White, style = MaterialTheme.typography.titleLarge) },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel), color = GoldLight) }
        },
        text = {
            Column {
                AlertTheme.values().forEach { t ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { onPick(t) }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (t == AlertTheme.DYNAMIC) {
                            // الثيم الديناميكي: خمس سموات صغيرة، واحدة لكل صلاة
                            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                listOf(Prayer.FAJR, Prayer.DHUHR, Prayer.ASR, Prayer.MAGHRIB, Prayer.ISHA).forEach { pr ->
                                    AlertThemePreview(
                                        theme = t, prayer = pr,
                                        modifier = Modifier
                                            .size(width = 21.dp, height = 64.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                    )
                                }
                            }
                        } else {
                            AlertThemePreview(
                                theme = t,
                                modifier = Modifier
                                    .size(width = 46.dp, height = 64.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Text(
                            stringResource(t.nameRes),
                            modifier = Modifier.weight(1f),
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium
                        )
                        if (t == current) Icon(Icons.Filled.CheckCircle, null, tint = Gold)
                    }
                    if (t != AlertTheme.values().last()) HorizontalDivider(color = Color.White.copy(alpha = 0.10f))
                }
            }
        }
    )
}

/** الوقت بنظام ٢٤ ساعة وبأرقام الإعداد الحالي، كما تعرضه شاشة الأذان. */
private fun hhmm(t: ZonedDateTime): String =
    DigitFormatter.convert(t.format(DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH)), DigitState.system)

/** الصلاة القادمة، لتجربة الأذان. */
private fun nextPrayerForTest(city: SavedCity?, s: AppSettings): Prayer =
    city?.let { PrayerCalculator.next(it, s, java.time.ZonedDateTime.now()).first } ?: Prayer.DHUHR

/** سطر واحد يقول هل التنبيه سيصل في وقته. */
@Composable
private fun readinessSummary(ctx: android.content.Context, tick: Int): String {
    val exact = remember(tick) { SystemReadiness.exactAlarmsAllowed(ctx) }
    val battery = remember(tick) { SystemReadiness.batteryUnrestricted(ctx) }
    val notif = remember(tick) { SystemReadiness.notificationsEnabled(ctx) }
    return when {
        exact && battery && notif -> stringResource(R.string.ready_ok)
        else -> listOfNotNull(
            if (!exact) stringResource(R.string.ready_exact) else null,
            if (!battery) stringResource(R.string.ready_battery) else null,
            if (!notif) stringResource(R.string.ready_notif) else null
        ).joinToString(" · ")
    }
}

/** نافذة حالة التنبيهات: كل شرط غير محقق وزر يفتح شاشته في النظام. */
@Composable
private fun ReadinessDialog(
    exact: Boolean, battery: Boolean, notif: Boolean,
    onExact: () -> Unit, onBattery: () -> Unit, onNotif: () -> Unit,
    linkFailed: Boolean,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DarkCard,
        title = { Text(stringResource(R.string.ready_title), color = Color.White, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column {
                ReadinessLine(exact, R.string.ready_exact_ok, R.string.ready_exact, onExact)
                ReadinessLine(battery, R.string.ready_battery_ok, R.string.ready_battery, onBattery)
                ReadinessLine(notif, R.string.ready_notif_ok, R.string.ready_notif, onNotif)
                if (linkFailed) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        stringResource(R.string.ready_link_failed),
                        color = ErrorColor,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.ready_close), color = GoldLight) } }
    )
}

@Composable
private fun ReadinessLine(ok: Boolean, okRes: Int, badRes: Int, onFix: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(
            if (ok) Icons.Filled.CheckCircle else Icons.Filled.ErrorOutline, null,
            tint = if (ok) Teal else ErrorColor, modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(10.dp))
        Text(
            stringResource(if (ok) okRes else badRes),
            modifier = Modifier.weight(1f),
            color = if (ok) OnDarkMuted else Color.White,
            style = MaterialTheme.typography.bodyMedium
        )
        if (!ok) TextButton(onClick = onFix) { Text(stringResource(R.string.ready_open), color = GoldLight) }
    }
}
