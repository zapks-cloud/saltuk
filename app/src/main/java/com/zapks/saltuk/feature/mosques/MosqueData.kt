package com.zapks.saltuk.feature.mosques

import android.content.Context
import androidx.room.*
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.*

data class Mosque(val id: String, val name: String, val address: String, val lat: Double, val lon: Double, val distanceM: Int)

/** نتائج البحث محفوظة محلياً لمدة 7 أيام. cacheKey = إحداثيات مقرّبة + نصف القطر. */
@Entity(tableName = "mosque_cache", primaryKeys = ["cacheKey", "id"])
data class MosqueRow(val cacheKey: String, val id: String, val name: String, val address: String, val lat: Double, val lon: Double, val fetchedAt: Long)

@Dao
interface MosqueDao {
    @Query("SELECT * FROM mosque_cache WHERE cacheKey = :key") suspend fun rows(key: String): List<MosqueRow>
    @Query("DELETE FROM mosque_cache WHERE cacheKey = :key") suspend fun clear(key: String)
    @Query("DELETE FROM mosque_cache WHERE fetchedAt < :before") suspend fun purge(before: Long)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun put(rows: List<MosqueRow>)
}

@Database(entities = [MosqueRow::class], version = 1, exportSchema = false)
abstract class MosqueDatabase : RoomDatabase() { abstract fun dao(): MosqueDao }

@Module
@InstallIn(SingletonComponent::class)
object MosqueModule {
    @Provides @Singleton fun db(@ApplicationContext c: Context): MosqueDatabase = Room.databaseBuilder(c, MosqueDatabase::class.java, "mosques.db").build()
    @Provides fun dao(db: MosqueDatabase): MosqueDao = db.dao()
}

object MosqueLogic {
    const val TTL_MS = 7L * 24 * 3600 * 1000
    const val RADIUS_OPTIONS_KM = "1,3,10"

    fun cacheKey(lat: Double, lon: Double, radiusKm: Int) = "%.3f,%.3f,%d".format(java.util.Locale.US, lat, lon, radiusKm)
    fun isFresh(fetchedAt: Long, now: Long) = now - fetchedAt < TTL_MS

    fun distanceM(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Int {
        val r = 6371000.0
        val dLat = Math.toRadians(lat2 - lat1); val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) + cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
        return (2 * r * asin(sqrt(a))).roundToInt()
    }

    fun overpassQuery(lat: Double, lon: Double, radiusKm: Int): String {
        val r = radiusKm * 1000
        return "[out:json][timeout:25];(" +
            "node[\"amenity\"=\"place_of_worship\"][\"religion\"=\"muslim\"](around:$r,$lat,$lon);" +
            "way[\"amenity\"=\"place_of_worship\"][\"religion\"=\"muslim\"](around:$r,$lat,$lon);" +
            "relation[\"amenity\"=\"place_of_worship\"][\"religion\"=\"muslim\"](around:$r,$lat,$lon););out center 80;"
    }

    /** يحوّل رد Overpass إلى قائمة مساجد مرتبة بالأقرب. الاسم الفارغ يُستبدل بالنص الاحتياطي. */
    fun parse(json: String, userLat: Double, userLon: Double, unnamed: String): List<Mosque> {
        val els = try { JSONObject(json).optJSONArray("elements") } catch (_: Exception) { null } ?: return emptyList()
        return (0 until els.length()).mapNotNull { i ->
            val e = els.getJSONObject(i)
            val tags = e.optJSONObject("tags")
            val lat = if (e.has("lat")) e.getDouble("lat") else e.optJSONObject("center")?.optDouble("lat") ?: return@mapNotNull null
            val lon = if (e.has("lon")) e.getDouble("lon") else e.optJSONObject("center")?.optDouble("lon") ?: return@mapNotNull null
            val name = listOf("name", "name:ar", "name:en").firstNotNullOfOrNull { tags?.optString(it, "")?.takeIf { s -> s.isNotBlank() } } ?: unnamed
            val addr = listOfNotNull(
                tags?.optString("addr:street", "")?.takeIf { it.isNotBlank() }?.let { s -> tags.optString("addr:housenumber", "").let { n -> if (n.isBlank()) s else "$s $n" } },
                tags?.optString("addr:city", "")?.takeIf { it.isNotBlank() }).joinToString("، ")
            Mosque(e.optString("type", "n").take(1) + e.optLong("id"), name, addr, lat, lon, distanceM(userLat, userLon, lat, lon))
        }.sortedBy { it.distanceM }
    }
}

