package com.zapks.saltuk.feature.dhikr

import android.content.Context
import android.util.Log
import androidx.room.*
import com.zapks.saltuk.BuildConfig
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/** تقدّم العدّاد لكل ذكر في كل يوم. */
@Entity(tableName = "dhikr_progress", primaryKeys = ["dayKey", "itemId"])
data class DhikrProgress(val dayKey: String, val itemId: String, val count: Int)

@Dao
interface DhikrDao {
    @Query("SELECT count FROM dhikr_progress WHERE dayKey = :day AND itemId = :item")
    fun count(day: String, item: String): Flow<Int?>
    @Query("SELECT * FROM dhikr_progress WHERE dayKey = :day")
    fun today(day: String): Flow<List<DhikrProgress>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun put(p: DhikrProgress)
}

@Database(entities = [DhikrProgress::class], version = 1, exportSchema = false)
abstract class DhikrDatabase : RoomDatabase() { abstract fun dao(): DhikrDao }

@Module
@InstallIn(SingletonComponent::class)
object DhikrModule {
    @Provides @Singleton fun db(@ApplicationContext c: Context): DhikrDatabase = Room.databaseBuilder(c, DhikrDatabase::class.java, "dhikr.db").build()
    @Provides fun dao(db: DhikrDatabase): DhikrDao = db.dao()
}

@Singleton
class DhikrRepository @Inject constructor(@ApplicationContext private val ctx: Context, private val dao: DhikrDao) {
    private fun readAsset(name: String): String =
        try { ctx.assets.open(name).bufferedReader(Charsets.UTF_8).use { it.readText() } } catch (_: Exception) { "" }

    private val warn: (String) -> Unit = { if (BuildConfig.DEBUG) Log.w("Saltuk", it) }

    suspend fun dhikr(): DhikrData = withContext(Dispatchers.IO) { runCatching { DhikrJson.parse(readAsset("dhikr.json"), warn) }.getOrDefault(DhikrData(emptyList(), emptyList(), 0)) }
    suspend fun content(): ContentData = withContext(Dispatchers.IO) { runCatching { ContentJson.parse(readAsset("content.json"), warn) }.getOrDefault(ContentData(emptyList(), emptyList(), 0)) }

    fun dayKey(): String = LocalDate.now().toString()
    fun count(item: String) = dao.count(dayKey(), item)
    fun today() = dao.today(dayKey())
    suspend fun setCount(item: String, n: Int) = dao.put(DhikrProgress(dayKey(), item, n.coerceAtLeast(0)))
}
