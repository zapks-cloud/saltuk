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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.batoulapps.adhan.CalculationMethod
import com.batoulapps.adhan.HighLatitudeRule
import com.zapks.saltuk.R
import com.zapks.saltuk.data.SettingsRepository
import com.zapks.saltuk.domain.AlertType
import com.zapks.saltuk.domain.Authorities
import com.zapks.saltuk.domain.Prayer
import com.zapks.saltuk.feature.Phase2Settings
import com.zapks.saltuk.data.SavedCity
import com.zapks.saltuk.domain.AppSettings
import com.zapks.saltuk.domain.TimeFormat
import com.zapks.saltuk.ui.chevronForward
import com.zapks.saltuk.notify.AdhanTestRunner
import com.zapks.saltuk.notify.SystemReadiness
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

/** ملخص إزاحات الدقائق: «لا تعديل» أو «الفجر +3 · العشاء -2» */
@Composable
private fun adjSummary(ar: Boolean): String {
    val parts = Prayer.values().toList().mapNotNull { p ->
        val v = PrayerAdjustState.of(p.name)
        if (v == 0) null else "${stringResource(prayerNameRes(p))} ${if (v > 0) "+" else "-"}${digits(Math.abs(v))}"
    }
    return if (parts.isEmpty()) stringResource(R.string.set_prayer_adj_none) else parts.joinToString(" · ")
}

/** نافذة تعديل دقائق كل صلاة بحدود -30 إلى +30 */
@Composable
private fun PrayerAdjustDialog(current: (Prayer) -> Int, onChange: (Prayer, Int) -> Unit, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Card(Modifier.fillMaxWidth().padding(horizontal = 24.dp), shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = DarkCard)) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                IconCircle(Icons.Filled.AccessTime, tint = GoldDark, bg = MaterialTheme.colorScheme.surfaceContainerHigh, size = 48.dp)
                Spacer(Modifier.height(10.dp))
                Text(stringResource(R.string.set_prayer_adj), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                Text(stringResource(R.string.set_prayer_adj_sub), style = MaterialTheme.typography.bodySmall, color = OnDarkMuted, textAlign = TextAlign.Center)
                Spacer(Modifier.height(8.dp))
                Prayer.values().toList().forEach { p ->
                    val v = current(p)
                    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(prayerNameRes(p)), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
                        IconButton(onClick = { onChange(p, v - 1) }, enabled = v > -30) { Icon(Icons.Filled.Remove, stringResource(R.string.set_minus), tint = OnDarkMuted) }
                        Text(if (v == 0) "0" else (if (v > 0) "+" else "-") + digits(Math.abs(v)), style = MaterialTheme.typography.titleMedium, color = Gold)
                        IconButton(onClick = { onChange(p, v + 1) }, enabled = v < 30) { Icon(Icons.Filled.Add, stringResource(R.string.set_plus), tint = OnDarkMuted) }
                    }
                }
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_ok), color = OnDarkMuted) }
            }
        }
    }
}

private fun hlSubRes(r: HighLatitudeRule) = when (r) {
    HighLatitudeRule.MIDDLE_OF_THE_NIGHT -> R.string.hl_middle_sub
    HighLatitudeRule.SEVENTH_OF_THE_NIGHT -> R.string.hl_seventh_sub
    else -> R.string.hl_twilight_sub
}

/** الزوايا تحت اسم كل طريقة: «الفجر 19.5° · العشاء 17.5°» */
private fun anglesText(m: CalculationMethod, ar: Boolean): String {
    val p = m.parameters
    val fajr = "%.1f".format(Locale.ENGLISH, p.fajrAngle)
    val isha = if (p.ishaAngle > 0) "%.1f".format(Locale.ENGLISH, p.ishaAngle) else "90"
    return "الفجر $fajr° · العشاء $isha°"
}

