package com.zapks.saltuk.notify

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.zapks.saltuk.data.SavedCity
import com.zapks.saltuk.domain.AppSettings
import com.zapks.saltuk.domain.Prayer
import com.zapks.saltuk.domain.PrayerCalculator
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.ZoneId
import java.time.ZonedDateTime
import javax.inject.Inject
import javax.inject.Singleton

/**
 * يجدول تنبيهات الصلوات لسبعة أيام قادمة، ولكل خانة (يوم + صلاة + نوع) طلب مستقل.
 *
 * قاعدة حاسمة: أندرويد يعتبر طلبين متساويين إذا اتفق مكوّنهما ورقم الطلب، ويتجاهل الإضافات،
 * والطلب الجديد يلغي القديم. لذلك لا بد أن يدخل رقم اليوم في رقم الطلب، وإلا صارت الأيام
 * السبعة خانة واحدة تبقى في آخر يوم، فلا يصل تنبيه اليوم ولا الغد.
 */
@Singleton
class AlarmScheduler @Inject constructor(@ApplicationContext private val ctx: Context) {
    private val am get() = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun canScheduleExact(): Boolean = Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()

    companion object {
        /** منبّه صيانة يومي يعيد بناء الجدول بلا فتح التطبيق. */
        const val ACTION_REFRESH = "com.zapks.saltuk.action.REFRESH_ALARMS"
    }

    /**
     * قفل: البثّتان اللتان تصلان في اللحظة نفسها (تنبيه + ودجة) تستدعيان الجدولة معاً،
     * فبلا قفل يمسح أحدهما ما أضافه الآخر.
     */
    private val lock = Any()

    fun schedule(city: SavedCity, s: AppSettings, from: ZonedDateTime = ZonedDateTime.now()) {
        synchronized(lock) { scheduleLocked(city, s, from) }
    }

