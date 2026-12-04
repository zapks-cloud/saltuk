package com.zapks.saltuk.domain

import com.batoulapps.adhan.CalculationMethod
import com.batoulapps.adhan.HighLatitudeRule

enum class Prayer { FAJR, SUNRISE, DHUHR, ASR, MAGHRIB, ISHA }

/** نوع التنبيه لكل صلاة. */
enum class AlertType { NOTIFICATION, SOUND, SILENT }

data class PrayerAlert(
    val enabled: Boolean,
    val type: AlertType,
    val advanceMinutes: Int
)

data class AppSettings(
    val language: String = "ar",
    /** null = اختيار تلقائي حسب دولة المدينة */
    val method: CalculationMethod? = null,
    val fajrAngle: Double? = null,
    val ishaAngle: Double? = null,
    val highLatitudeRule: HighLatitudeRule = HighLatitudeRule.MIDDLE_OF_THE_NIGHT,
    /** null = المنطقة الزمنية للمدينة */
    val timezone: String? = null,
    val alerts: Map<Prayer, PrayerAlert> = Prayer.values().associateWith {
        PrayerAlert(enabled = it != Prayer.SUNRISE, type = AlertType.NOTIFICATION, advanceMinutes = 0)
    },
    /** وقت آخر حساب ناجح بالميلي ثانية، 0 = لم يحدث */
    val lastCalculation: Long = 0L
)
