package com.zapks.saltuk.ui.screens

import android.Manifest
import android.app.AlarmManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.*
import androidx.compose.foundation.Image
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.zapks.saltuk.BuildConfig
import com.zapks.saltuk.R
import com.zapks.saltuk.domain.Authorities
import com.zapks.saltuk.domain.PrayerCalculator
import com.zapks.saltuk.ui.*
import com.zapks.saltuk.ui.theme.*
import java.time.Instant
import java.time.ZoneId

const val PRIVACY_URL = "https://github.com/zapks-cloud/saltuk/blob/main/PRIVACY.md"

/** الشاشة 8: حول التطبيق، مصادر البيانات وإسناد GeoNames والتصميم (CC BY 4.0). */
@Composable
fun AboutScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val ar = isArabic()
    var showPrivacy by remember { mutableStateOf(false) }
    var showSources by remember { mutableStateOf(false) }
    // سياسة الخصوصية مضمّنة في التطبيق: تُقرأ دون إنترنت
    val privacyText = remember {
        runCatching { ctx.assets.open("privacy.md").bufferedReader().use { it.readText() } }.getOrDefault("")
    }
    Scaffold(topBar = { SaltukTopBar(stringResource(R.string.about_title), onBack) }, containerColor = MintBg) { pad ->
        Column(Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(96.dp).background(Teal, RoundedCornerShape(28.dp)), contentAlignment = Alignment.Center) {
                androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(R.drawable.saltuk_logo), null, modifier = Modifier.size(72.dp))
            }
            Spacer(Modifier.height(12.dp))
            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium, color = InkText)
            Surface(shape = CircleShape, color = Gold) {
                Text(stringResource(R.string.about_version, BuildConfig.VERSION_NAME.localDigits(ar)), Modifier.padding(horizontal = 12.dp, vertical = 3.dp), style = MaterialTheme.typography.labelMedium, color = DarkCard)
            }
            Text(stringResource(R.string.about_desc), Modifier.padding(vertical = 12.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium, color = MutedText)
            // الاعتمادات الطويلة في صفحة مستقلة، وبقيت بطاقة قصيرة تشير إليها
            SoftCard(Modifier.clickable { showSources = true }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconCircle(Icons.Filled.LibraryBooks)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.about_sources_row), style = MaterialTheme.typography.titleMedium, color = InkText)
                        Text(stringResource(R.string.about_sources_sub), style = MaterialTheme.typography.bodySmall, color = MutedText)
                    }
                    Icon(chevronForward(), null, tint = MutedText)
                }
            }
            Spacer(Modifier.height(10.dp))
            // حالة التراخيص: نذكرها كما هي، وغير المؤكد يُعرض للمراجعة بدل ادعاء إذن
            SoftCard {
                Text(stringResource(R.string.about_content_title), style = MaterialTheme.typography.titleLarge, color = InkText)
                Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.about_content_body), style = MaterialTheme.typography.bodyMedium, color = MutedText)
            }
            Spacer(Modifier.height(10.dp))
            SoftCard {
                AboutAction(Icons.Filled.MailOutline, stringResource(R.string.about_contact)) {
                    runCatching {
                        ctx.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:"))
                            .putExtra(Intent.EXTRA_SUBJECT, ctx.getString(R.string.about_contact_subject)))
                    }
                }
                HorizontalDivider(Modifier.padding(vertical = 8.dp), color = MintLine)
                AboutAction(Icons.Filled.BugReport, stringResource(R.string.about_report)) {
                    runCatching {
                        ctx.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:"))
                            .putExtra(Intent.EXTRA_SUBJECT, ctx.getString(R.string.about_report_subject))
                            .putExtra(Intent.EXTRA_TEXT, ctx.getString(R.string.about_report_body, BuildConfig.VERSION_NAME)))
                    }
                }
                HorizontalDivider(Modifier.padding(vertical = 8.dp), color = MintLine)
                AboutAction(Icons.Filled.Share, stringResource(R.string.about_share)) {
                    runCatching {
                        ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain")
                            .putExtra(Intent.EXTRA_TEXT, ctx.getString(R.string.about_share_body)), null))
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            SoftCard(Modifier.clickable { showPrivacy = true }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconCircle(Icons.Filled.PrivacyTip)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.about_privacy), style = MaterialTheme.typography.titleMedium, color = InkText)
                        Text(stringResource(R.string.about_privacy_sub), style = MaterialTheme.typography.bodySmall, color = MutedText)
                    }
                    Icon(chevronForward(), null, tint = MutedText)
                }
            }
            Text(stringResource(R.string.about_footer), Modifier.padding(top = 20.dp), style = MaterialTheme.typography.bodySmall, color = MutedText, textAlign = TextAlign.Center)
        }
    }
    if (showSources) {
        androidx.compose.ui.window.Dialog(
            onDismissRequest = { showSources = false },
            properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Card(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp).heightIn(max = 600.dp),
                shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = MintCard)
            ) {
                Column(Modifier.padding(16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(stringResource(R.string.about_sources_row), style = MaterialTheme.typography.titleLarge, color = InkText)
                    Text(stringResource(R.string.about_adhan_title), style = MaterialTheme.typography.titleMedium, color = InkText)
                    Text(stringResource(R.string.about_adhan_body), style = MaterialTheme.typography.bodyMedium, color = MutedText)
                    Text(stringResource(R.string.about_geonames_title), style = MaterialTheme.typography.titleMedium, color = InkText)
                    Text(stringResource(R.string.about_geonames_body), style = MaterialTheme.typography.bodyMedium, color = MutedText)
                    Text(stringResource(R.string.about_audio_title), style = MaterialTheme.typography.titleMedium, color = InkText)
                    Text(stringResource(R.string.about_audio_body), style = MaterialTheme.typography.bodyMedium, color = MutedText)
                    Text(stringResource(R.string.about_design_title), style = MaterialTheme.typography.titleMedium, color = InkText)
                    Text(stringResource(R.string.about_design_body), style = MaterialTheme.typography.bodyMedium, color = MutedText)
                    HorizontalDivider(color = MintLine)
                    Text(stringResource(R.string.about_oss_title), style = MaterialTheme.typography.titleMedium, color = InkText)
                    licences().forEach { l ->
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(l.title, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = InkText)
                            Surface(shape = CircleShape, color = MintSoft) {
                                Text(l.kind, Modifier.padding(horizontal = 8.dp, vertical = 2.dp), style = MaterialTheme.typography.labelSmall, color = InkText)
                            }
                        }
                    }
                }
                Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = { showSources = false }) { Text(stringResource(R.string.common_close), color = MutedText) }
                }
            }
        }
    }
    if (showPrivacy) {
        androidx.compose.ui.window.Dialog(
            onDismissRequest = { showPrivacy = false },
            properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Card(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp).heightIn(max = 560.dp),
                shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = MintCard)
            ) {
                Column(Modifier.padding(16.dp).verticalScroll(rememberScrollState())) {
                    Text(stringResource(R.string.about_privacy), style = MaterialTheme.typography.titleLarge, color = InkText)
                    Spacer(Modifier.height(8.dp))
                    Text(privacyText, style = MaterialTheme.typography.bodyMedium, color = InkText)
                }
                Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = { runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(PRIVACY_URL))) } }) {
                        Text(stringResource(R.string.about_privacy_open), color = Teal)
                    }
                    TextButton(onClick = { showPrivacy = false }) { Text(stringResource(R.string.common_close), color = MutedText) }
                }
            }
        }
    }
}

