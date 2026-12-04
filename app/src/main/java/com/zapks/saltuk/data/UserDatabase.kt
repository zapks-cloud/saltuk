package com.zapks.saltuk.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.ColumnInfo
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.OnConflictStrategy
import androidx.room.Insert
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

/** إعداد واحد على شكل مفتاح وقيمة. */
@Entity(tableName = "prefs")
data class PrefEntity(@PrimaryKey val key: String, val value: String)

/** المدينة المحفوظة للمستخدم (صف واحد دائماً). */
@Entity(tableName = "saved_city")
data class SavedCity(
    @PrimaryKey val id: Int = 1,
    val name: String,
    @ColumnInfo(name = "name_ar") val nameAr: String?,
    @ColumnInfo(name = "country_code") val countryCode: String,
    val latitude: Double,
    val longitude: Double,
    val timezone: String
)

@Dao
interface UserDao {
    @Query("SELECT * FROM prefs")
    fun observePrefs(): Flow<List<PrefEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putPref(pref: PrefEntity)

    @Query("SELECT * FROM saved_city WHERE id = 1")
    fun observeCity(): Flow<SavedCity?>

    @Query("SELECT * FROM saved_city WHERE id = 1")
    suspend fun getCity(): SavedCity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putCity(city: SavedCity)
}

@Database(entities = [PrefEntity::class, SavedCity::class], version = 1, exportSchema = false)
abstract class UserDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
}
