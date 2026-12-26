package com.zapks.saltuk

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import com.zapks.saltuk.ui.SaltukNav
import com.zapks.saltuk.ui.theme.SaltukTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.zapks.saltuk.data.SettingsRepository
import com.zapks.saltuk.ui.DigitState
import com.zapks.saltuk.ui.DigitSystem
import com.zapks.saltuk.domain.Prayer
import com.zapks.saltuk.domain.TimeFormat
import com.zapks.saltuk.ui.TimeFormatState
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    companion object { const val EXTRA_OPEN_UPDATE = "open_update" }

    @Inject lateinit var settingsRepo: SettingsRepository

    override fun attachBaseContext(newBase: Context) = super.attachBaseContext(localized(newBase))

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // خلفية داكنة دائماً: أيقونات شريط الحالة فاتحة، فلا تختفي على الداكن
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            // نظام الأرقام من الإعدادات، افتراضياً لاتيني
            val raw by settingsRepo.rawPrefs.collectAsState(initial = emptyMap())
            val system = DigitSystem.parse(raw[DigitSystem.PREF_KEY])
            val tf = TimeFormat.parse(raw[TimeFormat.PREF_KEY])
            val use24 = tf == TimeFormat.TWENTY_FOUR ||
                (tf == TimeFormat.SYSTEM && android.text.format.DateFormat.is24HourFormat(this))
            SideEffect { DigitState.system = system; TimeFormatState.use24 = use24 }
            // إزاحة التاريخ الهجري وإزاحة دقائق الصلوات من التخزين
            val hijriAdj = raw[SettingsRepository.KEY_HIJRI_ADJ]?.toIntOrNull() ?: 0
            val adjust = Prayer.values().associate { it.name to (raw["${SettingsRepository.KEY_ADJ_PREFIX}${it.name}"]?.toIntOrNull() ?: 0) }
            SideEffect { com.zapks.saltuk.ui.HijriOffsetState.days = hijriAdj; com.zapks.saltuk.ui.PrayerAdjustState.minutes = adjust }
            val openUpdate = intent?.getBooleanExtra(EXTRA_OPEN_UPDATE, false) == true
            SaltukTheme { SaltukNav(openUpdate = openUpdate) }
        }
    }
}