private fun hasPerm(ctx: android.content.Context, p: String) = ContextCompat.checkSelfPermission(ctx, p) == PackageManager.PERMISSION_GRANTED

/** الشاشة 9: الأذونات بنمط بطاقات داكنة مع حالة كل إذن. */
@Composable
fun PermissionsScreen(onBack: () -> Unit, vm: SettingsViewModel = hiltViewModel()) {
    val ctx = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) { tick++; onPauseOrDispose { } }
    val locLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { tick++ }
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { tick++ }
    fun appSettings() = runCatching {
        ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
    val locOk = tick >= 0 && (hasPerm(ctx, Manifest.permission.ACCESS_FINE_LOCATION) || hasPerm(ctx, Manifest.permission.ACCESS_COARSE_LOCATION))
    val notifOk = tick >= 0 && NotificationManagerCompat.from(ctx).areNotificationsEnabled()
    val exactOk = tick >= 0 && (Build.VERSION.SDK_INT < 31 || (ctx.getSystemService(android.content.Context.ALARM_SERVICE) as AlarmManager).canScheduleExactAlarms())
    val batteryOk = tick >= 0 && com.zapks.saltuk.notify.SystemReadiness.batteryUnrestricted(ctx)
    val fullOk = tick >= 0 && com.zapks.saltuk.notify.SystemReadiness.fullScreenAllowed(ctx)
    val dndOk = tick >= 0 && com.zapks.saltuk.feature.silent.SilentModeController(ctx).hasPolicyAccess()
    val savedCity by vm.city.collectAsState()
    val hasSavedCity = tick >= 0 && savedCity != null
    Scaffold(topBar = { SaltukTopBar(stringResource(R.string.perm_title), onBack) }, containerColor = MintBg) { pad ->
        Column(Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh), modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(18.dp)) {
                    IconCircle(Icons.Filled.Shield, tint = Gold, bg = MaterialTheme.colorScheme.surfaceContainer)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(stringResource(R.string.perm_why_title), style = MaterialTheme.typography.titleMedium, color = InkText)
                        Text(stringResource(R.string.perm_why_body), style = MaterialTheme.typography.bodySmall, color = MutedText)
                    }
                }
            }
            // الموقع اختياري إذا كان المستخدم قد اختار مدينته يدوياً
            val cityChosen = hasSavedCity
            PermCard(Icons.Filled.LocationOn, R.string.perm_location_title,
                if (cityChosen) R.string.perm_location_optional else null, R.string.perm_location_body, locOk) {
                if (locOk) appSettings() else locLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
            }
            PermCard(Icons.Filled.Notifications, R.string.perm_notif_title, null, R.string.perm_notif_body, notifOk) {
                if (!notifOk && Build.VERSION.SDK_INT >= 33) notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) else appSettings()
            }
            PermCard(Icons.Filled.Alarm, R.string.perm_exact_title, null, R.string.perm_exact_body, exactOk) {
                openExactAlarmSettings(ctx)
            }
            PermCard(Icons.Filled.BatterySaver, R.string.perm_battery_title, null, R.string.perm_battery_body, batteryOk) {
                if (!com.zapks.saltuk.notify.SystemReadiness.openBatterySettings(ctx)) appSettings()
            }
            PermCard(Icons.Filled.DoNotDisturbOn, R.string.perm_dnd_title, null, R.string.perm_dnd_body, dndOk) {
                runCatching {
                    ctx.startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }
            }
            if (Build.VERSION.SDK_INT >= 34) {
                PermCard(Icons.Filled.Fullscreen, R.string.perm_fullscreen_title, null, R.string.perm_fullscreen_body, fullOk) {
                    if (!com.zapks.saltuk.notify.SystemReadiness.openFullScreenSettings(ctx)) appSettings()
                }
            }
        }
    }
}

