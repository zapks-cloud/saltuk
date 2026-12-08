package com.zapks.saltuk.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.zapks.saltuk.R
import com.zapks.saltuk.domain.AlertType
import com.zapks.saltuk.domain.Prayer
import com.zapks.saltuk.feature.Phase2Settings
import com.zapks.saltuk.feature.adhan.AdhanManifest
import com.zapks.saltuk.feature.adhan.AdhanPlayerService
import com.zapks.saltuk.notify.NotificationHelper
import com.zapks.saltuk.ui.*
import com.zapks.saltuk.ui.theme.*

private val FIVE = listOf(Prayer.FAJR, Prayer.DHUHR, Prayer.ASR, Prayer.MAGHRIB, Prayer.ISHA)

/** صف بمفتاح تشغيل بنمط التطبيق الداكن. */
@Composable
private fun ToggleRow(title: String, sub: String? = null, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().clickable { onChange(!checked) }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = Color.White)
            if (sub != null) Text(sub, style = MaterialTheme.typography.bodySmall, color = OnDarkMuted)
        }
        Switch(
            checked = checked, onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedTrackColor = Teal, checkedThumbColor = Color.White, uncheckedTrackColor = Color.White.copy(alpha = 0.2f), uncheckedThumbColor = Color.White)
        )
    }
}

/** صف اختيار: العنوان والقيمة الحالية تحته وسهم. */
@Composable
private fun PickRow(title: String, value: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = Color.White)
            Text(value, style = MaterialTheme.typography.bodySmall, color = GoldLight)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, null, tint = OnDarkMuted)
    }
}

/** صفحة «إعدادات الأذان»: مستوى الصوت، التشغيل في الوضع الصامت، ثم أقسام الصلوات الخمس. */
@Composable
fun AdhanSettingsScreen(onBack: () -> Unit, vm: SettingsViewModel = hiltViewModel()) {
    val p2 by vm.p2.collectAsState()
    val ctx = LocalContext.current
    val ar = isArabic()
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
            DarkCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.adhan_volume), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Text("${vol.toInt()}%".localDigits(ar), style = MaterialTheme.typography.titleSmall, color = GoldLight)
                }
                Slider(
                    value = vol, onValueChange = { vol = Math.round(it / 5f) * 5f }, valueRange = 10f..100f, steps = 17,
                    onValueChangeFinished = { vm.set(Phase2Settings.K_ADHAN_VOL, vol.toInt().toString()) },
                    colors = SliderDefaults.colors(thumbColor = Gold, activeTrackColor = Teal, inactiveTrackColor = Color.White.copy(alpha = 0.2f))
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
            FIVE.forEach { p ->
                val name = NotificationHelper.prayerName(ctx, p)
                val on = p2.adhanIds.containsKey(p)
                SectionLabel(stringResource(R.string.adhan_section_fmt, name))
                DarkCard {
                    ToggleRow(stringResource(R.string.adhan_enable), null, on) { v ->
                        vm.set(Phase2Settings.adhanKey(p), if (v) current else "")
                    }
                    if (on) {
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
        }
    }
    pick?.let { p ->
        ChoiceDialog(
            Icons.Filled.Campaign, stringResource(R.string.adhan_pick_sound), adhans, { title(it.id) }, { p2.adhanIds[p] == it.id },
            onPick = { a -> pick = null; vm.set(Phase2Settings.adhanKey(p), a.id) },
            onDismiss = { pick = null }
        )
    }
}

/** صفحة «تنبيه بقرب موعد الأذان»: نوع التنبيه، ثم لكل صلاة مفتاح تشغيل ووقت التنبيه بالدقائق. */
@Composable
fun ReminderSettingsScreen(onBack: () -> Unit, vm: SettingsViewModel = hiltViewModel()) {
    val s by vm.settings.collectAsState()
    val ctx = LocalContext.current
    val ar = isArabic()
    var pickTime by remember { mutableStateOf<Prayer?>(null) }
    var pickType by remember { mutableStateOf(false) }
    fun typeName(t: AlertType) = ctx.getString(when (t) { AlertType.NOTIFICATION -> R.string.type_notification; AlertType.SOUND -> R.string.type_sound; AlertType.SILENT -> R.string.type_silent })

    Column(Modifier.fillMaxSize().background(MintBg)) {
        SaltukTopBar(stringResource(R.string.rem_page_title), onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 24.dp)) {
            Spacer(Modifier.height(8.dp))
            DarkCard { PickRow(stringResource(R.string.rem_sound), typeName(s.reminderType)) { pickType = true } }
            FIVE.forEach { p ->
                val r = s.reminders.getValue(p)
                SectionLabel(stringResource(R.string.adhan_section_fmt, NotificationHelper.prayerName(ctx, p)))
                DarkCard {
                    ToggleRow(stringResource(R.string.rem_enable), null, r.on) { vm.set("rem_${p.name}_on", if (it) "1" else "0") }
                    if (r.on) {
                        HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                        PickRow(stringResource(R.string.rem_time), stringResource(R.string.rem_before_fmt, "${r.minutes}".localDigits(ar))) { pickTime = p }
                    }
                }
            }
        }
    }
    if (pickType) {
        ChoiceDialog(
            Icons.Filled.NotificationsActive, stringResource(R.string.rem_sound), AlertType.values().toList(), { typeName(it) }, { s.reminderType == it },
            onPick = { t -> pickType = false; vm.set("rem_type", t.name) }, onDismiss = { pickType = false }
        )
    }
    pickTime?.let { p ->
        ChoiceDialog(
            Icons.Filled.Schedule, stringResource(R.string.rem_pick_time), listOf(5, 10, 15, 20, 30, 45, 60),
            { ctx.getString(R.string.rem_before_fmt, "$it".localDigits(ar)) }, { s.reminders.getValue(p).minutes == it },
            onPick = { m -> pickTime = null; vm.set("rem_${p.name}_min", m.toString()) }, onDismiss = { pickTime = null }
        )
    }
}
