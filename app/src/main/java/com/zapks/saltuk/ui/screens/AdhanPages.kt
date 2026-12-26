package com.zapks.saltuk.ui.screens

import android.app.TimePickerDialog
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.zapks.saltuk.R
import com.zapks.saltuk.domain.AlertType
import com.zapks.saltuk.domain.Prayer
import com.zapks.saltuk.data.SettingsRepository
import com.zapks.saltuk.feature.Phase2Settings
import com.zapks.saltuk.feature.silent.SilentModeController
import kotlinx.coroutines.launch
import com.zapks.saltuk.feature.adhan.AdhanManifest
import com.zapks.saltuk.feature.adhan.AdhanPlayerService
import com.zapks.saltuk.notify.NotificationHelper
import com.zapks.saltuk.ui.*
import com.zapks.saltuk.ui.theme.*

private val FIVE = listOf(Prayer.FAJR, Prayer.DHUHR, Prayer.ASR, Prayer.MAGHRIB, Prayer.ISHA)

/** صف بمفتاح تشغيل بنمط التطبيق الداكن. */
@Composable
private fun ToggleRow(title: String, sub: String? = null, checked: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().then(if (enabled) Modifier.clickable { onChange(!checked) } else Modifier).padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = if (enabled) MaterialTheme.colorScheme.onSurface else OnDarkMuted)
            if (sub != null) Text(sub, style = MaterialTheme.typography.bodySmall, color = OnDarkMuted)
        }
        SaltukSwitch(checked, if (enabled) onChange else null, enabled = enabled)
    }
}

/** صف اختيار: العنوان والقيمة الحالية تحته وسهم. */
@Composable
private fun PickRow(title: String, value: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(value, style = MaterialTheme.typography.bodySmall, color = GoldLight)
        }
        Icon(chevronForward(), null, tint = OnDarkMuted)
    }
}


@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DarkChips(options: List<Pair<String, String>>, selected: String, onSelect: (String) -> Unit) {
    // صف واحد قابل للتمرير: الخيارات الأربعة لا تلتف إلى سطر ثانٍ على 360dp
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { (v, label) ->
            FilterChip(
                selected = selected == v, onClick = { onSelect(v) }, label = { Text(label, maxLines = 1) },
                colors = FilterChipDefaults.filterChipColors(containerColor = Color.Transparent, labelColor = Color.White, selectedContainerColor = Teal, selectedLabelColor = Color.White),
                border = FilterChipDefaults.filterChipBorder(borderColor = Color.White.copy(alpha = 0.3f), selectedBorderColor = Teal, enabled = true, selected = selected == v)
            )
        }
    }
}

@Composable
private fun Cap(text: String) = Text(text, Modifier.padding(top = 8.dp, bottom = 4.dp), style = MaterialTheme.typography.labelMedium, color = OnDarkMuted)

