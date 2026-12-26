package com.zapks.saltuk.feature.qibla

import android.content.Context
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.zapks.saltuk.R
import com.zapks.saltuk.domain.Qibla
import com.zapks.saltuk.ui.SaltukTopBar
import com.zapks.saltuk.ui.SoftCard
import com.zapks.saltuk.ui.digits
import com.zapks.saltuk.ui.isArabic
import com.zapks.saltuk.ui.screens.SettingsViewModel
import com.zapks.saltuk.ui.theme.*
import kotlin.math.cos
import kotlin.math.sin

/** حالة البوصلة: الاتجاه بالدرجات، دقة المستشعر، وهل يوجد مستشعر أصلاً. */
private data class CompassState(val azimuth: Float? = null, val accuracy: Int = SensorManager.SENSOR_STATUS_UNRELIABLE, val hasSensor: Boolean = true)

/**
 * شاشة القبلة: اتجاه الكعبة من المدينة المحفوظة، يعمل دون اتصال ودون أي إذن جديد.
 * تُصحَّح الزاوية بالانحراف المغناطيسي (GeomagneticField)، وتُنبّه عند ضعف دقة البوصلة.
 */
@Composable
fun QiblaScreen(onBack: () -> Unit, vm: SettingsViewModel = hiltViewModel()) {
    val city by vm.city.collectAsState()
    val ar = isArabic()
    val ctx = LocalContext.current
    val compass = rememberCompass()
    val c = city

    Column(Modifier.fillMaxSize().background(MintBg)) {
        SaltukTopBar(stringResource(R.string.qibla_title), onBack)
        Column(Modifier.weight(1f).padding(horizontal = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            if (c == null) {
                Text(stringResource(R.string.qibla_no_city), color = OnSurfaceVariant, modifier = Modifier.padding(24.dp), textAlign = TextAlign.Center)
                return@Column
            }
            val trueBearing = remember(c.latitude, c.longitude) { Qibla.bearing(c.latitude, c.longitude) }
            val declination = remember(c.latitude, c.longitude) {
                runCatching {
                    GeomagneticField(c.latitude.toFloat(), c.longitude.toFloat(), 0f, System.currentTimeMillis()).declination.toDouble()
                }.getOrDefault(0.0)
            }
            val magnetic = Qibla.magneticBearing(trueBearing, declination)
            val azimuth = compass.azimuth
            // دوران الإبرة: الفرق بين اتجاه القبلة المغناطيسي واتجاه الهاتف
            val needleRotation = if (azimuth == null) 0f else (magnetic - azimuth).toFloat()

            Spacer(Modifier.height(16.dp))
            SoftCard {
                Text(stringResource(R.string.qibla_from, com.zapks.saltuk.ui.cityName(c, ar)), style = MaterialTheme.typography.titleMedium, color = OnSurface)
                Text(
                    stringResource(R.string.qibla_bearing, digits(trueBearing.toInt())),
                    style = MaterialTheme.typography.headlineSmall, color = GoldLight, modifier = Modifier.padding(top = 6.dp)
                )
            }
            Spacer(Modifier.height(24.dp))
            Box(Modifier.size(260.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val r = size.minDimension / 2f
                    drawCircle(color = CardLine, radius = r, style = Stroke(width = 2f))
                    // علامات الجهات الأربع
                    for (i in 0 until 72) {
                        val a = Math.toRadians(i * 5.0)
                        val long = i % 9 == 0
                        val start = r - if (long) 18f else 8f
                        drawLine(
                            color = if (long) GoldLight else MutedText,
                            start = Offset(center.x + (start * sin(a)).toFloat(), center.y - (start * cos(a)).toFloat()),
                            end = Offset(center.x + (r * sin(a)).toFloat(), center.y - (r * cos(a)).toFloat()),
                            strokeWidth = if (long) 3f else 1.5f
                        )
                    }
                }
                // الشمال
                Text(stringResource(R.string.qibla_north), color = GoldLight, style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = 6.dp))
                Icon(
                    Icons.Filled.Navigation, stringResource(R.string.qibla_arrow),
                    tint = Teal, modifier = Modifier.size(140.dp).rotate(needleRotation)
                )
                if (azimuth == null) Icon(Icons.Filled.Explore, null, tint = MutedText, modifier = Modifier.size(40.dp))
            }
            Spacer(Modifier.height(20.dp))
            when {
                !compass.hasSensor -> Text(stringResource(R.string.qibla_no_sensor), color = OnSurfaceVariant, textAlign = TextAlign.Center)
                compass.accuracy < SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM ->
                    Text(stringResource(R.string.qibla_calibrate), color = GoldLight, textAlign = TextAlign.Center)
                else -> Text(
                    stringResource(R.string.qibla_facing, digits(needleRotation.toInt().let { if (it < 0) it + 360 else it })),
                    color = OnSurfaceVariant, textAlign = TextAlign.Center
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(stringResource(R.string.qibla_note), style = MaterialTheme.typography.bodySmall, color = MutedText, textAlign = TextAlign.Center)
            Spacer(Modifier.height(16.dp))
        }
    }
}

/** يقرأ اتجاه الهاتف من مستشعر الدوران، ويعيد حالته مع دقته. */
@Composable
private fun rememberCompass(): CompassState {
    val ctx = LocalContext.current
    var state by remember { mutableStateOf(CompassState()) }
    DisposableEffect(Unit) {
        val sm = ctx.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val rotation = sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        if (rotation == null) {
            state = CompassState(azimuth = null, hasSensor = false)
            return@DisposableEffect onDispose { }
        }
        val listener = object : SensorEventListener {
            private val r = FloatArray(9)
            private val o = FloatArray(3)
            override fun onSensorChanged(event: SensorEvent) {
                SensorManager.getRotationMatrixFromVector(r, event.values)
                SensorManager.getOrientation(r, o)
                val deg = ((Math.toDegrees(o[0].toDouble()) + 360.0) % 360.0).toFloat()
                state = state.copy(azimuth = deg)
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
                state = state.copy(accuracy = accuracy)
            }
        }
        sm.registerListener(listener, rotation, SensorManager.SENSOR_DELAY_UI)
        onDispose { sm.unregisterListener(listener) }
    }
    return state
}
