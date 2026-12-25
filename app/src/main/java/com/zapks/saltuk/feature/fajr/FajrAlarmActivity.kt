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
@AndroidEntryPoint
class FajrAlarmActivity : ComponentActivity() {
    @Inject lateinit var repo: SettingsRepository
    @Inject lateinit var scheduler: FajrAlarmScheduler

    override fun attachBaseContext(newBase: Context) = super.attachBaseContext(localized(newBase))

    private val prefs get() = getSharedPreferences("fajr_state", Context.MODE_PRIVATE)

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
                    Column(Modifier.fillMaxSize().background(Primary).statusBarsPadding().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        Text(stringResource(R.string.fajr_alarm_title), color = Color.White, style = MaterialTheme.typography.displaySmall)
                        Spacer(Modifier.height(8.dp))
                        // الوقت بنفس منسّق التطبيق: صيغة الوقت والأرقام من الإعدادات
                        Text(formatTime(java.time.ZonedDateTime.now(), com.zapks.saltuk.ui.isArabic()), color = OnPrimaryContainer, style = MaterialTheme.typography.headlineMedium)
                        Spacer(Modifier.height(40.dp))
                        Button(onClick = {
                            prefs.edit().putInt("count", 0).apply(); scheduler.cancelSnooze(); FajrAlarmService.stop(this@FajrAlarmActivity); finish()
                        }, colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Primary), modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                            Text(stringResource(R.string.fajr_stop))
                        }
                        if (counter.canSnooze()) {
                            Spacer(Modifier.height(12.dp))
                            OutlinedButton(onClick = {
                                counter = counter.snooze(); prefs.edit().putInt("count", counter.count).apply()
                                scheduler.scheduleSnooze(p2.fajrSnoozeMin); FajrAlarmService.stop(this@FajrAlarmActivity); finish()
                            }, colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White), modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                                Text(com.zapks.saltuk.ui.digits(pluralStringResource(R.plurals.fajr_snooze_pl, p2.fajrSnoozeMin, p2.fajrSnoozeMin, counter.max - counter.count)))
                            }
                        }
                    }
                }
            }
        }
    }
}
