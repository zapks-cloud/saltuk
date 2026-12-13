package com.zapks.saltuk.feature.widgets

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.clickable
import androidx.glance.appwidget.AndroidRemoteViews
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.*
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.zapks.saltuk.MainActivity
import com.zapks.saltuk.R

private val Cream = ColorProvider(Color(0xFFF6EED6))
private val White = ColorProvider(Color(0xFFF6F6F6))
private val Gold = ColorProvider(Color(0xFFE9C05C))

private fun isRtl(ctx: Context) = ctx.resources.configuration.layoutDirection == View.LAYOUT_DIRECTION_RTL
private fun <T> List<T>.ph(rtl: Boolean) = if (rtl) reversed() else this
private fun img(id: Int) = ImageProvider(id)
// سطح بسيط بلون التطبيق الداكن: لا صور ولا زخارف في الودجات
private val Surface = ColorProvider(Color(0xFF12302D))
private val SurfaceSoft = ColorProvider(Color(0x33E9C05C))
private fun open(ctx: Context) = GlanceModifier.clickable(actionStartActivity(Intent(ctx, MainActivity::class.java)))

@Composable
private fun Card(ctx: Context, bg: Int, content: @Composable () -> Unit) {
    Box(GlanceModifier.fillMaxSize().background(Surface).then(open(ctx))) { content() }
}

@Composable
private fun Empty(ctx: Context) = Box(
    GlanceModifier.fillMaxSize().background(Surface).then(open(ctx)), contentAlignment = Alignment.Center
) { Text(ctx.getString(R.string.widget_no_city), style = TextStyle(color = Cream, fontSize = 13.sp, textAlign = TextAlign.Center)) }

private fun rowCountdownViews(ctx: Context, atMs: Long, label: String): RemoteViews {
    val rv = RemoteViews(ctx.packageName, R.layout.widget_row_countdown)
    rv.setTextViewText(R.id.widget_row_label, label)
    if (Build.VERSION.SDK_INT >= 24) {
        rv.setChronometerCountDown(R.id.widget_row_countdown, true)
        rv.setChronometer(R.id.widget_row_countdown, SystemClock.elapsedRealtime() + (atMs - System.currentTimeMillis()), null, true)
    }
    return rv
}

private fun countdownViews(ctx: Context, atMs: Long): RemoteViews {
    val rv = RemoteViews(ctx.packageName, R.layout.widget_countdown)
    if (Build.VERSION.SDK_INT >= 24) {
        rv.setChronometerCountDown(R.id.widget_countdown, true)
        rv.setChronometer(R.id.widget_countdown, SystemClock.elapsedRealtime() + (atMs - System.currentTimeMillis()), null, true)
    }
    return rv
}

/** ودجت الساعة: الوقت (TextClock) والساعة التناظرية من النظام، والتاريخ والمدينة. */
class ClockWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snap = WidgetData.load(context)
        provideContent {
            if (snap == null) Empty(context) else Card(context, R.drawable.wbg_clock) {
                val rtl = isRtl(context)
                Row(GlanceModifier.fillMaxSize().padding(start = 16.dp, end = 14.dp, top = 12.dp, bottom = 34.dp), verticalAlignment = Alignment.Top) {
                    val left: @Composable RowScope.() -> Unit = {
                        Column(GlanceModifier.defaultWeight(), horizontalAlignment = if (rtl) Alignment.End else Alignment.Start) {
                            AndroidRemoteViews(RemoteViews(context.packageName, R.layout.widget_clock_text))
                            Spacer(GlanceModifier.height(6.dp))
                            InfoLine(context, rtl, R.drawable.wi_cal, snap.dateText)
                            Spacer(GlanceModifier.height(4.dp))
                            InfoLine(context, rtl, R.drawable.wi_pin, snap.city)
                        }
                    }
                    val dial: @Composable RowScope.() -> Unit = {
                        AndroidRemoteViews(RemoteViews(context.packageName, R.layout.widget_analog), GlanceModifier.size(52.dp))
                    }
                    listOf(left, dial).ph(rtl).forEach { it() }
                }
            }
        }
    }
}

