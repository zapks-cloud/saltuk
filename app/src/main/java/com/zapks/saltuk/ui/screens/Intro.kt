package com.zapks.saltuk.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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

/** الشاشة 1: البداية بنمط التصميم الجديد، خلفية فيروزية بزخرفة نجمية وشعار أبيض. */
@Composable
fun SplashScreen(onDone: (hasCity: Boolean) -> Unit, vm: SplashViewModel = hiltViewModel()) {
    LaunchedEffect(Unit) {
        val has = vm.hasCity()
        delay(1400)
        onDone(has)
    }
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Teal, DeepTeal)))) {
        StarPattern(Modifier.fillMaxSize())
        Column(
            Modifier.fillMaxSize().padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
        ) {
            Box(
                Modifier.size(130.dp)
                    .background(Color.White.copy(alpha = 0.06f), RoundedCornerShape(34.dp))
                    .border(1.dp, Gold.copy(alpha = 0.45f), RoundedCornerShape(34.dp)),
                contentAlignment = Alignment.Center
            ) {
                androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(R.drawable.saltuk_logo_light), null, modifier = Modifier.size(96.dp))
            }
            Spacer(Modifier.height(28.dp))
            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.displayLarge, color = Color.White)
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.splash_tagline), style = MaterialTheme.typography.bodyLarge, color = Color.White.copy(alpha = 0.85f), textAlign = TextAlign.Center)
            Spacer(Modifier.height(56.dp))
            LinearProgressIndicator(Modifier.width(180.dp), color = Gold, trackColor = Color.White.copy(alpha = 0.25f))
            Spacer(Modifier.height(10.dp))
            Text(stringResource(R.string.splash_loading), style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.7f))
        }
    }
}


/** الشاشة 2: التعريف في ثلاث خطوات، قسم علوي فيروزي وورقة بيضاء سفلية بأزرار كبسولية. */
@Composable
fun OnboardingScreen(onFinished: () -> Unit, onSearchCity: () -> Unit, locVm: LocationViewModel = hiltViewModel()) {
    var step by rememberSaveable { mutableIntStateOf(0) }
    val loc by locVm.state.collectAsState()
    val ar = isArabic()
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { res ->
        if (res.values.any { it }) locVm.detect { ok -> if (ok) onFinished() else step = 2 } else step = 2
    }
    Column(Modifier.fillMaxSize().background(MintBg).systemBarsPadding()) {
        // القسم العلوي الفيروزي مع فقاعات الأيقونات
        Box(Modifier.fillMaxWidth().weight(0.9f).background(Brush.verticalGradient(listOf(Teal, DeepTeal)))) {
            StarPattern(Modifier.fillMaxSize())
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                // شريحة معتمة صلبة: الأبيض فوق طبقة شفافة على الفيروزي كان 2.45:1
                Surface(shape = CircleShape, color = DeepTeal) {
                    Text(stringResource(R.string.onb_step_fmt, "${step + 1}".localDigits(ar), "3".localDigits(ar)),
                        Modifier.padding(horizontal = 14.dp, vertical = 6.dp), style = MaterialTheme.typography.labelMedium, color = Color.White)
                }
                // «تخطي» على كبسولة داكنة صلبة: 6.1:1 بدل 2.61:1 فوق الفيروزي
                if (step < 2) TextButton(
                    onClick = { step = 2 },
                    shape = CircleShape,
                    colors = ButtonDefaults.textButtonColors(containerColor = DeepTeal, contentColor = Color.White)
                ) { Text(stringResource(R.string.onb_skip), color = Color.White) }
            }
            val icon = when (step) {
                0 -> Icons.Filled.Mosque
                1 -> Icons.Filled.MyLocation
                else -> Icons.Filled.LocationCity
            }
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Box(Modifier.size(190.dp).background(Color.White.copy(alpha = 0.12f), CircleShape))
                Box(Modifier.size(140.dp).background(Color.White.copy(alpha = 0.18f), CircleShape))
                Box(Modifier.size(96.dp).background(Color.White, CircleShape), contentAlignment = Alignment.Center) {
                    Icon(icon, null, tint = Teal, modifier = Modifier.size(48.dp))
                }
            }
        }
        // الورقة البيضاء السفلية
        Surface(Modifier.fillMaxWidth().weight(1.1f), shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp), color = DarkCard) {
            Column(Modifier.padding(horizontal = 24.dp, vertical = 20.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    repeat(3) { i ->
                        Box(
                            Modifier.padding(horizontal = 3.dp).height(6.dp).width(if (i == step) 26.dp else 8.dp)
                                .background(if (i <= step) Teal else MintLine, CircleShape)
                        )
                    }
                }
                Column(Modifier.weight(1f).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    val (title, body) = when (step) {
                        0 -> R.string.onb1_title to R.string.onb1_body
                        1 -> R.string.onb2_title to R.string.onb2_body
                        else -> R.string.onb3_title to R.string.onb3_body
                    }
                    Text(stringResource(title), style = MaterialTheme.typography.headlineMedium, color = InkText, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(12.dp))
                    Text(stringResource(body), style = MaterialTheme.typography.bodyLarge, color = MutedText, textAlign = TextAlign.Center)
                    if (step == 1) {
                        Spacer(Modifier.height(16.dp))
                        Surface(shape = CircleShape, color = MintCard) {
                            Row(Modifier.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Lock, null, Modifier.size(16.dp), tint = DeepTeal)
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.onb2_privacy), style = MaterialTheme.typography.bodySmall, color = DeepTeal)
                            }
                        }
                        if (loc == LocState.LOADING) {
                            Spacer(Modifier.height(16.dp))
                            CircularProgressIndicator(color = Teal)
                            Text(stringResource(R.string.loc_detecting), style = MaterialTheme.typography.bodySmall, color = MutedText)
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
                            Text(stringResource(R.string.onb_manual), color = Teal)
                        }
                    }
                    else -> PrimaryButton(stringResource(R.string.onb3_search), Icons.Filled.Search, onClick = onSearchCity)
                }
            }
        }
    }
}
