package com.zapks.saltuk

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.zapks.saltuk.ui.SaltukNav
import com.zapks.saltuk.ui.theme.SaltukTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.zapks.saltuk.data.SettingsRepository
import com.zapks.saltuk.ui.DigitState
import com.zapks.saltuk.ui.DigitSystem
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    companion object { const val EXTRA_OPEN_UPDATE = "open_update" }

    @Inject lateinit var settingsRepo: SettingsRepository

    override fun attachBaseContext(newBase: Context) = super.attachBaseContext(localized(newBase))

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            // نظام الأرقام من الإعدادات، افتراضياً لاتيني
            val raw by settingsRepo.rawPrefs.collectAsState(initial = emptyMap())
            val system = DigitSystem.parse(raw[DigitSystem.PREF_KEY])
            SideEffect { DigitState.system = system }
            val openUpdate = intent?.getBooleanExtra(EXTRA_OPEN_UPDATE, false) == true
            SaltukTheme { SaltukNav(openUpdate = openUpdate) }
        }
    }
}
