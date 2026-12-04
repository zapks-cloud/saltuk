package com.zapks.saltuk.feature.settings

import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zapks.saltuk.R
import com.zapks.saltuk.data.SettingsRepository
import com.zapks.saltuk.domain.Prayer
import com.zapks.saltuk.feature.FeatureFlags
import com.zapks.saltuk.feature.Phase2Settings
import com.zapks.saltuk.feature.adhan.AdhanManifest
import com.zapks.saltuk.feature.adhan.AdhanPlayerService
import com.zapks.saltuk.feature.silent.SilentModeController
import com.zapks.saltuk.notify.NotificationHelper
import com.zapks.saltuk.ui.*
import com.zapks.saltuk.ui.theme.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class Phase2ViewModel @Inject constructor(private val repo: SettingsRepository) : ViewModel() {
    val state: StateFlow<Phase2Settings> = repo.rawPrefs.map { Phase2Settings.parse(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Phase2Settings())
    fun set(key: String, value: String) { viewModelScope.launch { repo.set(key, value) } }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChipRow(options: List<Pair<String, String>>, selected: String, onSelect: (String) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { (v, label) -> FilterChip(selected == v, { onSelect(v) }, label = { Text(label) }) }
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
        Switch(checked, onChange)
    }
}

private fun openSettings(ctx: Context, action: String, pkg: Boolean = true) {
    val i = Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    if (pkg) i.data = Uri.parse("package:${ctx.packageName}")
    runCatching { ctx.startActivity(i) }.onFailure {
        runCatching { ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }
}

/** إعدادات المرحلة الثانية: الأذان، وضع الصامت، منبه الفجر، تذكير الأذكار، مع شرح كل إذن بالعربية. */
@Composable
fun Phase2SettingsScreen(onBack: () -> Unit, vm: Phase2ViewModel = hiltViewModel()) {
    val st by vm.state.collectAsState()
    val ctx = LocalContext.current
    val adhans = remember { AdhanManifest.available(ctx) }
    val ar = isArabic()
    val silent = remember { SilentModeController(ctx) }
    var policy by remember { mutableStateOf(silent.hasPolicyAccess()) }
    val lifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val obs = androidx.lifecycle.LifecycleEventObserver { _, e -> if (e == androidx.lifecycle.Lifecycle.Event.ON_RESUME) policy = silent.hasPolicyAccess() }
        lifecycle.addObserver(obs); onDispose { lifecycle.removeObserver(obs) }
    }
    val playing by AdhanPlayerService.running.collectAsState()
    fun adhanTitle(id: String): String = adhans.firstOrNull { it.id == id }?.let { if (ar) it.titleAr.ifBlank { it.titleEn } else it.titleEn.ifBlank { it.titleAr } } ?: id
    val adhanOptions = listOf("" to stringResource(R.string.p2_none)) + adhans.map { it.id to adhanTitle(it.id) }

    Scaffold(topBar = { SaltukTopBar(stringResource(R.string.p2_settings_title), onBack) }, containerColor = Surface) { pad ->
        Column(Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 32.dp)) {
            if (FeatureFlags.ADHAN) {
                SectionLabel(stringResource(R.string.p2_adhan_section))
                SoftCard {
                    if (adhans.isEmpty()) Text(stringResource(R.string.p2_adhan_empty), style = MaterialTheme.typography.bodyMedium, color = OnSurfaceVariant)
                    else {
                        listOf(Prayer.FAJR, Prayer.DHUHR, Prayer.ASR, Prayer.MAGHRIB, Prayer.ISHA).forEach { p ->
                            Text(NotificationHelper.prayerName(ctx, p), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
                            ChipRow(adhanOptions, st.adhanIds[p] ?: "") { vm.set(Phase2Settings.adhanKey(p), it) }
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(stringResource(R.string.p2_adhan_preview), style = MaterialTheme.typography.titleMedium)
                        adhans.forEach { a ->
                            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(adhanTitle(a.id), Modifier.weight(1f))
                                IconButton(onClick = { if (playing) AdhanPlayerService.stop(ctx) else AdhanPlayerService.play(ctx, a.id, null, true) }) {
                                    Icon(if (playing) Icons.Filled.Stop else Icons.Filled.PlayArrow, stringResource(R.string.p2_adhan_preview), tint = Primary)
                                }
                            }
                        }
                        Text(stringResource(R.string.p2_adhan_note), style = MaterialTheme.typography.bodySmall, color = OnSurfaceVariant)
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(stringResource(R.string.p2_fullscreen_why), style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(8.dp))
                    SecondaryButton(stringResource(R.string.p2_fullscreen_open), onClick = {
                        if (Build.VERSION.SDK_INT >= 34) openSettings(ctx, Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT)
                        else openSettings(ctx, Settings.ACTION_APP_NOTIFICATION_SETTINGS.also { }, false)
                    })
                }
            }
            if (FeatureFlags.SILENT_MODE) {
                SectionLabel(stringResource(R.string.p2_silent_section))
                SoftCard {
                    SwitchRow(stringResource(R.string.p2_silent_enable), st.silentEnabled) { vm.set(Phase2Settings.K_SILENT_ON, if (it) "1" else "0") }
                    Text(stringResource(R.string.p2_silent_type), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
                    ChipRow(listOf("vibrate" to stringResource(R.string.p2_vibrate), "silent" to stringResource(R.string.p2_silent)), st.silentType) { vm.set(Phase2Settings.K_SILENT_TYPE, it) }
                    Text(stringResource(R.string.p2_silent_window), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
                    ChipRow(listOf(5, 10, 15, 20, 30, 45).map { it.toString() to stringResource(R.string.p2_minutes, it) }, st.silentWindowMin.toString()) { vm.set(Phase2Settings.K_SILENT_WINDOW, it) }
                    Spacer(Modifier.height(12.dp))
                    if (!policy) {
                        Text(stringResource(R.string.p2_policy_why), style = MaterialTheme.typography.bodyMedium, color = ErrorColor)
                        Spacer(Modifier.height(8.dp))
                        PrimaryButton(stringResource(R.string.p2_policy_open), onClick = { openSettings(ctx, Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS, false) })
                    } else Text(stringResource(R.string.p2_policy_ok), style = MaterialTheme.typography.bodyMedium, color = Primary)
                }
            }
            if (FeatureFlags.FAJR_ALARM) {
                SectionLabel(stringResource(R.string.p2_fajr_section))
                SoftCard {
                    SwitchRow(stringResource(R.string.p2_fajr_enable), st.fajrEnabled) { vm.set(Phase2Settings.K_FAJR_ON, if (it) "1" else "0") }
                    Text(stringResource(R.string.p2_fajr_offset), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
                    ChipRow(listOf(0, 10, 20, 30, 45, 60).map { it.toString() to stringResource(R.string.p2_minutes, it) }, st.fajrOffsetMin.toString()) { vm.set(Phase2Settings.K_FAJR_OFFSET, it) }
                    Text(stringResource(R.string.p2_fajr_snooze), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
                    ChipRow(listOf(5, 10, 15).map { it.toString() to stringResource(R.string.p2_minutes, it) }, st.fajrSnoozeMin.toString()) { vm.set(Phase2Settings.K_FAJR_SNOOZE, it) }
                    Text(stringResource(R.string.p2_fajr_max), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
                    ChipRow(listOf(0, 1, 2, 3, 5).map { it.toString() to it.toString() }, st.fajrMaxSnooze.toString()) { vm.set(Phase2Settings.K_FAJR_MAX, it) }
                    Text(stringResource(R.string.p2_fajr_sound), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
                    ChipRow(listOf("" to stringResource(R.string.p2_system_alarm)) + adhans.map { it.id to adhanTitle(it.id) }, st.fajrSound) { vm.set(Phase2Settings.K_FAJR_SOUND, it) }
                }
            }
            if (FeatureFlags.DHIKR) {
                SectionLabel(stringResource(R.string.p2_dhikr_section))
                SoftCard {
                    fun pick(initial: String, key: String) {
                        val hm = Phase2Settings.parseHm(initial) ?: (6 to 0)
                        TimePickerDialog(ctx, { _, h, m -> vm.set(key, "%02d:%02d".format(h, m)) }, hm.first, hm.second, true).show()
                    }
                    SwitchRow(stringResource(R.string.p2_dhikr_morning), st.dhikrMorningOn) { vm.set(Phase2Settings.K_DK_M_ON, if (it) "1" else "0") }
                    SecondaryButton(st.dhikrMorningTime, onClick = { pick(st.dhikrMorningTime, Phase2Settings.K_DK_M_TIME) })
                    SwitchRow(stringResource(R.string.p2_dhikr_evening), st.dhikrEveningOn) { vm.set(Phase2Settings.K_DK_E_ON, if (it) "1" else "0") }
                    SecondaryButton(st.dhikrEveningTime, onClick = { pick(st.dhikrEveningTime, Phase2Settings.K_DK_E_TIME) })
                }
            }
        }
    }
}
