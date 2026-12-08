package com.zapks.saltuk.feature

import android.content.Context
import com.zapks.saltuk.data.SavedCity
import com.zapks.saltuk.domain.AppSettings
import com.zapks.saltuk.domain.Prayer
import com.zapks.saltuk.feature.adhan.AdhanManifest
import com.zapks.saltuk.feature.adhan.AdhanPlayerService
import com.zapks.saltuk.feature.dhikr.DhikrReminders
import com.zapks.saltuk.feature.fajr.FajrAlarmScheduler
import com.zapks.saltuk.feature.silent.SilentModeController
import com.zapks.saltuk.feature.widgets.WidgetUpdater
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/** نقطة ربط وحيدة بين المرحلة الأولى وميزات المرحلة الثانية. */
object Phase2Hooks {
    /** هل سيشغّل الأذان لهذه الصلاة؟ (إن كان كذلك لا يُعرض إشعار المرحلة الأولى حتى لا يتكرر) */
    fun adhanFor(ctx: Context, p2: Phase2Settings, prayer: Prayer, advance: Int): String? {
        if (!FeatureFlags.ADHAN || advance != 0) return null
        // الجمعة: إن عُطّل أذان الجمعة يظهر إشعار عادي بدل الأذان
        if (prayer == Prayer.DHUHR && !p2.adhanFriday && java.time.LocalDate.now().dayOfWeek == java.time.DayOfWeek.FRIDAY) return null
        val id = p2.adhanIds[prayer] ?: return null
        return id.takeIf { AdhanManifest.find(ctx, it) != null }
    }

    /** يُستدعى من مستقبل تنبيه الصلاة عند وقت الصلاة نفسه. */
    fun onPrayerTime(ctx: Context, p2: Phase2Settings, prayer: Prayer, advance: Int) {
        if (advance != 0 || prayer == Prayer.SUNRISE) return
        adhanFor(ctx, p2, prayer, advance)?.let { AdhanPlayerService.play(ctx, it, prayer, false, p2.adhanVolume / 100f, p2.adhanInSilent) }
        if (FeatureFlags.SILENT_MODE && p2.silentEnabled) SilentModeController(ctx).onPrayerStart(p2.silentType, p2.silentWindowMin)
    }
}

/** يعيد جدولة كل ما يتبع المدينة والإعدادات: منبه الفجر، تذكير الأذكار، تحديث الأدوات. */
@Singleton
class Phase2Scheduler @Inject constructor(
    @ApplicationContext private val ctx: Context,
    private val fajr: FajrAlarmScheduler
) {
    private var lastSilentEnabled: Boolean? = null

    fun rescheduleAll(city: SavedCity, s: AppSettings, p2: Phase2Settings) {
        if (FeatureFlags.FAJR_ALARM) fajr.scheduleNext(city, s, p2)
        if (FeatureFlags.DHIKR) DhikrReminders.schedule(ctx, p2)
        if (FeatureFlags.WIDGETS) WidgetUpdater.scheduleNext(ctx)
        // عند تعطيل وضع الصامت نلغي الاستعادة المعلّقة ونعيد النمط
        if (lastSilentEnabled == true && !p2.silentEnabled) SilentModeController(ctx).disable()
        lastSilentEnabled = p2.silentEnabled
    }
}