private data class Licence(val title: String, val kind: String)

/** تراخيص المكتبات المستخدمة فعلاً في التطبيق. */
@Composable
private fun licences(): List<Licence> = listOf(
    Licence(stringResource(R.string.lic_adhan), "MIT"),
    Licence("AndroidX / Jetpack Compose", "Apache-2.0"),
    Licence("Kotlin / kotlinx.coroutines", "Apache-2.0"),
    Licence("Room", "Apache-2.0"),
    Licence("Hilt / Dagger", "Apache-2.0"),
    Licence("Glance (الودجات)", "Apache-2.0"),
    Licence(stringResource(R.string.lic_geonames), "CC BY 4.0"),
    Licence(stringResource(R.string.lic_design), "CC BY 4.0"),
    Licence(stringResource(R.string.lic_audio), "CC0")
)

/** سطر إجراء في «عن التطبيق»: أيقونة ونص وسهم */
@Composable
private fun AboutAction(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        IconCircle(icon)
        Spacer(Modifier.width(12.dp))
        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, color = InkText)
        Icon(chevronForward(), null, tint = MutedText)
    }
}

@Composable
private fun PermCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector, title: Int, optional: Int?, body: Int,
    granted: Boolean, onClick: () -> Unit
) {
    DarkCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconCircle(icon, bg = MaterialTheme.colorScheme.surfaceContainer)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(title), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                // الممنوح يبقى في سطر واحد مع علامة، والممنوع يشرح نتيجته ويقدّم زراً واحداً
                if (optional != null) Text(stringResource(optional), style = MaterialTheme.typography.labelSmall, color = GoldLight)
            }
            if (granted) {
                Icon(Icons.Filled.CheckCircle, stringResource(R.string.perm_granted), tint = AccessibleTeal, modifier = Modifier.size(22.dp))
            } else {
                Surface(shape = CircleShape, color = ErrorRed) {
                    Text(stringResource(R.string.perm_denied), Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                        style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }
        if (!granted) {
            Text(stringResource(body), Modifier.padding(vertical = 8.dp), style = MaterialTheme.typography.bodyMedium, color = OnDarkMuted)
            SecondaryButton(stringResource(R.string.perm_allow), Icons.Filled.Settings, onClick)
        }
    }
}


