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
import com.zapks.saltuk.localized

/**
 * نظام تصميم واحد لكل الودجات الأربعة: نفس الألوان، ونفس مقاسات الخط، ونفس المسافات،
 * ونفس مجموعة الأيقونات. كل تغيير بصري في الودجات يبدأ من هنا، لا من كل ودجت على حدة.
 */
private object W {
    const val SURFACE = 0xFF12302D.toInt()
    const val SOFT = 0x33E9C05C
    const val CREAM = 0xFFF6EED6.toInt()
    const val WHITE = 0xFFF6F6F6.toInt()
    const val GOLD = 0xFFE9C05C.toInt()

    /** مقاسات الخط الوحيدة المستخدمة في الودجات. */
    const val TITLE_SP = 15
    const val NAME_SP = 13
    const val TIME_SP = 12
    const val BODY_SP = 12
    const val ICON_DP = 18

    /** المسافة الداخلية الموحدة لكل الودجات. */
    const val PAD_DP = 10

    /**
     * أيقونة واحدة ثابتة لكل صلاة، تُستخدم في كل الودجات وفي التطبيق.
     * الترتيب: الفجر، الظهر، العصر، المغرب، العشاء.
     */
    val PRAYER_ICONS = listOf(
        R.drawable.wi_sunrise,
        R.drawable.wi_dome,
        R.drawable.wi_sun,
        R.drawable.wi_sunset,
        R.drawable.wi_crescent
    )
}

private val Cream = ColorProvider(Color(W.CREAM))
private val White = ColorProvider(Color(W.WHITE))
private val Gold = ColorProvider(Color(W.GOLD))
private val Surface = ColorProvider(Color(W.SURFACE))
private val SurfaceSoft = ColorProvider(Color(W.SOFT))

private fun isRtl(ctx: Context) = ctx.resources.configuration.layoutDirection == View.LAYOUT_DIRECTION_RTL
private fun <T> List<T>.ph(rtl: Boolean) = if (rtl) reversed() else this
private fun img(id: Int) = ImageProvider(id)
private fun open(ctx: Context) = GlanceModifier.clickable(actionStartActivity(Intent(ctx, MainActivity::class.java)))

/** غلاف موحد: خلفية واحدة ونقرة واحدة تفتح التطبيق. */
@Composable
private fun Card(ctx: Context, content: @Composable () -> Unit) {
    Box(GlanceModifier.fillMaxSize().background(Surface).then(open(ctx))) { content() }
}

@Composable
private fun Empty(ctx: Context) = Box(
    GlanceModifier.fillMaxSize().background(Surface).then(open(ctx)), contentAlignment = Alignment.Center
) {
    Text(
        ctx.getString(R.string.widget_no_city),
        style = TextStyle(color = Cream, fontSize = W.BODY_SP.sp, textAlign = TextAlign.Center)
    )
}

/** عدّاد تنازلي واحد الشكل، بنص واضح يسبق الرقم: «متبقٍ 00:56:02». */
private fun countdownViews(ctx: Context, atMs: Long, layout: Int, id: Int): RemoteViews {
    val rv = RemoteViews(ctx.packageName, layout)
    if (Build.VERSION.SDK_INT >= 24) {
        rv.setChronometerCountDown(id, true)
        rv.setChronometer(
            id,
            SystemClock.elapsedRealtime() + (atMs - System.currentTimeMillis()),
            ctx.getString(R.string.widget_remaining),
            true
        )
    }
    return rv
}

private fun rowCountdownViews(ctx: Context, atMs: Long, prayerName: String): RemoteViews {
    val rv = RemoteViews(ctx.packageName, R.layout.widget_row_countdown)
    rv.setTextViewText(R.id.widget_row_label, prayerName)
    if (Build.VERSION.SDK_INT >= 24) {
        rv.setChronometerCountDown(R.id.widget_row_countdown, true)
        rv.setChronometer(
            R.id.widget_row_countdown,
            SystemClock.elapsedRealtime() + (atMs - System.currentTimeMillis()),
            ctx.getString(R.string.widget_remaining),
            true
        )
    }
    return rv
}