    private fun scheduleLocked(city: SavedCity, s: AppSettings, from: ZonedDateTime) {
        val z = PrayerCalculator.zone(s, city)
        val today = from.withZoneSameInstant(z).toLocalDate()
        // مسح شامل أولاً: أي منبّه من نسخة سابقة أو من قاعدة توقيت سابقة أو من جدول
        // كُتب حول منتصف الليل يبقى حياً بلا هذا المسح، فينطلق مع الجديد فيؤذّن مرتين.
        cancelAll()
        for (offset in 0 until AlarmSlots.DAYS_AHEAD) {
            val date = today.plusDays(offset.toLong())
            val day = PrayerCalculator.compute(city, s, date)
            // الرمز مشتق من اليوم التقويمي نفسه لا من موضعه في الحلقة:
            // جدول أمس كان يضع صلاة الغد برمز ١ وجدول اليوم برمز ٠، فينطلق المنبّهان معاً وأذانان.
            val slot = Math.floorMod(date.toEpochDay(), AlarmSlots.DAYS_AHEAD.toLong()).toInt()
            for (p in Prayer.values()) {
                val t = day.times.getValue(p)
                val a = s.alerts.getValue(p)
                val fire = t.minusMinutes(a.advanceMinutes.toLong())
                // الإلغاء قبل الضبط: إطفاء التنبيه أو تغيير وقته لا يترك منبهاً قديماً حياً
                if (a.enabled && fire.isAfter(from)) set(fire, p, a.advanceMinutes, false, slot)
                else am.cancel(pending(p, a.advanceMinutes, false, slot))

                // منبّه تحديث الودجة: يُضبط لكل صلاة مهما كانت إعدادات التنبيه أو الأذان،
                // وإلا لم تنتقل الصلاة القادمة في الودجة عند من أطفأ التنبيهات
                if (p != Prayer.SUNRISE) {
                    val wp = widgetPending(p, slot)
                    if (t.isAfter(from)) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t.toInstant().toEpochMilli(), wp)
                    else am.cancel(wp)
                }

                val r = s.reminders[p]
                if (r != null && r.on && p != Prayer.SUNRISE) {
                    val remind = t.minusMinutes(r.minutes.toLong())
                    if (remind.isAfter(from)) set(remind, p, r.minutes, true, slot)
                    else am.cancel(pending(p, r.minutes, true, slot))
                }
            }
        }
        armDailyRefresh(z, from)
    }

    /**
     * يلغي كل منبّه يمكن للتطبيق أن يكون قد جدوله: تنبيهات وتذكيرات الأيام السبعة،
     * منبّهات الودجة، منبّه الصيانة، والطلب المفرد من النسخ القديمة. أرقام الطلبات
     * محدودة ومعروفة، فالمسح كامل ولا يترك خانة خلفه.
     */
    private fun cancelAll() {
        am.cancel(legacyPending())
        am.cancel(refreshPending())
        for (slot in 0 until AlarmSlots.DAYS_AHEAD) {
            for (p in Prayer.values()) {
                am.cancel(pending(p, 0, false, slot))
                am.cancel(pending(p, 0, true, slot))
                am.cancel(widgetPending(p, slot))
            }
        }
    }

    private fun set(at: ZonedDateTime, prayer: Prayer, advance: Int, reminder: Boolean, dayOffset: Int) {
        val pi = pending(prayer, advance, reminder, dayOffset)
        val ms = at.toInstant().toEpochMilli()
        if (canScheduleExact()) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ms, pi)
        else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ms, pi)
    }

    private fun pending(p: Prayer, advance: Int, reminder: Boolean, dayOffset: Int): PendingIntent {
        val i = Intent(ctx, PrayerAlarmReceiver::class.java)
            .putExtra("advance", advance)
            .putExtra("reminder", reminder)
            .putExtra("prayer", p.name)
        val code = AlarmSlots.code(dayOffset, p.ordinal, reminder)
        return PendingIntent.getBroadcast(
            ctx, code, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    /**
     * منبّه واحد يومياً بعد منتصف الليل يعيد بناء الجدول من داخل التطبيق نفسه،
     * فتمتلئ نافذة الأيام السبعة من جديد دون أن يفتح المستخدم التطبيق.
     */
    private fun armDailyRefresh(z: ZoneId, from: ZonedDateTime) {
        val now = from.withZoneSameInstant(z)
        var at = now.toLocalDate().atTime(0, 5).atZone(z)
        if (!at.isAfter(now)) at = at.plusDays(1)
        val pi = refreshPending()
        val ms = at.toInstant().toEpochMilli()
        if (canScheduleExact()) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ms, pi)
        else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ms, pi)
    }

    private fun refreshPending() = PendingIntent.getBroadcast(
        ctx, AlarmSlots.REQUEST_MAINTENANCE,
        Intent(ctx, PrayerAlarmReceiver::class.java).setAction(ACTION_REFRESH),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    private fun widgetPending(p: Prayer, slot: Int): PendingIntent {
        val i = Intent(ctx, PrayerAlarmReceiver::class.java)
            .putExtra("prayer", p.name)
            .putExtra("advance", 0)
            .putExtra("reminder", false)
            .putExtra("widget_only", true)
        return PendingIntent.getBroadcast(
            ctx, AlarmSlots.widgetCode(slot, p.ordinal), i,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun legacyPending(): PendingIntent = PendingIntent.getBroadcast(
        ctx, 7, Intent(ctx, PrayerAlarmReceiver::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
}

/**
 * أرقام طلبات المنبهات، حساب نقي بلا أندرويد حتى يُختبر مباشرة.
 * كل (يوم + صلاة + تنبيه/تذكير) له رقم فريد، لأن أندرويد يلغي المنبه القديم
 * إذا جاء طلب مساوٍ له: نفس المكوّن ونفس رقم الطلب، والإضافات لا تُحتسب.
 */
object AlarmSlots {
    const val REQUEST_BASE = 100
    /** منبّه الصيانة اليومي، خارج نطاق الصلوات. */
    const val REQUEST_MAINTENANCE = 900
    /** منبّهات تحديث الودجة: مساحة أرقام مستقلة عن التنبيهات والتذكيرات. */
    const val REQUEST_WIDGET_BASE = 600
    /** 64 = 6 صلوات × (تنبيه + تذكير) مع هامش. */
    const val DAY_STRIDE = 64
    const val DAYS_AHEAD = 7

    fun code(dayOffset: Int, prayerOrdinal: Int, reminder: Boolean): Int =
        REQUEST_BASE + dayOffset * DAY_STRIDE + prayerOrdinal * 2 + if (reminder) 1 else 0

    /** رقم منبّه تحديث الودجة عند دخول وقت الصلاة، خارج مساحة التنبيهات. */
    fun widgetCode(daySlot: Int, prayerOrdinal: Int): Int =
        REQUEST_WIDGET_BASE + daySlot * 8 + prayerOrdinal
}