@Composable
private fun InfoLine(ctx: Context, rtl: Boolean, icon: Int, text: String) {
    // مرجع التصميم: النص ثم الأيقونة على يمينه (ترتيب فيزيائي ثابت)
    Row(verticalAlignment = Alignment.CenterVertically) {
        val t: @Composable RowScope.() -> Unit = { Text(text, style = TextStyle(color = Cream, fontSize = 12.sp), maxLines = 1) }
        val i: @Composable RowScope.() -> Unit = { Spacer(GlanceModifier.width(6.dp)); Image(img(icon), null, GlanceModifier.size(15.dp)) }
        listOf(t, i).ph(rtl).forEach { it() }
    }
}

/** الصلاة القادمة: الاسم، الوقت في شارة ذهبية، وعدّ تنازلي حيّ (Chronometer من النظام). */
class NextPrayerWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snap = WidgetData.load(context)
        provideContent {
            if (snap == null) Empty(context) else Card(context, R.drawable.wbg_next) {
                Column(GlanceModifier.fillMaxSize().padding(top = 22.dp, bottom = 24.dp, start = 10.dp, end = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalAlignment = Alignment.CenterVertically) {
                    Text(snap.nextName, style = TextStyle(color = Cream, fontSize = 18.sp, fontWeight = FontWeight.Bold))
                    Spacer(GlanceModifier.height(2.dp))
                    Box(GlanceModifier.fillMaxWidth().height(46.dp).background(SurfaceSoft), contentAlignment = Alignment.Center) {
                        Text(snap.nextTime, style = TextStyle(color = Gold, fontSize = 22.sp, fontWeight = FontWeight.Bold))
                    }
                    Spacer(GlanceModifier.height(2.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(img(R.drawable.wi_timer), null, GlanceModifier.size(18.dp))
                        Spacer(GlanceModifier.width(6.dp))
                        if (Build.VERSION.SDK_INT >= 24) AndroidRemoteViews(countdownViews(context, snap.nextAtMs))
                        else Text(snap.nextTime, style = TextStyle(color = Cream, fontSize = 15.sp, fontWeight = FontWeight.Bold))
                    }
                }
            }
        }
    }
}

private val AllIcons = listOf(R.drawable.wi_sunrise, R.drawable.wi_sun, R.drawable.wi_sunrise, R.drawable.wi_sunset, R.drawable.wi_crescent)

/** الصلوات الخمس لليوم، مع إبراز الصلاة القادمة. */
class AllPrayersWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snap = WidgetData.load(context)
        provideContent {
            if (snap == null) Empty(context) else Card(context, R.drawable.wbg_all) {
                val rtl = isRtl(context)
                Row(GlanceModifier.fillMaxSize()) {
                    Box(GlanceModifier.defaultWeight().fillMaxHeight()) {}
                    Column(GlanceModifier.defaultWeight().defaultWeight().fillMaxHeight().padding(top = 6.dp, bottom = 10.dp, end = 4.dp)) {
                        // العنوان: الأيقونة يمين النص (ترتيب فيزيائي)
                        Row(GlanceModifier.fillMaxWidth().defaultWeight().padding(end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            val sp: @Composable RowScope.() -> Unit = { Spacer(GlanceModifier.defaultWeight()) }
                            val t: @Composable RowScope.() -> Unit = { Text(context.getString(R.string.widget_all_title), style = TextStyle(color = Cream, fontSize = 17.sp, fontWeight = FontWeight.Bold)) }
                            val i: @Composable RowScope.() -> Unit = { Spacer(GlanceModifier.width(8.dp)); Image(img(R.drawable.wi_dome), null, GlanceModifier.size(24.dp)) }
                            listOf(sp, t, i).ph(rtl).forEach { it() }
                        }
                        Box(GlanceModifier.fillMaxWidth().height(1.dp).padding(end = 6.dp).background(Color(0x66F0D98C))) {}
                        snap.today.forEachIndexed { idx, l ->
                            val next = idx == snap.highlightIndex
                            val rowMod = GlanceModifier.fillMaxWidth().defaultWeight().let { if (next) it.background(SurfaceSoft) else it }
                            Row(rowMod.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                                val time: @Composable RowScope.() -> Unit = {
                                    Box(GlanceModifier.defaultWeight(), contentAlignment = if (rtl) Alignment.CenterEnd else Alignment.CenterStart) {
                                        Text(l.time, style = TextStyle(color = if (next) Gold else White, fontSize = 17.sp, fontWeight = if (next) FontWeight.Bold else FontWeight.Normal))
                                    }
                                }
                                val name: @Composable RowScope.() -> Unit = {
                                    Text(l.name, style = TextStyle(color = Cream, fontSize = 16.sp, fontWeight = if (next) FontWeight.Bold else FontWeight.Normal))
                                }
                                val icon: @Composable RowScope.() -> Unit = {
                                    Spacer(GlanceModifier.width(8.dp)); Image(img(AllIcons[idx]), null, GlanceModifier.size(22.dp))
                                }
                                listOf(time, name, icon).ph(rtl).forEach { it() }
                            }
                        }
                    }
                }
            }
        }
    }
}

