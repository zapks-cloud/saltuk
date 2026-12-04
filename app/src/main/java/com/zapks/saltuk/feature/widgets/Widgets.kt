package com.zapks.saltuk.feature.widgets

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.SystemClock
import android.widget.RemoteViews
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.clickable
import androidx.glance.appwidget.AndroidRemoteViews
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.*
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.zapks.saltuk.MainActivity
import com.zapks.saltuk.R
import androidx.compose.runtime.Composable

private val TextColor = ColorProvider(day = Color(0xFF005C55), night = Color(0xFFA3FAEF))
private val SubColor = ColorProvider(day = Color(0xFF3E4947), night = Color(0xFFBDC9C6))
private val BgColor = ColorProvider(day = Color(0xFFF9F9FF), night = Color(0xFF111C2D))

@Composable
private fun Frame(ctx: Context, content: @Composable () -> Unit) {
    Column(
        GlanceModifier.fillMaxSize().background(BgColor).cornerRadius(20.dp).padding(12.dp)
            .clickable(actionStartActivity(Intent(ctx, MainActivity::class.java))),
        verticalAlignment = Alignment.CenterVertically, horizontalAlignment = Alignment.CenterHorizontally
    ) { content() }
}

@Composable
private fun Empty(ctx: Context) = Frame(ctx) { Text(ctx.getString(R.string.widget_no_city), style = TextStyle(color = SubColor, fontSize = 14.sp)) }

/** ودجت الساعة: الوقت الحالي (TextClock يتحدّث من النظام) واسم الصلاة القادمة. */
class ClockWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snap = WidgetData.load(context)
        provideContent {
            if (snap == null) Empty(context) else Frame(context) {
                AndroidRemoteViews(RemoteViews(context.packageName, R.layout.widget_clock_text))
                Text(snap.nextName + "  " + snap.nextTime, style = TextStyle(color = TextColor, fontSize = 16.sp, fontWeight = FontWeight.Medium))
                Text(snap.city, style = TextStyle(color = SubColor, fontSize = 12.sp))
            }
        }
    }
}

/** ودجت صغير: الصلاة القادمة مع عدّ تنازلي حيّ (Chronometer من النظام، بلا تحديثات متكررة). */
class NextPrayerWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snap = WidgetData.load(context)
        provideContent {
            if (snap == null) Empty(context) else Frame(context) {
                Text(snap.nextName, style = TextStyle(color = TextColor, fontSize = 20.sp, fontWeight = FontWeight.Bold))
                if (Build.VERSION.SDK_INT >= 24) {
                    val rv = RemoteViews(context.packageName, R.layout.widget_countdown)
                    rv.setChronometerCountDown(R.id.widget_countdown, true)
                    rv.setChronometer(R.id.widget_countdown, SystemClock.elapsedRealtime() + (snap.nextAtMs - System.currentTimeMillis()), null, true)
                    AndroidRemoteViews(rv)
                } else {
                    Text(snap.nextTime, style = TextStyle(color = TextColor, fontSize = 24.sp, fontWeight = FontWeight.Bold))
                }
                Text(snap.nextTime, style = TextStyle(color = SubColor, fontSize = 12.sp))
            }
        }
    }
}

/** ودجت كبير: الصلوات الخمس لليوم. */
class AllPrayersWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snap = WidgetData.load(context)
        provideContent {
            if (snap == null) Empty(context) else Frame(context) {
                Text(snap.city, style = TextStyle(color = SubColor, fontSize = 12.sp))
                Spacer(GlanceModifier.height(6.dp))
                snap.today.forEach { l ->
                    val next = l.name == snap.nextName
                    Row(GlanceModifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(l.name, modifier = GlanceModifier.defaultWeight(), style = TextStyle(color = TextColor, fontSize = 18.sp, fontWeight = if (next) FontWeight.Bold else FontWeight.Normal))
                        Text(l.time, style = TextStyle(color = TextColor, fontSize = 18.sp, fontWeight = if (next) FontWeight.Bold else FontWeight.Normal))
                    }
                }
            }
        }
    }
}

/** ودجت صغير للصلوات الخمس في صف واحد. */
class CompactRowWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snap = WidgetData.load(context)
        provideContent {
            if (snap == null) Empty(context) else Frame(context) {
                Row(GlanceModifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    snap.today.forEach { l ->
                        Column(GlanceModifier.defaultWeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(l.name, style = TextStyle(color = SubColor, fontSize = 11.sp))
                            Text(l.time, style = TextStyle(color = TextColor, fontSize = 13.sp, fontWeight = if (l.name == snap.nextName) FontWeight.Bold else FontWeight.Normal))
                        }
                    }
                }
            }
        }
    }
}

class ClockWidgetReceiver : GlanceAppWidgetReceiver() { override val glanceAppWidget = ClockWidget() }
class NextPrayerWidgetReceiver : GlanceAppWidgetReceiver() { override val glanceAppWidget = NextPrayerWidget() }
class AllPrayersWidgetReceiver : GlanceAppWidgetReceiver() { override val glanceAppWidget = AllPrayersWidget() }
class CompactRowWidgetReceiver : GlanceAppWidgetReceiver() { override val glanceAppWidget = CompactRowWidget() }
