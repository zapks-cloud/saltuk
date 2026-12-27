package com.zapks.saltuk.data

import android.content.Context
import com.batoulapps.adhan.CalculationMethod
import com.batoulapps.adhan.HighLatitudeRule
import com.zapks.saltuk.domain.AlertType
import com.zapks.saltuk.domain.AppSettings
import com.zapks.saltuk.domain.Prayer
import com.zapks.saltuk.domain.PrayerReminder
import com.zapks.saltuk.domain.PrayerAlert
import com.zapks.saltuk.domain.TimeFormat
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SettingsRepository @Inject constructor(
    private val dao: UserDao,
    private val cityDao: CityDao,
    @ApplicationContext private val context: Context
) {
    val settings: Flow<AppSettings> = dao.observePrefs().map { list ->
        parse(list.associate { it.key to it.value })
    }
    val savedCity: Flow<SavedCity?> = dao.observeCity()
    /** كل الإعدادات الخام (تستخدمها ميزات المرحلة الثانية) */
    val rawPrefs: Flow<Map<String, String>> = dao.observePrefs().map { l -> l.associate { it.key to it.value } }
    suspend fun rawPrefsNow(): Map<String, String> = rawPrefs.first()

    suspend fun currentCity(): SavedCity? {
        val saved = dao.getCity() ?: return null
        // المدينة المحفوظة قبل إضافة الاسم العربي تبقى بلا اسم عربي في الودجت،
        // فنكمله من قاعدة المدن مرة واحدة ثم نحفظه.
        if (!saved.nameAr.isNullOrBlank()) return saved
        val ar = runCatching { cityDao.find(saved.name, saved.countryCode)?.nameAr }.getOrNull()
        if (ar.isNullOrBlank()) return saved
        val fixed = saved.copy(nameAr = ar)
        runCatching { dao.putCity(fixed) }
        return fixed
    }

    suspend fun set(key: String, value: String?) {
        // القيمة الفارغة تعني الرجوع للوضع الافتراضي
        dao.putPref(PrefEntity(key, value ?: ""))
        if (key == KEY_LANG && value != null) {
            // نسخة سريعة لاستخدامها قبل تحميل قاعدة البيانات عند بدء التشغيل
            context.getSharedPreferences("boot", Context.MODE_PRIVATE).edit().putString(KEY_LANG, value).apply()
        }
    }

    suspend fun saveCity(city: SavedCity) = dao.putCity(city)

    suspend fun markCalculated() = set(KEY_LAST_CALC, System.currentTimeMillis().toString())

    private fun parse(m: Map<String, String>): AppSettings {
        fun str(k: String) = m[k]?.takeIf { it.isNotEmpty() }
        val alerts = Prayer.values().associateWith { p ->
            val d = PrayerAlert(p != Prayer.SUNRISE, AlertType.NOTIFICATION, 0)
            PrayerAlert(
                enabled = str("n_${p.name}_on")?.let { it == "1" } ?: d.enabled,
                type = str("n_${p.name}_type")?.let { runCatching { AlertType.valueOf(it) }.getOrNull() } ?: d.type,
                advanceMinutes = 0 // التقديم صار في صفحة «التنبيه قبل الأذان»
            )
        }
        val reminders = Prayer.values().associateWith { p ->
            PrayerReminder(
                on = p != Prayer.SUNRISE && str("rem_${p.name}_on") == "1",
                minutes = str("rem_${p.name}_min")?.toIntOrNull()?.coerceIn(1, 120) ?: 10
            )
        }
        return AppSettings(
            reminders = reminders,
            reminderType = str("rem_type")?.let { runCatching { AlertType.valueOf(it) }.getOrNull() } ?: AlertType.SOUND,
            language = str(KEY_LANG) ?: "ar",
            method = str(KEY_METHOD)?.let { runCatching { CalculationMethod.valueOf(it) }.getOrNull() },
            authority = str(KEY_AUTHORITY),
            fajrAngle = str(KEY_FAJR)?.toDoubleOrNull(),
            ishaAngle = str(KEY_ISHA)?.toDoubleOrNull(),
            highLatitudeRule = str(KEY_HL)?.let { runCatching { HighLatitudeRule.valueOf(it) }.getOrNull() }
                ?: HighLatitudeRule.MIDDLE_OF_THE_NIGHT,
            timezone = str(KEY_TZ),
            alerts = alerts,
            lastCalculation = str(KEY_LAST_CALC)?.toLongOrNull() ?: 0L,
            timeFormat = TimeFormat.parse(str(TimeFormat.PREF_KEY))
        )
    }

    companion object {
        const val KEY_LANG = "lang"
        const val KEY_METHOD = "method"
        /** مرجع المواقيت المتَّبع، مثل الأوقاف المغربية */
        const val KEY_AUTHORITY = "authority"
        const val KEY_FAJR = "fajr_angle"
        const val KEY_ISHA = "isha_angle"
        const val KEY_HL = "high_lat"
        const val KEY_TZ = "timezone"
        const val KEY_LAST_CALC = "last_calc"
        /** إزاحة التاريخ الهجري بالأيام (-2 إلى +2) */
        const val KEY_HIJRI_ADJ = "hijri_adj"
        /** بادئة مفتاح إزاحة دقائق كل صلاة: adj_FAJR، adj_DHUHR ... */
        const val KEY_ADJ_PREFIX = "adj_"
        /** آخر إصدار ظهرت له نافذة «ما الجديد» */
        const val KEY_SEEN_VERSION = "seen_version"
        /** هل سُئل المستخدم عن استثناء البطارية من قبل */
        const val KEY_BATT_ASKED = "batt_asked"
    }
}