private val RowIcons = listOf(R.drawable.wi_crescent, R.drawable.wi_sun, R.drawable.wi_sunrise, R.drawable.wi_sunset, R.drawable.wi_sunrise)

/** الصلوات الخمس في صف واحد. */
class CompactRowWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snap = WidgetData.load(context)
        provideContent {
            if (snap == null) Empty(context) else Card(context, R.drawable.wbg_row) {
                val rtl = isRtl(context)
                Column(GlanceModifier.fillMaxSize().padding(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 4.dp)) {
                Row(GlanceModifier.fillMaxWidth().defaultWeight(), verticalAlignment = Alignment.CenterVertically) {
                    snap.today.mapIndexed { i, l -> i to l }.ph(rtl).forEach { (i, l) ->
                        val next = i == snap.highlightIndex
                        val mod = GlanceModifier.defaultWeight().fillMaxHeight().let { if (next) it.background(SurfaceSoft) else it }
                        Column(mod, horizontalAlignment = Alignment.CenterHorizontally, verticalAlignment = Alignment.CenterVertically) {
                            Image(img(if (next) R.drawable.wi_dome else RowIcons[i]), null, GlanceModifier.size(20.dp))
                            Spacer(GlanceModifier.height(2.dp))
                            Text(l.name, style = TextStyle(color = Cream, fontSize = 11.sp, fontWeight = if (next) FontWeight.Bold else FontWeight.Normal), maxLines = 1)
                            Text(l.time, style = TextStyle(color = if (next) Gold else White, fontSize = 13.sp, fontWeight = if (next) FontWeight.Bold else FontWeight.Normal), maxLines = 1)
                        }
                    }
                }
                    // أثناء الأذان: «المغرب الآن». بعده: عدّاد تنازلي للصلاة القادمة ينقص وحده
                    Box(GlanceModifier.fillMaxWidth().height(17.dp), contentAlignment = Alignment.Center) {
                        if (snap.adhanNow) {
                            Text(
                                context.getString(R.string.widget_now, snap.today[snap.highlightIndex].name),
                                style = TextStyle(color = Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            )
                        } else if (Build.VERSION.SDK_INT >= 24) {
                            AndroidRemoteViews(rowCountdownViews(context, snap.highlightAtMs, context.getString(R.string.widget_until, snap.today[snap.highlightIndex].name)))
                        }
                    }
                }
            }
        }
    }
}

/**
 * أساس كل مستقبل ودجت: لا يرسم إلا الأرقام التي يملكها هو.
 * يمنع أن يكتب مزوّد تخطيطه داخل رقم مزوّد آخر فيتحوّل الودجت الموضوع إلى نوع آخر.
 */
abstract class OwnedWidgetReceiver : GlanceAppWidgetReceiver() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val me = ComponentName(context, this::class.java).flattenToString()
        val mine = WidgetIds.owned(appWidgetIds, me) { id ->
            appWidgetManager.getAppWidgetInfo(id)?.provider?.flattenToString()
        }
        if (mine.isNotEmpty()) super.onUpdate(context, appWidgetManager, mine)
    }
}

class ClockWidgetReceiver : OwnedWidgetReceiver() { override val glanceAppWidget = ClockWidget() }
class NextPrayerWidgetReceiver : OwnedWidgetReceiver() { override val glanceAppWidget = NextPrayerWidget() }
class AllPrayersWidgetReceiver : OwnedWidgetReceiver() { override val glanceAppWidget = AllPrayersWidget() }
class CompactRowWidgetReceiver : OwnedWidgetReceiver() { override val glanceAppWidget = CompactRowWidget() }