/** أسماء عربية للمدن الشائعة في المناطق الزمنية؛ غيرها يظهر باسم المدينة من المعرّف. */
private val tzCityAr = mapOf(
    "Africa/Casablanca" to "الدار البيضاء", "Africa/El_Aaiun" to "العيون", "Africa/Algiers" to "الجزائر", "Africa/Tunis" to "تونس",
    "Africa/Tripoli" to "طرابلس", "Africa/Cairo" to "القاهرة", "Africa/Khartoum" to "الخرطوم", "Africa/Nouakchott" to "نواكشوط",
    "Asia/Riyadh" to "الرياض", "Asia/Mecca" to "مكة المكرمة", "Asia/Dubai" to "دبي", "Asia/Qatar" to "الدوحة", "Asia/Kuwait" to "الكويت",
    "Asia/Bahrain" to "المنامة", "Asia/Muscat" to "مسقط", "Asia/Amman" to "عمّان", "Asia/Beirut" to "بيروت", "Asia/Damascus" to "دمشق",
    "Asia/Baghdad" to "بغداد", "Asia/Jerusalem" to "القدس", "Asia/Gaza" to "غزة", "Asia/Istanbul" to "إسطنبول", "Asia/Tehran" to "طهران",
    "Asia/Karachi" to "كراتشي", "Asia/Kolkata" to "دلهي", "Asia/Dhaka" to "دكا", "Asia/Jakarta" to "جاكرتا", "Asia/Kuala_Lumpur" to "كوالالمبور",
    "Asia/Singapore" to "سنغافورة", "Europe/London" to "لندن", "Europe/Paris" to "باريس", "Europe/Brussels" to "بروكسل",
    "Europe/Amsterdam" to "أمستردام", "Europe/Berlin" to "برلين", "Europe/Madrid" to "مدريد", "Europe/Rome" to "روما",
    "Europe/Lisbon" to "لشبونة", "Europe/Stockholm" to "ستوكهولم", "Europe/Oslo" to "أوسلو", "Europe/Moscow" to "موسكو",
    "America/New_York" to "نيويورك", "America/Chicago" to "شيكاغو", "America/Denver" to "دنفر", "America/Los_Angeles" to "لوس أنجلوس",
    "America/Toronto" to "تورونتو", "America/Montreal" to "مونتريال", "America/Sao_Paulo" to "ساو باولو",
    "Australia/Sydney" to "سيدني", "Australia/Melbourne" to "ملبورن", "Pacific/Auckland" to "أوكلاند", "UTC" to "التوقيت العالمي"
)

/** معرّفات قديمة تُخفى من القائمة. */
private val legacyZones = setOf(
    "Africa/Asmera", "Africa/Timbuktu", "America/Argentina/ComodRivadavia", "America/Atka", "America/Buenos_Aires",
    "America/Catamarca", "America/Coral_Harbour", "America/Cordoba", "America/Ensenada", "America/Fort_Wayne",
    "America/Godthab", "America/Indianapolis", "America/Jujuy", "America/Knox_IN", "America/Louisville", "America/Mendoza",
    "America/Montreal", "America/Nipigon", "America/Pangnirtung", "America/Porto_Acre", "America/Rainy_River",
    "America/Rosario", "America/Santa_Isabel", "America/Shiprock", "America/Thunder_Bay", "America/Virgin",
    "America/Yellowknife", "Antarctica/South_Pole", "Asia/Ashkhabad", "Asia/Calcutta", "Asia/Chongqing", "Asia/Chungking",
    "Asia/Dacca", "Asia/Harbin", "Asia/Istanbul", "Asia/Kashgar", "Asia/Katmandu", "Asia/Macao", "Asia/Rangoon",
    "Asia/Saigon", "Asia/Tel_Aviv", "Asia/Thimbu", "Asia/Ujung_Pandang", "Asia/Ulan_Bator", "Atlantic/Faeroe",
    "Atlantic/Jan_Mayen", "Australia/ACT", "Australia/Canberra", "Australia/Currie", "Australia/LHI", "Australia/NSW",
    "Australia/North", "Australia/Queensland", "Australia/South", "Australia/Tasmania", "Australia/Victoria",
    "Australia/West", "Australia/Yancowinna", "Brazil/Acre", "Brazil/DeNoronha", "Brazil/East", "Brazil/West",
    "Canada/Atlantic", "Canada/Central", "Canada/Eastern", "Canada/Mountain", "Canada/Newfoundland", "Canada/Pacific",
    "Canada/Saskatchewan", "Canada/Yukon", "Chile/Continental", "Chile/EasterIsland", "Cuba", "Egypt", "Eire",
    "Europe/Belfast", "Europe/Kiev", "Europe/Nicosia", "Europe/Tiraspol", "Europe/Uzhgorod", "Europe/Zaporozhye",
    "GB", "GB-Eire", "GMT", "GMT+0", "GMT-0", "GMT0", "Greenwich", "Hongkong", "Iceland", "Iran", "Israel", "Jamaica",
    "Japan", "Kwajalein", "Libya", "Mexico/BajaNorte", "Mexico/BajaSur", "Mexico/General", "NZ", "NZ-CHAT", "Navajo",
    "PRC", "Pacific/Enderbury", "Pacific/Johnston", "Pacific/Ponape", "Pacific/Samoa", "Pacific/Truk", "Pacific/Yap",
    "Poland", "Portugal", "ROC", "ROK", "Singapore", "Turkey", "UCT", "US/Alaska", "US/Aleutian", "US/Arizona",
    "US/Central", "US/East-Indiana", "US/Eastern", "US/Hawaii", "US/Indiana-Starke", "US/Michigan", "US/Mountain",
    "US/Pacific", "US/Samoa", "UTC", "Universal", "W-SU", "Zulu"
)

