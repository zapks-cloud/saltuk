package com.zapks.saltuk.notify

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.zapks.saltuk.data.SavedCity
import com.zapks.saltuk.data.SettingsRepository
import com.zapks.saltuk.domain.AppSettings
import com.zapks.saltuk.domain.Prayer
import com.zapks.saltuk.domain.PrayerCalculator
import com.zapks.saltuk.feature.Phase2Hooks
import com.zapks.saltuk.feature.Phase2Settings
import com.zapks.saltuk.feature.fajr.FajrLogic
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

/**
 * يستقبل وقت التنبيه فيعرض الإشعار أو يشغّل الأذان، ثم يعيد بناء الجدول.
 * الجدولة تأتي أولاً حتى لو تعثّر عرض الإشعار لا تتوقف سلسلة التنبيهات.
 * ويستقبل أيضاً منبّه الصيانة اليومي الذي لا يفعل شيئاً غير إعادة الجدولة.
 */
@AndroidEntryPoint
class PrayerAlarmReceiver : BroadcastReceiver() {
    @Inject lateinit var repo: SettingsRepository
    @Inject lateinit var scheduler: AlarmScheduler

    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                val city = repo.currentCity() ?: return@launch
                val s = repo.settings.first()
                runCatching { scheduler.schedule(city, s) }
                // دخول وقت الصلاة يحرّك تظليل الودجة إلى الصلاة القادمة فوراً، بلا فتح التطبيق
                if (com.zapks.saltuk.feature.FeatureFlags.WIDGETS) {
                    runCatching { com.zapks.saltuk.feature.widgets.WidgetUpdater.refreshNow(context) }
                }
                // منبّه الودجة لا يُشعر ولا يشغّل أذاناً، وظيفته فقط تحريك التظليل
                val widgetOnly = intent.getBooleanExtra("widget_only", false)
                if (intent.action != AlarmScheduler.ACTION_REFRESH && !widgetOnly) {
                    runCatching { deliver(context, intent, city, s) }
                }
            } finally {
                pending.finish()
            }
        }
    }

    private suspend fun deliver(context: Context, intent: Intent, city: SavedCity, s: AppSettings) {
        val prayer = intent.getStringExtra("prayer")?.let { runCatching { Prayer.valueOf(it) }.getOrNull() }
            ?: return
        val advance = intent.getIntExtra("advance", 0)
        val name = city.nameAr.takeIf { s.language == "ar" } ?: city.name
        val p2 = Phase2Settings.parse(repo.rawPrefsNow())
        // منبّه الفجر ومنبّه الصلاة يقعان في الدقيقة نفسها، فيُسمع صوتان ويظهر إشعاران.
        // المنبّه هو الذي يُسمَع (وفيه الأذان إن اختاره المستخدم)، فلا أذان ولا إشعار صلاة فوقه.
        if (advance == 0 && prayer == Prayer.FAJR && p2.fajrEnabled && fajrAlarmRingsNow(city, s, p2)) return
        // تسليم واحد لكل (يوم + صلاة + نوع): منبّه ثانٍ لنفس اللحظة يُسقط هنا
        val today = LocalDate.now()
        val day = today.toString()
        val key = DeliveryGuard.key(today, prayer, advance)
        if (DeliveryGuard.isDelivered(context, day, key)) return
        DeliveryGuard.markDelivered(context, day, key)
        if (intent.getBooleanExtra("reminder", false)) {
            // تنبيه «بقرب الأذان»: إشعار فقط بلا أذان
            NotificationHelper.show(context, prayer, s.reminderType, advance, name)
            return
        }
        val a = s.alerts.getValue(prayer)
        // المرحلة الثانية: أذان وصامت. إن شُغّل الأذان فإشعار الخدمة يغني عن إشعار المرحلة الأولى
        val adhanPlays = Phase2Hooks.adhanFor(context, p2, prayer, advance) != null
        if (a.enabled) Phase2Hooks.onPrayerTime(context, p2, prayer, advance)
        if (a.enabled && !adhanPlays) NotificationHelper.show(context, prayer, a.type, advance, name)
    }

    /** هل يرنّ منبّه الفجر في هذه الدقيقة؟ (وقت الفجر ناقص إزاحة المنبّه) */
    private fun fajrAlarmRingsNow(city: SavedCity, s: AppSettings, p2: Phase2Settings): Boolean = runCatching {
        val z = PrayerCalculator.zone(s, city)
        val fajr = PrayerCalculator.compute(city, s, LocalDate.now(z)).times.getValue(Prayer.FAJR)
        val ring = FajrLogic.ringTime(fajr.toInstant().toEpochMilli(), p2.fajrOffsetMin)
        kotlin.math.abs(System.currentTimeMillis() - ring) <= 120_000L
    }.getOrDefault(false)
}
