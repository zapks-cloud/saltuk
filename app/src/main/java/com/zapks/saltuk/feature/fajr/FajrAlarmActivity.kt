package com.zapks.saltuk.feature.fajr

import android.content.Context
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import com.zapks.saltuk.R
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.style.TextAlign
import com.zapks.saltuk.domain.Prayer
import com.zapks.saltuk.domain.PrayerCalculator
import com.zapks.saltuk.ui.theme.AppBgDeep
import com.zapks.saltuk.ui.theme.FajrSkyTop
import com.zapks.saltuk.ui.theme.GoldLight
import com.zapks.saltuk.ui.theme.InkText
import com.zapks.saltuk.ui.theme.MutedText
import com.zapks.saltuk.ui.theme.MutedTextStrong
import kotlinx.coroutines.flow.first
import com.zapks.saltuk.data.SettingsRepository
import com.zapks.saltuk.feature.Phase2Settings
import com.zapks.saltuk.localized
import com.zapks.saltuk.ui.formatTime
import com.zapks.saltuk.ui.theme.*
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date
import javax.inject.Inject

/** شاشة منبه الفجر: إيقاف أو غفوة حتى الحد الأقصى المحدد في الإعدادات. */
@OptIn(ExperimentalFoundationApi::class)
@AndroidEntryPoint
class FajrAlarmActivity : ComponentActivity() {
    @Inject lateinit var repo: SettingsRepository
    @Inject lateinit var scheduler: FajrAlarmScheduler

    override fun attachBaseContext(newBase: Context) = super.attachBaseContext(localized(newBase))

    private val prefs get() = getSharedPreferences("fajr_state", Context.MODE_PRIVATE)

    /** إيقاف المنبه نهائياً وتصفير عدّاد الغفوات. */
    private fun stopAlarm() {
        prefs.edit().putInt("count", 0).apply()
        scheduler.cancelSnooze()
        FajrAlarmService.stop(this)
        finish()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 27) { setShowWhenLocked(true); setTurnScreenOn(true) }
        else @Suppress("DEPRECATION") window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        // الخلفية داكنة: أيقونات شريط الحالة فاتحة بدل الأبيض على الأبيض
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        lifecycleScope.launch {
            val p2 = Phase2Settings.parse(repo.rawPrefsNow())
            setContent {
                SaltukTheme {
                    var counter by remember { mutableStateOf(SnoozeCounter(prefs.getInt("count", 0), p2.fajrMaxSnooze)) }
                    val ringing by FajrAlarmService.ringing.collectAsState()
                    var seen by remember { mutableStateOf(false) }
                    LaunchedEffect(ringing) { if (ringing) seen = true else if (seen) finish() }
                    val ar = com.zapks.saltuk.ui.isArabic()
                    val now = remember { java.time.ZonedDateTime.now() }
                    var fajrText by remember { mutableStateOf("") }
                    var untilSunrise by remember { mutableStateOf("") }
                    LaunchedEffect(Unit) {
                        // وقت الفجر والشروق من نفس حساب المواقيت في التطبيق
                        val city = runCatching { repo.currentCity() }.getOrNull()
                        val settings = repo.settings.first()
                        if (city != null) {
                            val z = PrayerCalculator.zone(settings, city)
                            val times = PrayerCalculator.compute(city, settings, now.withZoneSameInstant(z).toLocalDate()).times
                            fajrText = formatTime(times.getValue(Prayer.FAJR), ar)
                            val mins = java.time.Duration.between(now.withZoneSameInstant(z), times.getValue(Prayer.SUNRISE)).toMinutes()
                            if (mins > 0) untilSunrise = getString(R.string.fajr_until_sunrise, com.zapks.saltuk.ui.digits(mins.toInt()))
                        }
                    }
                    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(FajrSkyTop, AppBgDeep)))) {
                        Column(
                            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 28.dp, vertical = 28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Spacer(Modifier.weight(0.5f))
                            Text(
                                if (fajrText.isNotEmpty()) getString(R.string.prayer_fajr) + " " + fajrText
                                else getString(R.string.fajr_alarm_title),
                                color = GoldLight, style = MaterialTheme.typography.headlineMedium
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(formatTime(now, ar), color = InkText, style = MaterialTheme.typography.displayLarge)
                            if (untilSunrise.isNotEmpty()) {
                                Spacer(Modifier.height(6.dp))
                                Text(untilSunrise, color = OnPrimaryContainer, style = MaterialTheme.typography.bodyMedium)
                            }
                            Spacer(Modifier.weight(1f))
                            if (counter.canSnooze()) {
                                // الغفوة هي الزر الكبير السهل
                                Button(
                                    onClick = {
                                        counter = counter.snooze(); prefs.edit().putInt("count", counter.count).apply()
                                        scheduler.scheduleSnooze(p2.fajrSnoozeMin); FajrAlarmService.stop(this@FajrAlarmActivity); finish()
                                    },
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp), shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = AppBgDeep)
                                ) {
                                    Text(
                                        com.zapks.saltuk.ui.digits(pluralStringResource(R.plurals.fajr_snooze_pl, p2.fajrSnoozeMin, p2.fajrSnoozeMin, counter.max - counter.count)),
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                }
                                Spacer(Modifier.height(12.dp))
                            }
                            // الإيقاف لا يقع بالخطأ: ضغط مطول، ويعمل مع قارئ الشاشة كإجراء وصول
                            Surface(
                                shape = CircleShape, color = Color.Transparent,
                                border = BorderStroke(1.5.dp, MutedTextStrong),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
                                    .combinedClickable(onClick = {}, onLongClick = { stopAlarm() })
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(stringResource(R.string.fajr_stop_hold), color = MutedTextStrong, style = MaterialTheme.typography.titleMedium)
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(stringResource(R.string.fajr_stop_hint), color = MutedText, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
                        }
                    }
                }
            }
    }
}
}