data class MosqueResult(val mosques: List<Mosque>, val fromCache: Boolean, val offlineStale: Boolean)

@Singleton
class MosqueRepository @Inject constructor(private val dao: MosqueDao) {
    /** يعيد الكاش إن كان حديثاً، وإلا يجلب من OpenStreetMap (Overpass عبر HTTPS). عند فشل الشبكة يعرض آخر كاش إن وُجد. */
    suspend fun search(lat: Double, lon: Double, radiusKm: Int, unnamed: String): Result<MosqueResult> = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val key = MosqueLogic.cacheKey(lat, lon, radiusKm)
        dao.purge(now - MosqueLogic.TTL_MS * 4)
        val cached = dao.rows(key)
        fun fromRows(r: List<MosqueRow>) = r.map { Mosque(it.id, it.name, it.address, it.lat, it.lon, MosqueLogic.distanceM(lat, lon, it.lat, it.lon)) }.sortedBy { it.distanceM }
        if (cached.isNotEmpty() && MosqueLogic.isFresh(cached.first().fetchedAt, now)) return@withContext Result.success(MosqueResult(fromRows(cached), true, false))
        try {
            val body = post(MosqueLogic.overpassQuery(lat, lon, radiusKm))
            val list = MosqueLogic.parse(body, lat, lon, unnamed)
            dao.clear(key)
            dao.put(list.map { MosqueRow(key, it.id, it.name, it.address, it.lat, it.lon, now) })
            Result.success(MosqueResult(list, false, false))
        } catch (e: Exception) {
            if (cached.isNotEmpty()) Result.success(MosqueResult(fromRows(cached), true, true)) else Result.failure(e)
        }
    }

    /**
     * خوادم Overpass العامة تتباطأ أو تتعطل أحياناً (overpass-api.de قد يستغرق أكثر من 30 ثانية فتنتهي المهلة).
     * نجرّب عدة خوادم HTTPS بالتتابع، ونقبل فقط ردّ JSON صالحاً فيه "elements".
     */
    private val endpoints = listOf(
        "https://overpass.private.coffee/api/interpreter",
        "https://overpass-api.de/api/interpreter",
        "https://overpass.kumi.systems/api/interpreter",
        "https://maps.mail.ru/osm/tools/overpass/api/interpreter"
    )

    private fun post(query: String): String {
        var last: Exception = java.io.IOException("no endpoint")
        for (ep in endpoints) {
            try {
                val body = postTo(ep, query)
                if (body.trimStart().startsWith("{") && body.contains("\"elements\"")) return body
                last = java.io.IOException("bad response from $ep")
            } catch (e: Exception) { last = e }
        }
        throw last
    }

    private fun postTo(endpoint: String, query: String): String {
        val c = URL(endpoint).openConnection() as HttpURLConnection
        try {
            c.requestMethod = "POST"; c.doOutput = true; c.connectTimeout = 8000; c.readTimeout = 25000
            c.setRequestProperty("User-Agent", "SALTUK-Android/1.4 (github.com/zapks-cloud/saltuk)")
            c.setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
            c.outputStream.use { it.write(("data=" + URLEncoder.encode(query, "UTF-8")).toByteArray()) }
            if (c.responseCode !in 200..299) throw java.io.IOException("HTTP ${c.responseCode}")
            return c.inputStream.bufferedReader().use { it.readText() }
        } finally { c.disconnect() }
    }
}