private fun openSys(ctx: android.content.Context, action: String, pkg: Boolean = true) {
    val i = Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    if (pkg) i.data = Uri.parse("package:${ctx.packageName}")
    runCatching { ctx.startActivity(i) }.onFailure {
        runCatching { ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }
}

private fun alertTypes(ctx: android.content.Context) = listOf(
    AlertType.NOTIFICATION.name to ctx.getString(R.string.type_notification),
    AlertType.SOUND.name to ctx.getString(R.string.type_sound),
    AlertType.SILENT.name to ctx.getString(R.string.type_silent)
)

/** صفحة «إعدادات الأذان»: مستوى الصوت، التشغيل في الوضع الصامت، ثم أقسام الصلوات الخمس. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun AdhanSettingsScreen(onBack: () -> Unit, vm: SettingsViewModel = hiltViewModel()) {
    val p2 by vm.p2.collectAsState()
    val st by vm.settings.collectAsState()
    val ctx = LocalContext.current
    val ar = isArabic()
    val scope = rememberCoroutineScope()
    var showBatt by remember { mutableStateOf(false) }
    val silent = remember { SilentModeController(ctx) }
    var policy by remember { mutableStateOf(silent.hasPolicyAccess()) }
    // إذن التنبيهات الدقيقة: يُقرأ من النظام نفسه لا من تخمين، ويُعاد فحصه عند العودة للشاشة
    var exactOk by remember { mutableStateOf(com.zapks.saltuk.notify.SystemReadiness.exactAlarmsAllowed(ctx)) }
    val lifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val obs = androidx.lifecycle.LifecycleEventObserver { _, e ->
            if (e == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                policy = silent.hasPolicyAccess()
                exactOk = com.zapks.saltuk.notify.SystemReadiness.exactAlarmsAllowed(ctx)
            }
        }
        lifecycle.addObserver(obs); onDispose { lifecycle.removeObserver(obs) }
    }
    val adhans = remember { AdhanManifest.available(ctx) }
    val playing by AdhanPlayerService.running.collectAsState()
    var pick by remember { mutableStateOf<Prayer?>(null) }
    var vol by remember(p2.adhanVolume) { mutableStateOf(p2.adhanVolume.toFloat()) }
    fun title(id: String) = adhans.firstOrNull { it.id == id }
        ?.let { if (ar) it.titleAr.ifBlank { it.titleEn } else it.titleEn.ifBlank { it.titleAr } } ?: id
    val current = FIVE.firstNotNullOfOrNull { p2.adhanIds[it] } ?: Phase2Settings.DEFAULT_ADHAN

    Column(Modifier.fillMaxSize().background(MintBg)) {
        SaltukTopBar(stringResource(R.string.adhan_page_title), onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 24.dp)) {
            Spacer(Modifier.height(8.dp))
            if (!exactOk) Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = WarningContainer), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconCircle(Icons.Filled.Alarm, tint = Gold, bg = MaterialTheme.colorScheme.surfaceContainer)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(stringResource(R.string.notif_banner_title), style = MaterialTheme.typography.titleMedium, color = OnWarningContainer)
                            Text(stringResource(R.string.notif_banner_body), style = MaterialTheme.typography.bodySmall, color = OnWarningContainer)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    PrimaryButton(stringResource(R.string.notif_open_exact), Icons.Filled.Alarm, onClick = { openExactAlarmSettings(ctx) })
                }
            }
            Spacer(Modifier.height(12.dp))
            DarkCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.adhan_volume), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    Text("${vol.toInt()}%".localDigits(ar), style = MaterialTheme.typography.titleSmall, color = GoldLight)
                }
                Slider(
                    value = vol, onValueChange = { vol = Math.round(it / 5f) * 5f }, valueRange = 10f..100f, steps = 17,
                    onValueChangeFinished = { vm.set(Phase2Settings.K_ADHAN_VOL, vol.toInt().toString()) },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp),
                    thumb = {
                        // مقبض واضح: دائرة ذهبية بإطار داكن بدل الخط الرفيع الذي كان يُقتطع
                        Box(Modifier.size(22.dp).background(Gold, CircleShape).border(2.dp, AppBgDeep, CircleShape))
                    },
                    colors = SliderDefaults.colors(activeTrackColor = Teal, inactiveTrackColor = Color.White.copy(alpha = 0.2f))
                )
                if (adhans.isNotEmpty()) {
                    SecondaryButton(
                        stringResource(if (playing) R.string.adhan_stop_preview else R.string.adhan_preview),
                        if (playing) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                        onClick = { if (playing) AdhanPlayerService.stop(ctx) else AdhanPlayerService.play(ctx, current, null, true, vol / 100f, p2.adhanInSilent) }
                    )
                }
                HorizontalDivider(Modifier.padding(top = 10.dp), color = Color.White.copy(alpha = 0.12f))
                ToggleRow(stringResource(R.string.adhan_in_silent), stringResource(R.string.adhan_in_silent_sub), p2.adhanInSilent) {
                    vm.set(Phase2Settings.K_ADHAN_SILENT, if (it) "1" else "0")
                }
            }
            Prayer.values().forEach { p ->
                val name = NotificationHelper.prayerName(ctx, p)
                val a = st.alerts.getValue(p)
                val adhanOn = p2.adhanIds.containsKey(p)
                // اختيار واحد لكل صلاة بدل ثلاثة أزرار متداخلة، ويكتب على نفس مفاتيح التخزين
                // القديمة فلا تتغير سلوكيات المنبّه والأذان ولا يحتاج المستخدم إلى ترحيل.
                val mode = when {
                    adhanOn -> MODE_ADHAN
                    a.enabled && a.type == AlertType.SILENT -> MODE_SILENT
                    a.enabled -> MODE_SOUND
                    else -> MODE_OFF
                }
                // «الشروق» ليس صلاة، فلا يُسبق بكلمة صلاة
                SectionLabel(if (p == Prayer.SUNRISE) name else stringResource(R.string.adhan_section_fmt, name))
                DarkCard {
                    DarkChips(alertModes(p), mode) { v ->
                        when (v) {
                            MODE_ADHAN -> {
                                vm.set("n_${p.name}_on", "1")
                                vm.set("n_${p.name}_type", AlertType.SOUND.name)
                                vm.set(Phase2Settings.adhanKey(p), p2.adhanIds[p] ?: current)
                                if (!isIgnoringBatteryOptimizations(ctx)) scope.launch {
                                    if (vm.rawPrefsNow()[SettingsRepository.KEY_BATT_ASKED] != "1") {
                                        vm.set(SettingsRepository.KEY_BATT_ASKED, "1"); showBatt = true
                                    }
                                }
                            }
                            MODE_SOUND -> {
                                vm.set(Phase2Settings.adhanKey(p), "")
                                vm.set("n_${p.name}_on", "1"); vm.set("n_${p.name}_type", AlertType.SOUND.name)
                            }
                            MODE_SILENT -> {
                                vm.set(Phase2Settings.adhanKey(p), "")
                                vm.set("n_${p.name}_on", "1"); vm.set("n_${p.name}_type", AlertType.SILENT.name)
                            }
                            else -> {
                                vm.set(Phase2Settings.adhanKey(p), "")
                                vm.set("n_${p.name}_on", "0")
                            }
                        }
                    }
                    if (mode == MODE_ADHAN) {
                        HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                        PickRow(stringResource(R.string.adhan_sound_for, name), title(p2.adhanIds[p] ?: current)) { pick = p }
                    }
                    if (p == Prayer.DHUHR) {
                        HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                        ToggleRow(stringResource(R.string.adhan_friday), stringResource(R.string.adhan_friday_sub), p2.adhanFriday) {
                            vm.set(Phase2Settings.K_ADHAN_FRIDAY, if (it) "1" else "0")
                        }
                    }
                }
            }
            SectionLabel(stringResource(R.string.p2_fullscreen_open))
            DarkCard {
                Text(stringResource(R.string.p2_fullscreen_why), style = MaterialTheme.typography.bodySmall, color = OnDarkMuted)
                Spacer(Modifier.height(8.dp))
                SecondaryButton(stringResource(R.string.p2_fullscreen_open), onClick = {
                    if (Build.VERSION.SDK_INT >= 34) openSys(ctx, Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT)
                    else openSys(ctx, Settings.ACTION_APP_NOTIFICATION_SETTINGS, false)
                })
            }
            SectionLabel(stringResource(R.string.p2_silent_section))
            DarkCard {
                ToggleRow(stringResource(R.string.p2_silent_enable), null, p2.silentEnabled) { vm.set(Phase2Settings.K_SILENT_ON, if (it) "1" else "0") }
                Cap(stringResource(R.string.p2_silent_type))
                DarkChips(listOf("vibrate" to stringResource(R.string.p2_vibrate), "silent" to stringResource(R.string.p2_silent)), p2.silentType) { vm.set(Phase2Settings.K_SILENT_TYPE, it) }
                Cap(stringResource(R.string.p2_silent_window))
                DarkChips(listOf(5, 10, 15, 20, 30, 45).map { it.toString() to com.zapks.saltuk.ui.digits(pluralStringResource(R.plurals.p2_minutes_pl, it, it)) }, p2.silentWindowMin.toString()) { vm.set(Phase2Settings.K_SILENT_WINDOW, it) }
                Spacer(Modifier.height(10.dp))
                if (!policy) {
                    Text(stringResource(R.string.p2_policy_why), style = MaterialTheme.typography.bodySmall, color = DangerText)
                    Spacer(Modifier.height(8.dp))
                    PrimaryButton(stringResource(R.string.p2_policy_open), onClick = { openSys(ctx, Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS, false) })
                } else Text(stringResource(R.string.p2_policy_ok), style = MaterialTheme.typography.bodySmall, color = GoldLight)
            }
        }
    }
    if (showBatt) BatteryOptDialog(onDismiss = { showBatt = false })
    pick?.let { p ->
        ChoiceDialog(
            Icons.Filled.Campaign, stringResource(R.string.adhan_pick_sound), adhans, { title(it.id) }, { p2.adhanIds[p] == it.id },
            onPick = { a -> pick = null; vm.set(Phase2Settings.adhanKey(p), a.id) },
            onDismiss = { pick = null }
        )
    }
}

/** أوضاع التنبيه الأربعة لكل صلاة: أذان، إشعار بصوت، إشعار صامت، بدون. */
private const val MODE_ADHAN = "adhan"
private const val MODE_SOUND = "sound"
private const val MODE_SILENT = "silent"
private const val MODE_OFF = "off"

@Composable
private fun alertModes(p: Prayer): List<Pair<String, String>> {
    val modes = mutableListOf(MODE_SOUND to stringResource(R.string.mode_sound), MODE_SILENT to stringResource(R.string.mode_silent), MODE_OFF to stringResource(R.string.mode_off))
    // الشروق ليس صلاة: لا أذان له
    if (p != Prayer.SUNRISE) modes.add(0, MODE_ADHAN to stringResource(R.string.mode_adhan))
    return modes
}

/** صفحة «تنبيه بقرب موعد الأذان»: نوع التنبيه، ثم لكل صلاة مفتاح تشغيل ووقت التنبيه بالدقائق. */
/** «دقيقة واحدة، دقيقتان، 5 دقائق، ساعة» بدل «1 دقيقة» و«60 دقيقة» */
private fun beforeText(minutes: Int, ar: Boolean): String {
    val n = com.zapks.saltuk.ui.digits(minutes)
    return when {
        minutes == 60 -> if (ar) "ساعة قبل الأذان" else "1 hour before adhan"
        minutes == 1 -> if (ar) "دقيقة واحدة قبل الأذان" else "1 minute before adhan"
        minutes == 2 -> if (ar) "دقيقتان قبل الأذان" else "2 minutes before adhan"
        minutes in 3..10 -> if (ar) "$n دقائق قبل الأذان" else "$minutes minutes before adhan"
        else -> if (ar) "$n دقيقة قبل الأذان" else "$minutes minutes before adhan"
    }
}

@Composable
fun ReminderSettingsScreen(onBack: () -> Unit, vm: SettingsViewModel = hiltViewModel()) {
    val s by vm.settings.collectAsState()
    val ctx = LocalContext.current
    val ar = isArabic()
    var pickTime by remember { mutableStateOf<Prayer?>(null) }
    var pickType by remember { mutableStateOf(false) }
    var pickAll by remember { mutableStateOf(false) }
    val p2 by vm.p2.collectAsState()
    val adhans = remember { AdhanManifest.available(ctx) }
    fun aTitle(id: String) = adhans.firstOrNull { it.id == id }?.let { if (ar) it.titleAr.ifBlank { it.titleEn } else it.titleEn.ifBlank { it.titleAr } } ?: id
    fun pickHm(initial: String, key: String) {
        val hm = Phase2Settings.parseHm(initial) ?: (6 to 0)
        TimePickerDialog(ctx, { _, h, m -> vm.set(key, "%02d:%02d".format(h, m)) }, hm.first, hm.second, true).show()
    }
    fun typeName(t: AlertType) = ctx.getString(when (t) { AlertType.NOTIFICATION -> R.string.type_notification; AlertType.SOUND -> R.string.type_sound; AlertType.SILENT -> R.string.type_silent })

    // إذن الإشعارات: يظهر أعلى الشاشة، والمفاتيح تتعطّل مع سبب واضح
    var recheck by remember { mutableStateOf(0) }
    val notifOkNow = remember(recheck) { com.zapks.saltuk.notify.SystemReadiness.notificationsEnabled(ctx) }
    Column(Modifier.fillMaxSize().background(MintBg)) {
        SaltukTopBar(stringResource(R.string.rem_page_title), onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 24.dp)) {
            Spacer(Modifier.height(8.dp))
            if (!notifOkNow) {
                DarkCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconCircle(Icons.Filled.NotificationsOff, tint = OnWarningContainer, bg = WarningContainer)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(R.string.rem_perm_title), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text(stringResource(R.string.rem_perm_sub), style = MaterialTheme.typography.bodySmall, color = OnDarkMuted)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    PrimaryButton(stringResource(R.string.perm_allow), Icons.Filled.Notifications, onClick = {
                        if (!com.zapks.saltuk.notify.SystemReadiness.openNotificationSettings(ctx)) { /* لا شيء: المتجر غير متاح */ }
                        recheck++
                    })
                }
            }
            DarkCard {
                PickRow(stringResource(R.string.rem_type), typeName(s.reminderType)) { pickType = true }
                HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                // «صوت» وحدها لا تقول شيئاً: نعرض النغمة الفعلية ونفتح إعدادات القناة
                HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                PickRow(stringResource(R.string.rem_apply_all), stringResource(R.string.rem_apply_all_sub)) { pickAll = true }
                HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                PickRow(stringResource(R.string.rem_tone), stringResource(R.string.rem_tone_system)) {
                    runCatching {
                        val id = "prayer_" + s.reminderType.name.lowercase()
                        ctx.startActivity(Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
                            .putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName)
                            .putExtra(Settings.EXTRA_CHANNEL_ID, id)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }
                }
            }
            FIVE.forEach { p ->
                val r = s.reminders.getValue(p)
                SectionLabel(if (p == Prayer.SUNRISE) NotificationHelper.prayerName(ctx, p) else stringResource(R.string.adhan_section_fmt, NotificationHelper.prayerName(ctx, p)))
                DarkCard {
                    ToggleRow(stringResource(R.string.rem_enable), if (!notifOkNow) stringResource(R.string.rem_perm_blocked) else null, r.on, enabled = notifOkNow) { vm.set("rem_${p.name}_on", if (it) "1" else "0") }
                    if (r.on) {
                        HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                        PickRow(stringResource(R.string.rem_time), beforeText(r.minutes, ar)) { pickTime = p }
                    }
                }
            }
            SectionLabel(stringResource(R.string.p2_fajr_section))
            DarkCard {
                ToggleRow(stringResource(R.string.p2_fajr_enable), null, p2.fajrEnabled, enabled = notifOkNow) { vm.set(Phase2Settings.K_FAJR_ON, if (it) "1" else "0") }
                if (p2.fajrEnabled) {
                    Cap(stringResource(R.string.p2_fajr_offset))
                    DarkChips(listOf(0, 10, 20, 30, 45, 60).map { it.toString() to com.zapks.saltuk.ui.digits(pluralStringResource(R.plurals.p2_minutes_pl, it, it)) }, p2.fajrOffsetMin.toString()) { vm.set(Phase2Settings.K_FAJR_OFFSET, it) }
                    Cap(stringResource(R.string.p2_fajr_snooze))
                    DarkChips(listOf(5, 10, 15).map { it.toString() to com.zapks.saltuk.ui.digits(pluralStringResource(R.plurals.p2_minutes_pl, it, it)) }, p2.fajrSnoozeMin.toString()) { vm.set(Phase2Settings.K_FAJR_SNOOZE, it) }
                    Cap(stringResource(R.string.p2_fajr_max))
                    DarkChips(listOf(0, 1, 2, 3, 5).map { it.toString() to it.toString() }, p2.fajrMaxSnooze.toString()) { vm.set(Phase2Settings.K_FAJR_MAX, it) }
                    Cap(stringResource(R.string.p2_fajr_sound))
                    DarkChips(listOf("" to stringResource(R.string.p2_system_alarm)) + adhans.map { it.id to aTitle(it.id) }, p2.fajrSound) { vm.set(Phase2Settings.K_FAJR_SOUND, it) }
                }
            }
            SectionLabel(stringResource(R.string.p2_dhikr_section))
            DarkCard {
                ToggleRow(stringResource(R.string.p2_dhikr_morning), null, p2.dhikrMorningOn) { vm.set(Phase2Settings.K_DK_M_ON, if (it) "1" else "0") }
                if (p2.dhikrMorningOn) SecondaryButton(p2.dhikrMorningTime, onClick = { pickHm(p2.dhikrMorningTime, Phase2Settings.K_DK_M_TIME) })
                HorizontalDivider(Modifier.padding(top = 6.dp), color = Color.White.copy(alpha = 0.12f))
                ToggleRow(stringResource(R.string.p2_dhikr_evening), null, p2.dhikrEveningOn) { vm.set(Phase2Settings.K_DK_E_ON, if (it) "1" else "0") }
                if (p2.dhikrEveningOn) SecondaryButton(p2.dhikrEveningTime, onClick = { pickHm(p2.dhikrEveningTime, Phase2Settings.K_DK_E_TIME) })
            }
        }
    }
    if (pickType) {
        ChoiceDialog(
            Icons.Filled.NotificationsActive, stringResource(R.string.rem_sound), AlertType.values().toList(), { typeName(it) }, { s.reminderType == it },
            onPick = { t -> pickType = false; vm.set("rem_type", t.name) }, onDismiss = { pickType = false }
        )
    }
    // من 1 إلى 90 دقيقة، مع القيم الشائعة أولاً
    val offsetChoices = listOf(1, 2, 3, 4, 5, 10, 15, 20, 25, 30, 35, 40, 45, 50, 55, 60, 75, 90)
    pickTime?.let { p ->
        ChoiceDialog(
            Icons.Filled.Schedule, stringResource(R.string.rem_pick_time), offsetChoices,
            { beforeText(it, ar) }, { s.reminders.getValue(p).minutes == it },
            onPick = { m -> pickTime = null; vm.set("rem_${p.name}_min", m.toString()) }, onDismiss = { pickTime = null }
        )
    }
    if (pickAll) {
        ChoiceDialog(
            Icons.Filled.Schedule, stringResource(R.string.rem_apply_all), offsetChoices,
            { beforeText(it, ar) }, { false },
            onPick = { m ->
                pickAll = false
                // نفس وقت التنبيه للصلوات الخمس، دون تغيير مفاتيح التشغيل
                FIVE.forEach { p -> vm.set("rem_${p.name}_min", m.toString()) }
            },
            onDismiss = { pickAll = false }
        )
    }
}
