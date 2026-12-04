package com.zapks.saltuk.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.zapks.saltuk.R
import com.zapks.saltuk.ui.*
import com.zapks.saltuk.ui.theme.*
import kotlinx.coroutines.delay

/** الشاشة 1: البداية. تنتقل للتعريف إن لم توجد مدينة محفوظة، وإلا للرئيسية. */
@Composable
fun SplashScreen(onDone: (hasCity: Boolean) -> Unit, vm: SplashViewModel = hiltViewModel()) {
    LaunchedEffect(Unit) {
        val has = vm.hasCity()
        delay(1200)
        onDone(has)
    }
    Column(
        Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Surface, SecondaryContainer.copy(alpha = 0.5f))))
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
    ) {
        Box(Modifier.size(140.dp).background(PrimaryContainer, RoundedCornerShape(36.dp)), contentAlignment = Alignment.Center) {
            androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(R.drawable.saltuk_logo), null, modifier = Modifier.size(104.dp))
        }
        Spacer(Modifier.height(28.dp))
        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineLarge, color = Primary)
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.splash_tagline), style = MaterialTheme.typography.bodyLarge, color = OnSurfaceVariant, textAlign = TextAlign.Center)
        Spacer(Modifier.height(48.dp))
        LinearProgressIndicator(Modifier.width(160.dp), color = Primary, trackColor = SurfaceHighest)
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.splash_loading), style = MaterialTheme.typography.bodySmall, color = Outline)
    }
}


/** الشاشة 2: التعريف في ثلاث خطوات (مقدمة، الموقع التلقائي، البحث اليدوي). */
@Composable
fun OnboardingScreen(onFinished: () -> Unit, onSearchCity: () -> Unit, locVm: LocationViewModel = hiltViewModel()) {
    var step by rememberSaveable { mutableIntStateOf(0) }
    val loc by locVm.state.collectAsState()
    val ar = isArabic()
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { res ->
        if (res.values.any { it }) locVm.detect { ok -> if (ok) onFinished() else step = 2 } else step = 2
    }
    Column(Modifier.fillMaxSize().systemBarsPadding().padding(24.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = CircleShape, color = SecondaryContainer) {
                Text(stringResource(R.string.onb_step_fmt, "${step + 1}".localDigits(ar), "3".localDigits(ar)),
                    Modifier.padding(horizontal = 14.dp, vertical = 6.dp), style = MaterialTheme.typography.labelMedium, color = Primary)
            }
            if (step < 2) TextButton(onClick = { step = 2 }) { Text(stringResource(R.string.onb_skip), color = Outline) }
        }
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(3) { i ->
                Box(Modifier.weight(1f).height(5.dp).background(if (i <= step) Primary else SurfaceHighest, CircleShape))
            }
        }
        Column(Modifier.weight(1f).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            val (icon, title, body) = when (step) {
                0 -> Triple(Icons.Filled.Mosque, R.string.onb1_title, R.string.onb1_body)
                1 -> Triple(Icons.Filled.MyLocation, R.string.onb2_title, R.string.onb2_body)
                else -> Triple(Icons.Filled.LocationCity, R.string.onb3_title, R.string.onb3_body)
            }
            Box(Modifier.size(120.dp).background(SecondaryContainer, CircleShape), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = Primary, modifier = Modifier.size(60.dp))
            }
            Spacer(Modifier.height(24.dp))
            Text(stringResource(title), style = MaterialTheme.typography.headlineMedium, color = OnSurface, textAlign = TextAlign.Center)
            Spacer(Modifier.height(12.dp))
            Text(stringResource(body), style = MaterialTheme.typography.bodyLarge, color = OnSurfaceVariant, textAlign = TextAlign.Center)
            if (step == 1) {
                Spacer(Modifier.height(16.dp))
                Surface(shape = CircleShape, color = SurfaceLow) {
                    Row(Modifier.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Lock, null, Modifier.size(16.dp), tint = Outline)
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.onb2_privacy), style = MaterialTheme.typography.bodySmall, color = OnSurfaceVariant)
                    }
                }
                if (loc == LocState.LOADING) {
                    Spacer(Modifier.height(16.dp))
                    CircularProgressIndicator(color = Primary)
                    Text(stringResource(R.string.loc_detecting), style = MaterialTheme.typography.bodySmall, color = Outline)
                }
            }
        }
        when (step) {
            0 -> PrimaryButton(stringResource(R.string.onb_next), onClick = { step = 1 })
            1 -> {
                PrimaryButton(stringResource(R.string.onb2_allow), Icons.Filled.MyLocation, enabled = loc != LocState.LOADING, onClick = {
                    launcher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                })
                TextButton(onClick = { step = 2 }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Text(stringResource(R.string.onb_manual), color = Primary)
                }
            }
            else -> PrimaryButton(stringResource(R.string.onb3_search), Icons.Filled.Search, onClick = onSearchCity)
        }
    }
}
