package com.zapks.saltuk.feature.adhan

import android.content.Context
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.zapks.saltuk.R
import com.zapks.saltuk.domain.Prayer
import com.zapks.saltuk.localized
import com.zapks.saltuk.notify.NotificationHelper
import com.zapks.saltuk.ui.theme.*
import java.text.DateFormat
import java.util.Date

/** شاشة كاملة تظهر فوق القفل عند بدء الأذان: اسم الصلاة والوقت وزر إغلاق يوقف الأذان. */
class AdhanActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) = super.attachBaseContext(localized(newBase))

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 27) { setShowWhenLocked(true); setTurnScreenOn(true) }
        else @Suppress("DEPRECATION") window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val prayer = intent.getStringExtra(AdhanPlayerService.EXTRA_PRAYER)?.let { runCatching { Prayer.valueOf(it) }.getOrNull() }
        val name = prayer?.let { NotificationHelper.prayerName(this, it) } ?: ""
        val time = DateFormat.getTimeInstance(DateFormat.SHORT).format(Date())
        setContent {
            SaltukTheme {
                val running by AdhanPlayerService.running.collectAsState()
                var seenRunning by remember { mutableStateOf(false) }
                LaunchedEffect(running) { if (running) seenRunning = true else if (seenRunning) finish() }
                Column(
                    Modifier.fillMaxSize().background(Primary).padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
                ) {
                    Text(stringResource(R.string.adhan_time_for), color = OnPrimaryContainer, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(12.dp))
                    Text(name, color = androidx.compose.ui.graphics.Color.White, style = MaterialTheme.typography.displayMedium)
                    Spacer(Modifier.height(8.dp))
                    Text(time, color = OnPrimaryContainer, style = MaterialTheme.typography.headlineMedium)
                    Spacer(Modifier.height(48.dp))
                    androidx.compose.material3.Button(
                        onClick = { AdhanPlayerService.stop(this@AdhanActivity); finish() },
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = androidx.compose.ui.graphics.Color.White, contentColor = Primary),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
                    ) { Text(stringResource(R.string.adhan_dismiss), style = MaterialTheme.typography.titleMedium) }
                }
            }
        }
    }
}
