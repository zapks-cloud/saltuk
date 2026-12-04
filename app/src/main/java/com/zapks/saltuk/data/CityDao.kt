package com.zapks.saltuk.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Query
import androidx.room.RoomDatabase

@Dao
interface CityDao {
    /** بحث بالعربية أو الإنجليزية؛ تظهر أولاً الأسماء التي تبدأ بنص البحث ثم الأكبر سكاناً. */
    @Query(
        "SELECT * FROM cities WHERE name LIKE '%' || :q || '%' OR name_ar LIKE '%' || :q || '%' " +
            "OR alt_ar LIKE '%' || :q || '%' " +
            "ORDER BY (name LIKE :q || '%' OR name_ar LIKE :q || '%') DESC, population DESC LIMIT 50"
    )
    suspend fun search(q: String): List<CityEntity>

    @Query("SELECT * FROM cities WHERE name = :name AND country_code = :cc ORDER BY population DESC LIMIT 1")
    suspend fun find(name: String, cc: String): CityEntity?

    /** أقرب مدينة لإحداثيات معينة (تقريب مسطح يكفي للاختيار). */
    @Query(
        "SELECT * FROM cities ORDER BY ((latitude - :lat) * (latitude - :lat) + " +
            "(longitude - :lon) * (longitude - :lon)) ASC LIMIT 1"
    )
    suspend fun nearest(lat: Double, lon: Double): CityEntity?

    @Query("SELECT COUNT(*) FROM cities")
    suspend fun count(): Int
}

@Database(entities = [CityEntity::class], version = 1, exportSchema = false)
abstract class CitiesDatabase : RoomDatabase() {
    abstract fun cityDao(): CityDao
}
