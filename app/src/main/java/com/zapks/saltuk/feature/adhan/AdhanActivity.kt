package com.zapks.saltuk.feature.adhan

import android.content.Context
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import androidx.core.view.WindowCompat
import com.zapks.saltuk.data.SettingsRepository
import com.zapks.saltuk.domain.Prayer
import com.zapks.saltuk.domain.PrayerCalculator
import com.zapks.saltuk.localized
import com.zapks.saltuk.notify.NotificationHelper
import com.zapks.saltuk.ui.DigitFormatter
import com.zapks.saltuk.ui.DigitSystem
import com.zapks.saltuk.ui.screens.PrayerAlertScreen
import com.zapks.saltuk.ui.theme.SaltukTheme
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.time.Duration
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** منفذ لحقن مستودع الإعدادات في النشاط بلا تغيير بنية التطبيق. */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface AlertDataEntryPoint {
    fun settingsRepository(): SettingsRepository
}

/**
 * شاشة كاملة تظهر فوق القفل عند بدء الأذان: اسم الصلاة ووقتها الحقيقي من
 * مواقيت التطبيق نفسها، بالثيم الذي اختاره المستخدم، وزر إيقاف واحد يوقف الأذان.
 * لا يوجد قفل للشاشة ولا أي إعداد يخفي الزر.
 */
class AdhanActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) = super.attachBaseContext(localized(newBase))

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 27) { setShowWhenLocked(true); setTurnScreenOn(true) }
        else @Suppress("DEPRECATION") window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        // الشاشة ترسم خلف شريط الحالة وشريط التنقل: صورة السماء تصل إلى الحافة بلا شريط أبيض
        WindowCompat.setDecorFitsSystemWindows(window, false)
        // أيقونات شريط الحالة فاتحة فوق الخلفية الداكنة
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }
        val repo = EntryPointAccessors
            .fromApplication(applicationContext, AlertDataEntryPoint::class.java)
            .settingsRepository()
        val prayer = intent.getStringExtra(AdhanPlayerService.EXTRA_PRAYER)?.let { runCatching { Prayer.valueOf(it) }.getOrNull() }
        val name = prayer?.let { NotificationHelper.prayerName(this, it) } ?: ""
        setContent {
            SaltukTheme {
                val running by AdhanPlayerService.running.collectAsState()
                var seenRunning by remember { mutableStateOf(false) }
                // الثيم والأرقام يُقرآن من الإعدادات مباشرة، فأي تغيير يظهر فوراً
                val prefs by repo.rawPrefs.collectAsState(initial = emptyMap())
                val digits = DigitSystem.parse(prefs[DigitSystem.PREF_KEY])
                var prayerTime by remember { mutableStateOf<ZonedDateTime?>(null) }
                LaunchedEffect(prayer) { prayerTime = prayerAt(prayer) }
                // المدينة والتاريخ الهجري بخط صغير أسفل الوقت
                var cityName by remember { mutableStateOf<String?>(null) }
                var hijriText by remember { mutableStateOf<String?>(null) }
                LaunchedEffect(Unit) {
                    runCatching {
                        val c = repo.currentCity()
                        val st = repo.settings.first()
                        val ar = st.language == "ar"
                        cityName = c?.let { if (ar) it.nameAr?.ifBlank { it.name } ?: it.name else it.name }
                        hijriText = com.zapks.saltuk.ui.hijriString(java.time.LocalDate.now(), ar)
                    }
                }
                val timeText = remember(prayerTime, digits) {
                    val at = prayerTime
                    if (at == null) {
                        val now = java.time.LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH))
                        DigitFormatter.convert(now, digits)
                    } else {
                        DigitFormatter.convert(at.format(DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH)), digits)
                    }
                }
                LaunchedEffect(running) { if (running) seenRunning = true else if (seenRunning) finish() }
                PrayerAlertScreen(
                    prayer = prayer,
                    prayerName = name,
                    timeText = timeText,
                    cityText = cityName,
                    dateText = hijriText,
                    onClose = { AdhanPlayerService.stop(this@AdhanActivity); finish() }
                )
            }
        }
    }

    /** وقت الصلاة من حساب المواقيت المحلي، بأقرب يوم للّحظة الحالية. */
    private suspend fun prayerAt(prayer: Prayer?): ZonedDateTime? = withContext(Dispatchers.IO) {
        if (prayer == null) return@withContext null
        runCatching {
            val repo = EntryPointAccessors.fromApplication(applicationContext, AlertDataEntryPoint::class.java).settingsRepository()
            val city = repo.currentCity() ?: return@runCatching null
            val settings = repo.settings.first()
            val zone = PrayerCalculator.zone(settings, city)
            val now = ZonedDateTime.now(zone)
            val today = now.toLocalDate()
            // قد يمتد وقت الصلاة عبر منتصف الليل (العشاء)، فنأخذ أقرب يوم
            val candidates = listOf(today.minusDays(1), today).mapNotNull { d ->
                PrayerCalculator.compute(city, settings, d).times[prayer]
            }
            candidates.minByOrNull { kotlin.math.abs(Duration.between(it, now).toMinutes()) }
        }.getOrNull()
    }
}