/** يختار أطول صيغة للتاريخ تتسع لعرض الودجت بلا قص. */
private fun fitDate(ctx: Context, short: String, full: String, maxDp: Int = 90): String {
    val dm = ctx.resources.displayMetrics
    val paint = android.graphics.Paint().apply { textSize = 11f * dm.scaledDensity }
    return if (paint.measureText(full) <= maxDp * dm.density) full else short
}

/** ودجت الساعة: الوقت الرقمي والتاريخ والمدينة فقط، بلا ساعة تناظرية مكررة. */
class ClockWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snap = WidgetData.load(context)
        val ctx = localized(context)
        provideContent {
            if (snap == null) Empty(ctx) else {
                // الوقت والتاريخ والمدينة في RemoteViews واحد: يضمن ظهور الثلاثة معاً
                // عند كل الأحجام، ويجعل النص يتحدّث دون انتظار تحديث الودجت.
                val rv = RemoteViews(ctx.packageName, R.layout.widget_clock_text).apply {
                    setTextViewText(R.id.widget_date, fitDate(ctx, snap.dateText, snap.dateTextFull))
                    setTextViewText(R.id.widget_city, snap.city)
                    // الساعة تتبع إعداد التطبيق (12/24) لا إعداد النظام وحده
                    setCharSequence(R.id.widget_clock, "setFormat24Hour", "HH:mm")
                    setCharSequence(R.id.widget_clock, "setFormat12Hour", if (com.zapks.saltuk.ui.TimeFormatState.use24) "HH:mm" else "h:mm a")
                }
                Box(
                    GlanceModifier.fillMaxSize().background(Surface).then(open(ctx)),
                    contentAlignment = Alignment.Center
                ) {
                    AndroidRemoteViews(rv, GlanceModifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
private fun InfoLine(ctx: Context, icon: Int, text: String) {
    // في العربية تقف الأيقونة على يمين النص، وفي الإنجليزية على يساره
    Row(verticalAlignment = Alignment.CenterVertically) {
        val t: @Composable androidx.glance.layout.RowScope.() -> Unit = {
            Text(text, style = TextStyle(color = Cream, fontSize = 11.sp), maxLines = 1)
        }
        val i: @Composable androidx.glance.layout.RowScope.() -> Unit = {
            Spacer(GlanceModifier.width(6.dp))
            Image(img(icon), null, GlanceModifier.size(14.dp))
        }
        listOf(i, t).forEach { it() }
    }
}

/** الصلاة القادمة: الاسم، الوقت في شارة ذهبية، وعدّ تنازلي حيّ بتسمية واضحة. */
class NextPrayerWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snap = WidgetData.load(context)
        provideContent {
            if (snap == null) Empty(localized(context)) else {
                val ctx = localized(context)
                Card(ctx) {
                    Column(
                        GlanceModifier.fillMaxSize().padding(W.PAD_DP.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            snap.nextName,
                            style = TextStyle(color = Cream, fontSize = 17.sp, fontWeight = FontWeight.Bold),
                            maxLines = 1
                        )
                        Spacer(GlanceModifier.height(4.dp))
                        Box(
                            GlanceModifier.fillMaxWidth().height(40.dp).background(SurfaceSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                snap.nextTime,
                                style = TextStyle(color = Gold, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                            )
                        }
                        Spacer(GlanceModifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (Build.VERSION.SDK_INT >= 24) {
                                AndroidRemoteViews(
                                    countdownViews(ctx, snap.nextAtMs, R.layout.widget_countdown, R.id.widget_countdown)
                                )
                            } else {
                                Text(
                                    snap.nextTime,
                                    style = TextStyle(color = Cream, fontSize = W.NAME_SP.sp, fontWeight = FontWeight.Bold)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** الصلوات الخمس لليوم في جدول يملأ المساحة، مع إبراز الصلاة القادمة بخلفية ذهبية شفافة. */
class AllPrayersWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snap = WidgetData.load(context)
        provideContent {
            if (snap == null) Empty(localized(context)) else {
                val ctx = localized(context)
                val rtl = isRtl(ctx)
                Card(ctx) {
                    Column(
                        GlanceModifier.fillMaxSize().padding(W.PAD_DP.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            GlanceModifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                ctx.getString(R.string.widget_all_title),
                                style = TextStyle(color = Cream, fontSize = W.TITLE_SP.sp, fontWeight = FontWeight.Bold)
                            )
                            Spacer(GlanceModifier.defaultWeight())
                            Image(img(R.drawable.wi_dome), null, GlanceModifier.size(W.ICON_DP.dp))
                        }
                        Spacer(GlanceModifier.height(4.dp))
                        Box(GlanceModifier.fillMaxWidth().height(1.dp).background(Color(0x66F0D98C))) {}
                        Spacer(GlanceModifier.height(4.dp))
                        snap.today.forEachIndexed { idx, line ->
                            val next = idx == snap.highlightIndex
                            val rowMod = GlanceModifier.fillMaxWidth().defaultWeight()
                                .let { if (next) it.background(SurfaceSoft) else it }
                            Row(rowMod.padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                val icon: @Composable RowScope.() -> Unit = {
                                    Image(img(W.PRAYER_ICONS[idx]), null, GlanceModifier.size(W.ICON_DP.dp))
                                    Spacer(GlanceModifier.width(6.dp))
                                }
                                val name: @Composable RowScope.() -> Unit = {
                                    Text(
                                        line.name,
                                        style = TextStyle(
                                            color = Cream, fontSize = W.NAME_SP.sp,
                                            fontWeight = if (next) FontWeight.Bold else FontWeight.Normal,
                                            textAlign = TextAlign.Center
                                        ),
                                        maxLines = 1
                                    )
                                }
                                val time: @Composable RowScope.() -> Unit = {
                                    Spacer(GlanceModifier.defaultWeight())
                                    Text(
                                        line.time,
                                        style = TextStyle(
                                            color = if (next) Gold else White, fontSize = W.TIME_SP.sp,
                                            fontWeight = if (next) FontWeight.Bold else FontWeight.Normal
                                        )
                                    )
                                }
                                listOf(icon, name, time).forEach { it() }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** الصلوات الخمس في صف واحد، وتحته سطر واحد: «متبقٍ …» أو «المغرب الآن». */
class CompactRowWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snap = WidgetData.load(context)
        provideContent {
            if (snap == null) Empty(localized(context)) else {
                val ctx = localized(context)
                val rtl = isRtl(ctx)
                Card(ctx) {
                    Column(GlanceModifier.fillMaxSize().padding(horizontal = W.PAD_DP.dp, vertical = 6.dp)) {
                        Row(GlanceModifier.fillMaxWidth().defaultWeight(), verticalAlignment = Alignment.CenterVertically) {
                            snap.today.mapIndexed { i, line -> i to line }.forEach { (i, line) ->
                                val next = i == snap.highlightIndex
                                val mod = GlanceModifier.defaultWeight().fillMaxHeight()
                                    .padding(horizontal = 2.dp)
                                    .let { if (next) it.background(SurfaceSoft) else it }
                                Column(
                                    mod,
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Image(img(W.PRAYER_ICONS[i]), null, GlanceModifier.size(W.ICON_DP.dp))
                                    Spacer(GlanceModifier.height(2.dp))
                                    Text(
                                        line.name,
                                        style = TextStyle(
                                            color = Cream, fontSize = W.NAME_SP.sp,
                                            fontWeight = if (next) FontWeight.Bold else FontWeight.Normal,
                                            textAlign = TextAlign.Center
                                        ),
                                        maxLines = 1
                                    )
                                    Text(
                                        line.time,
                                        style = TextStyle(
                                            color = if (next) Gold else White, fontSize = W.TIME_SP.sp,
                                            textAlign = TextAlign.Center
                                        ),
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                        Box(GlanceModifier.fillMaxWidth().height(18.dp), contentAlignment = Alignment.Center) {
                            if (snap.adhanNow) {
                                Text(
                                    ctx.getString(R.string.widget_now, snap.today[snap.highlightIndex].name),
                                    style = TextStyle(color = Gold, fontSize = W.BODY_SP.sp, fontWeight = FontWeight.Bold)
                                )
                            } else if (Build.VERSION.SDK_INT >= 24) {
                                AndroidRemoteViews(
                                    rowCountdownViews(ctx, snap.highlightAtMs, snap.today[snap.highlightIndex].name)
                                )
                            }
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
