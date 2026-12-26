package com.zapks.saltuk.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zapks.saltuk.LocationHelper
import com.zapks.saltuk.data.CityDao
import com.zapks.saltuk.data.CityEntity
import com.zapks.saltuk.data.SavedCity
import com.zapks.saltuk.ui.normalizeCityQuery
import com.zapks.saltuk.data.SettingsRepository
import com.zapks.saltuk.domain.AppSettings
import com.zapks.saltuk.domain.DayTimes
import com.zapks.saltuk.domain.Prayer
import com.zapks.saltuk.domain.PrayerCalculator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZonedDateTime
import javax.inject.Inject

@HiltViewModel
class SplashViewModel @Inject constructor(private val repo: SettingsRepository) : ViewModel() {
    suspend fun hasCity(): Boolean = repo.currentCity() != null
}

enum class LocState { IDLE, LOADING, FAILED }

/** تحديد الموقع الحالي ثم حفظ أقرب مدينة (بإحداثيات الجهاز الفعلية). */
@HiltViewModel
class LocationViewModel @Inject constructor(
    private val helper: LocationHelper,
    private val dao: CityDao,
    private val repo: SettingsRepository
) : ViewModel() {
    val state = MutableStateFlow(LocState.IDLE)

    fun detect(onDone: (Boolean) -> Unit) {
        if (state.value == LocState.LOADING) return
        viewModelScope.launch {
            state.value = LocState.LOADING
            val loc = helper.current()
            val city = loc?.let { dao.nearest(it.latitude, it.longitude) }
            if (loc == null || city == null) {
                state.value = LocState.FAILED
                onDone(false)
                return@launch
            }
            repo.saveCity(
                SavedCity(name = city.name, nameAr = city.nameAr, countryCode = city.countryCode,
                    latitude = loc.latitude, longitude = loc.longitude, timezone = city.timezone)
            )
            state.value = LocState.IDLE
            onDone(true)
        }
    }
}

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
@HiltViewModel
class CityViewModel @Inject constructor(
    private val dao: CityDao,
    private val repo: SettingsRepository
) : ViewModel() {
    val query = MutableStateFlow("")
    val suggested = MutableStateFlow<List<CityEntity>>(emptyList())

    /** المدينة المحفوظة الآن، لوضع علامة عليها في القائمة. */
    val current: StateFlow<SavedCity?> = repo.savedCity.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val results: StateFlow<List<CityEntity>> = query.debounce(250).mapLatest {
        val q = it.trim()
        if (q.length < 2) emptyList() else {
            val direct = dao.search(q)
            // إن لم يكفِ البحث الحرفي نجرّب الصيغة المتسامحة مع التشكيل والهمزات
            if (direct.size >= 5) direct
            else (direct + dao.searchLoose(normalizeCityQuery(q))).distinctBy { c -> c.id }.take(50)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            val picks = listOf("Mecca" to "SA", "Medina" to "SA", "Cairo" to "EG", "Riyadh" to "SA", "Dubai" to "AE",
                "Amman" to "JO", "Doha" to "QA", "Kuwait City" to "KW", "Istanbul" to "TR", "Casablanca" to "MA", "London" to "GB")
            suggested.value = picks.mapNotNull { dao.find(it.first, it.second) }
        }
    }

    fun select(c: CityEntity, onDone: () -> Unit) {
        viewModelScope.launch {
            repo.saveCity(SavedCity(name = c.name, nameAr = c.nameAr, countryCode = c.countryCode,
                latitude = c.latitude, longitude = c.longitude, timezone = c.timezone))
            onDone()
        }
    }
}

sealed interface HomeUi {
    data object Loading : HomeUi
    data object NoCity : HomeUi
    data class Ready(
        val city: SavedCity, val settings: AppSettings, val day: DayTimes,
        val next: Prayer, val nextAt: ZonedDateTime, val remainingSeconds: Long
    ) : HomeUi
}

@HiltViewModel
class HomeViewModel @Inject constructor(private val repo: SettingsRepository) : ViewModel() {
    /** تفعيل تنبيه صلاة من الرئيسية، عبر نفس مفتاح إعدادات الإشعارات دون تغيير منطق الجدولة */
    fun setAlert(p: Prayer, on: Boolean) { viewModelScope.launch { repo.set("n_${p.name}_on", if (on) "1" else "0") } }

    private val ticker = flow { while (true) { emit(ZonedDateTime.now()); delay(1000) } }
    private var cache: Triple<Pair<SavedCity, AppSettings>, LocalDate, DayTimes>? = null
    /** آخر يوم سُجّل له وقت حساب ناجح، حتى لا يتكرر التسجيل كل ثانية */
    private var stampedDate: LocalDate? = null

    val ui: StateFlow<HomeUi> = combine(repo.savedCity, repo.settings, ticker) { city, s, now ->
        if (city == null) return@combine HomeUi.NoCity
        val zone = PrayerCalculator.zone(s, city)
        val date = now.withZoneSameInstant(zone).toLocalDate()
        val key = city to s
        val c = cache
        val day = if (c != null && c.first == key && c.second == date) c.third
        else PrayerCalculator.compute(city, s, date).also { cache = Triple(key, date, it) }
        // تسجيل وقت آخر حساب ناجح: أول تشغيل، تغيير المدينة، وكل يوم جديد
        if (stampedDate != date) {
            stampedDate = date
            repo.markCalculated()
        }
        val (next, at) = PrayerCalculator.next(city, s, now)
        HomeUi.Ready(city, s, day, next, at, java.time.Duration.between(now, at).seconds)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HomeUi.Loading)
}

@HiltViewModel
class SettingsViewModel @Inject constructor(private val repo: SettingsRepository) : ViewModel() {
    val settings: StateFlow<AppSettings> = repo.settings.stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())
    /** إعدادات الأذان وميزات المرحلة الثانية من التخزين الخام نفسه */
    val p2: StateFlow<com.zapks.saltuk.feature.Phase2Settings> = repo.rawPrefs
        .map { com.zapks.saltuk.feature.Phase2Settings.parse(it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, com.zapks.saltuk.feature.Phase2Settings())
    val city: StateFlow<SavedCity?> = repo.savedCity.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun set(key: String, value: String?, then: () -> Unit = {}) {
        viewModelScope.launch { repo.set(key, value); then() }
    }

    fun recalculate(then: () -> Unit = {}) { viewModelScope.launch { repo.markCalculated(); then() } }

    /** قراءة الإعدادات الخام الحالية مرة واحدة (للنوافذ التي تظهر مرة) */
    suspend fun rawPrefsNow(): Map<String, String> = repo.rawPrefsNow()
}