private fun zoneChoices(): List<String> =
    ZoneId.getAvailableZoneIds().filter { it.contains('/') && !it.startsWith("Etc") && it !in legacyZones }.sorted()

/** «القاهرة (GMT+2)» بدل المعرّف الخام. */
private fun tzLabel(id: String?, ar: Boolean): String? {
    if (id == null) return null
    val city = tzCityAr[id] ?: id.substringAfterLast('/').replace('_', ' ')
    val offset = runCatching {
        val now = ZonedDateTime.now(PrayerCalculator.displayZoneAt(ZoneId.of(id), java.time.Instant.now()))
        val secs = now.offset.totalSeconds
        val sign = if (secs < 0) "-" else "+"
        val h = Math.abs(secs) / 3600
        val m = Math.abs(secs) % 3600 / 60
        "GMT$sign$h" + if (m != 0) ":%02d".format(m) else ""
    }.getOrNull()
    return if (offset == null) city else "$city ($offset)"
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
        Modifier.fillMaxWidth().then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier).padding(vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconCircle(icon, bg = MaterialTheme.colorScheme.surfaceContainer, size = 40.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            if (sub != null) Text(sub, style = MaterialTheme.typography.bodySmall, color = OnDarkMuted)
        }
        if (trailing != null) trailing()
        else {
            if (value != null) {
                Spacer(Modifier.width(8.dp))
                // النص لا يأخذ عرضه الكامل على حساب العمود النصي: لكل منهما حصته،
                // وإلا انضغط العنوان حتى ينكسر حرفاً حرفاً في الشاشات الضيقة.
                Text(
                    value,
                    modifier = Modifier.weight(1f, fill = false),
                    style = MaterialTheme.typography.bodyMedium,
                    color = GoldLight,
                    textAlign = TextAlign.End,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (onClick != null) {
                Spacer(Modifier.width(4.dp))
                Icon(chevronForward(), null, tint = OnDarkMuted)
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
    var showAdj by remember { mutableStateOf(false) }
    var showHijri by remember { mutableStateOf(false) }
    var showTz by remember { mutableStateOf(false) }
    var showLang by remember { mutableStateOf(false) }
    var showDigits by remember { mutableStateOf(false) }
    var showTimeFmt by remember { mutableStateOf(false) }
    var showHl by remember { mutableStateOf(false) }
    var showAngles by remember { mutableStateOf(false) }
    var showReady by remember { mutableStateOf(false) }
    var testLeft by remember { mutableIntStateOf(-1) }
    var readyTick by remember { mutableIntStateOf(0) }
    var linkFailed by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val countryCode = city?.countryCode ?: ""
    val effective = s.method ?: PrayerCalculator.defaultMethod(countryCode)
    // مرجع الأوقاف المغربية: صريحاً، أو تلقائياً لمدينة مغربية لم تُختر لها طريقة
    val authMa = (s.authority ?: if (s.method == null) PrayerCalculator.defaultAuthority(countryCode) else null) == Authorities.MA_HABOUS
    val defaults = remember(effective, authMa) {
        if (authMa) CalculationMethod.OTHER.parameters.also { it.fajrAngle = 19.0; it.ishaAngle = 17.0 }
        else effective.parameters
    }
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
                DarkRow(Icons.Filled.AccessTime, stringResource(R.string.set_time_format),
                    sub = stringResource(R.string.set_time_format_sub),
                    value = ctx.getString(
                        when (s.timeFormat) {
                            TimeFormat.TWENTY_FOUR -> R.string.set_time_24
                            TimeFormat.SYSTEM -> R.string.set_time_system
                            TimeFormat.TWELVE -> R.string.set_time_12
                        }
                    ),
                    onClick = { showTimeFmt = true })
                HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                // القيمة في سطر تحت العنوان حتى لا تُقتطع
                DarkRow(Icons.Filled.Schedule, stringResource(R.string.set_timezone),
                    sub = tzLabel(s.timezone ?: city?.timezone, ar) ?: stringResource(R.string.set_tz_auto),
                    value = null, onClick = { showTz = true })
            }
            SectionLabel(stringResource(R.string.set_calc_section))
            DarkCard {
                DarkRow(Icons.Filled.Calculate, stringResource(R.string.set_method),
                    sub = (if (authMa) stringResource(R.string.method_MA_HABOUS) else stringResource(methodNameRes(effective))) +
                        if (s.method == null && s.authority == null) " · " + stringResource(R.string.set_method_auto) else "",
                    value = null, onClick = { showMethods = true })
                HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                DarkRow(Icons.Filled.AccessTime, stringResource(R.string.set_prayer_adj),
                    sub = adjSummary(ar), value = null, onClick = { showAdj = true })
                HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                DarkRow(Icons.Filled.Event, stringResource(R.string.set_hijri_adj),
                    sub = if (HijriOffsetState.days == 0) stringResource(R.string.set_hijri_none)
                    else stringResource(R.string.set_hijri_days, HijriOffsetState.days), value = null, onClick = { showHijri = true })
                HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                DarkRow(Icons.Filled.Tune, stringResource(R.string.set_angles),
                    sub = stringResource(R.string.set_angles_sub),
                    value = "${stringResource(R.string.prayer_fajr)} ${"%.1f".format(Locale.ENGLISH, fajr)}° · ${stringResource(R.string.prayer_isha)} ${"%.1f".format(Locale.ENGLISH, isha)}°".localDigits(ar),
                    onClick = { showAngles = !showAngles },
                    trailing = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("${stringResource(R.string.prayer_fajr)} ${"%.1f".format(Locale.ENGLISH, fajr)}° · ${stringResource(R.string.prayer_isha)} ${"%.1f".format(Locale.ENGLISH, isha)}°".localDigits(ar),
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
            SectionLabel(stringResource(R.string.set_alerts_section))
            DarkCard {
                DarkRow(Icons.Filled.NotificationsActive, stringResource(R.string.adhan_test_title),
                    sub = if (testLeft >= 0) pluralStringResource(R.plurals.adhan_test_countdown_pl, testLeft, testLeft)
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
                DarkRow(Icons.Filled.Campaign, stringResource(R.string.adhan_page_title),
                    sub = stringResource(R.string.adhan_page_sub), onClick = onAdhan)
                HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                DarkRow(Icons.Filled.NotificationsActive, stringResource(R.string.rem_page_title),
                    sub = stringResource(R.string.rem_page_sub), onClick = onReminder)
            }
            SectionLabel(stringResource(R.string.set_system_section))
            DarkCard {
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
    if (showTimeFmt) {
        val formats = listOf(TimeFormat.TWELVE, TimeFormat.TWENTY_FOUR, TimeFormat.SYSTEM)
        ChoiceDialog(
            Icons.Filled.AccessTime, stringResource(R.string.set_time_format), formats,
            {
                ctx.getString(
                    when (it) {
                        TimeFormat.TWENTY_FOUR -> R.string.set_time_24
                        TimeFormat.SYSTEM -> R.string.set_time_system
                        TimeFormat.TWELVE -> R.string.set_time_12
                    }
                )
            },
            { s.timeFormat == it },
            onPick = { f -> showTimeFmt = false; vm.set(TimeFormat.PREF_KEY, f.key) },
            onDismiss = { showTimeFmt = false }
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
            onDismiss = { showHl = false },
            sub = { ctx.getString(hlSubRes(it)) }
        )
    }
    if (showMethods) {
        // الخيار الأول «تلقائي (حسب الدولة)»، ثم مرجع الأوقاف المغربية، ثم طرق الحساب العامة
        val opts = listOf<String?>(null, Authorities.MA_HABOUS) + methods.map { it.name }
        ChoiceDialog(
            Icons.Filled.Calculate, stringResource(R.string.set_method), opts,
            { m ->
                when (m) {
                    null -> ctx.getString(R.string.set_method_auto_full)
                    Authorities.MA_HABOUS -> ctx.getString(R.string.method_MA_HABOUS)
                    else -> ctx.getString(methodNameRes(CalculationMethod.valueOf(m)))
                }
            },
            { m ->
                when (m) {
                    null -> s.method == null && s.authority == null
                    Authorities.MA_HABOUS -> s.authority == Authorities.MA_HABOUS
                    else -> s.method?.name == m && s.authority == null
                }
            },
            onPick = { m ->
                showMethods = false
                // تغيير الطريقة أو المرجع يلغي الزوايا المخصصة القديمة
                vm.set(SettingsRepository.KEY_METHOD, if (m == null || m == Authorities.MA_HABOUS) null else m)
                vm.set(SettingsRepository.KEY_AUTHORITY, if (m == Authorities.MA_HABOUS) Authorities.MA_HABOUS else null)
                vm.set(SettingsRepository.KEY_FAJR, null); vm.set(SettingsRepository.KEY_ISHA, null)
            },
            onDismiss = { showMethods = false },
            sub = { m ->
                when (m) {
                    null -> ctx.getString(
                        R.string.set_method_auto_now,
                        ctx.getString(if (authMa) R.string.method_MA_HABOUS else methodNameRes(effective))
                    )
                    Authorities.MA_HABOUS -> ctx.getString(R.string.method_MA_HABOUS_sub)
                    else -> anglesText(CalculationMethod.valueOf(m), ar)
                }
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
    if (showAdj) {
        PrayerAdjustDialog(
            current = { PrayerAdjustState.of(it.name) },
            onChange = { p, v ->
                val clamped = v.coerceIn(-30, 30)
                val map = PrayerAdjustState.minutes.toMutableMap()
                map[p.name] = clamped
                PrayerAdjustState.minutes = map
                vm.set(SettingsRepository.KEY_ADJ_PREFIX + p.name, clamped.toString())
            },
            onDismiss = { showAdj = false }
        )
    }
    if (showHijri) {
        val opts = listOf(-2, -1, 0, 1, 2)
        ChoiceDialog(
            Icons.Filled.Event, stringResource(R.string.set_hijri_adj), opts,
            { v -> if (v == 0) ctx.getString(R.string.set_hijri_none) else ctx.getString(R.string.set_hijri_days, v) },
            { v -> HijriOffsetState.days == v },
            onPick = { v -> showHijri = false; HijriOffsetState.days = v; vm.set(SettingsRepository.KEY_HIJRI_ADJ, v.toString()) },
            onDismiss = { showHijri = false }
        )
    }
    if (showTz) {
        // أسماء ودّية بدل المعرّفات الخام، والبحث يعمل بالعربية والإنجليزية
        val zones = remember { zoneChoices() }
        val opts = listOf<String?>(null) + zones
        ChoiceDialog(
            Icons.Filled.Schedule, stringResource(R.string.set_tz_pick), opts,
            { z -> if (z == null) ctx.getString(R.string.set_tz_auto) else tzLabel(z, ar) ?: z },
            { z -> if (z == null) s.timezone == null else s.timezone == z },
            onPick = { z -> showTz = false; vm.set(SettingsRepository.KEY_TZ, z) },
            onDismiss = { showTz = false }, searchHint = stringResource(R.string.set_tz_search),
            sub = { z -> if (z == null) ctx.getString(R.string.set_tz_auto_sub) else z },
            searchKey = { z -> if (z == null) ctx.getString(R.string.set_tz_auto) else (tzLabel(z, ar) ?: "") + " " + z }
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
