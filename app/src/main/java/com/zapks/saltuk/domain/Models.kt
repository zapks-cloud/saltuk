package com.zapks.saltuk.domain

import com.batoulapps.adhan.CalculationMethod
import com.batoulapps.adhan.HighLatitudeRule

enum class Prayer { FAJR, SUNRISE, DHUHR, ASR, MAGHRIB, ISHA }

/** صيغة عرض الوقت في كل التطبيق: 12 ساعة، 24 ساعة، أو حسب إعداد النظام. */
enum class TimeFormat(val key: String) {
    TWELVE("12"), TWENTY_FOUR("24"), SYSTEM("system");

    companion object {
        const val PREF_KEY = "time_format"
        fun parse(v: String?): TimeFormat = values().firstOrNull { it.key == v } ?: TWELVE
    }
}

/** نوع التنبيه لكل صلاة. */
enum class AlertType { NOTIFICATION, SOUND, SILENT }

data class PrayerAlert(
    val enabled: Boolean,
    val type: AlertType,
    val advanceMinutes: Int
)

/** تنبيه قبل الأذان بعدد دقائق: مستقل عن تنبيه وقت الصلاة نفسه. */
data class PrayerReminder(val on: Boolean = false, val minutes: Int = 10)

/**
 * مرجع المواقيت المعتمد في بلد معيّن، حين لا تكفي طريقة حساب عامة.
 * «الأوقاف المغربية»: زوايا 19/17، ومعامل ظل 1، وهوامش دقائق على الشروق والظهر والمغرب.
 */
object Authorities {
    const val MA_HABOUS = "MA_HABOUS"
}

data class AppSettings(
    val language: String = "ar",
    /** null = اختيار تلقائي حسب دولة المدينة */
    val method: CalculationMethod? = null,
    /** مرجع المواقيت المتَّبع (مثل الأوقاف المغربية)؛ null = لا مرجع خاص */
    val authority: String? = null,
    val fajrAngle: Double? = null,
    val ishaAngle: Double? = null,
    val highLatitudeRule: HighLatitudeRule = HighLatitudeRule.MIDDLE_OF_THE_NIGHT,
    /** null = المنطقة الزمنية للمدينة */
    val timezone: String? = null,
    val alerts: Map<Prayer, PrayerAlert> = Prayer.values().associateWith {
        PrayerAlert(enabled = it != Prayer.SUNRISE, type = AlertType.NOTIFICATION, advanceMinutes = 0)
    },
    /** تنبيه بقرب موعد الأذان لكل صلاة (ما عدا الشروق) */
    val reminders: Map<Prayer, PrayerReminder> = Prayer.values().associateWith { PrayerReminder() },
    /** نوع تنبيه «بقرب الأذان»: إشعار أو صوت أو صامت */
    val reminderType: AlertType = AlertType.SOUND,
    /** وقت آخر حساب ناجح بالميلي ثانية، 0 = لم يحدث */
    val lastCalculation: Long = 0L,
    /** صيغة الوقت المختارة (12 أو 24 أو حسب النظام) */
    val timeFormat: TimeFormat = TimeFormat.TWELVE
)