/** الشاشة 10: خطأ الموقع أو عدم وجود مدينة محفوظة. */
@Composable
fun ErrorScreen(onManual: () -> Unit, onDone: () -> Unit, locVm: LocationViewModel = hiltViewModel()) {
    val loc by locVm.state.collectAsState()
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { res ->
        if (res.values.any { it }) locVm.detect { ok -> if (ok) onDone() }
    }
    Box(Modifier.fillMaxSize().background(MintBg)) {
        StarPattern(Modifier.fillMaxSize(), color = Teal.copy(alpha = 0.04f))
        Column(Modifier.fillMaxSize().systemBarsPadding().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Box(Modifier.size(170.dp).background(MintCard, CircleShape), contentAlignment = Alignment.Center) {
                Box(Modifier.size(120.dp).background(MaterialTheme.colorScheme.surfaceContainerHigh, CircleShape), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.LocationOff, null, tint = Teal, modifier = Modifier.size(52.dp))
                }
            }
            Spacer(Modifier.height(24.dp))
            Text(stringResource(R.string.err_title), style = MaterialTheme.typography.headlineSmall, color = InkText, textAlign = TextAlign.Center)
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.err_body), style = MaterialTheme.typography.bodyLarge, color = MutedText, textAlign = TextAlign.Center)
            Spacer(Modifier.height(28.dp))
            PrimaryButton(stringResource(R.string.err_retry), Icons.Filled.Refresh, enabled = loc != LocState.LOADING, onClick = {
                launcher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
            })
            Spacer(Modifier.height(12.dp))
            SecondaryButton(stringResource(R.string.err_manual), Icons.Filled.Checklist, onManual)
            if (loc == LocState.LOADING) { Spacer(Modifier.height(12.dp)); CircularProgressIndicator(color = Teal) }
            Spacer(Modifier.height(24.dp))
            Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh), modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.err_tip), Modifier.padding(18.dp), style = MaterialTheme.typography.bodySmall, color = MutedText)
            }
        }
    }
}

/** الشاشة 11: إعادة حساب المواقيت وعرض تاريخ آخر حساب ناجح (دون اتصال). */
@Composable
fun RefreshScreen(onBack: () -> Unit, vm: SettingsViewModel = hiltViewModel()) {
    val s by vm.settings.collectAsState()
    val city by vm.city.collectAsState()
    val ctx = LocalContext.current
    val ar = isArabic()
    var busy by remember { mutableStateOf(false) }
    var done by remember { mutableStateOf(false) }
    Scaffold(topBar = { SaltukTopBar(stringResource(R.string.refresh_title), onBack) }, containerColor = MintBg) { pad ->
        Column(Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            DarkCard {
                // شريحة محايدة بدل لون التحذير: «دون إنترنت» ليست خطأً
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                    Row(Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.CloudOff, null, Modifier.size(18.dp), tint = OnDarkMuted)
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.refresh_offline), style = MaterialTheme.typography.labelMedium, color = OnDarkMuted)
                    }
                }
                val c = city
                InfoLine(Icons.Filled.LocationOn, stringResource(R.string.refresh_city), c?.let { "${cityName(it, ar)}، ${countryName(it.countryCode, ar)}" } ?: "-")
                InfoLine(Icons.Filled.Calculate, stringResource(R.string.refresh_method),
                    c?.let {
                        stringResource(
                            if (PrayerCalculator.effectiveAuthority(s, it) == Authorities.MA_HABOUS) R.string.method_MA_HABOUS
                            else methodNameRes(PrayerCalculator.effectiveMethod(s, it))
                        )
                    } ?: "-")
                val last = if (s.lastCalculation == 0L) stringResource(R.string.refresh_never) else {
                    val z = c?.let { PrayerCalculator.zone(s, it) } ?: ZoneId.systemDefault()
                    val t = Instant.ofEpochMilli(s.lastCalculation).atZone(z)
                    "${gregorianString(t.toLocalDate(), ar, "d MMMM yyyy")} - ${formatTime(t, ar)}"
                }
                InfoLine(Icons.Filled.History, stringResource(R.string.refresh_last_calc), last)
            }
            PrimaryButton(stringResource(R.string.refresh_now), Icons.Filled.Refresh, enabled = city != null && !busy, onClick = {
                busy = true; done = false
                vm.recalculate { busy = false; done = true }
            })
            if (busy) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = AccessibleTeal)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.refresh_working), style = MaterialTheme.typography.bodySmall, color = OnDarkMuted)
                }
            } else if (done) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.CheckCircle, null, Modifier.size(18.dp), tint = AccessibleTeal)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.refresh_done), style = MaterialTheme.typography.bodySmall, color = AccessibleTeal)
                }
            }
            Text(stringResource(R.string.refresh_note), Modifier.fillMaxWidth(), style = MaterialTheme.typography.bodySmall, color = MutedText, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun InfoLine(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        IconCircle(icon, bg = MaterialTheme.colorScheme.surfaceContainer)
        Spacer(Modifier.width(12.dp))
        Column {
            Text(label, style = MaterialTheme.typography.bodySmall, color = OnDarkMuted)
            Text(value, style = MaterialTheme.typography.titleMedium, color = Color.White)
        }
    }
}
