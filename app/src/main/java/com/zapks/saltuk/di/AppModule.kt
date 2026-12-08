package com.zapks.saltuk.di

import android.content.Context
import androidx.room.Room
import java.io.File
import android.database.sqlite.SQLiteDatabase
import org.tukaani.xz.XZInputStream
import com.zapks.saltuk.data.CitiesDatabase
import com.zapks.saltuk.data.CityDao
import com.zapks.saltuk.data.UserDao
import com.zapks.saltuk.data.UserDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    /**
     * قاعدة المدن الشاملة (أكثر من مليون مدينة وقرية) مضغوطة gzip في assets
     * ليبقى حجم التطبيق معقولاً، وتُفك إلى التخزين الداخلي عند أول تشغيل،
     * فيعمل البحث بعدها دون اتصال بالكامل. يُعاد الفك عند تغيّر نسخة القاعدة.
     */
    private const val CITIES_DB_VERSION = "2"

    private fun extractCitiesDb(c: Context): File {
        val out = c.getDatabasePath("cities_full.db")
        val marker = File(c.filesDir, "cities_db_version")
        val upToDate = out.exists() && runCatching { marker.readText() }.getOrNull() == CITIES_DB_VERSION
        if (!upToDate) {
            out.parentFile?.mkdirs()
            val tmp = File(out.absolutePath + ".tmp")
            if (tmp.exists()) tmp.delete()
            // الأصل مضغوط بصيغة xz (أصغر بكثير من gzip) وبلا فهارس؛ تُنشأ الفهارس بعد الفك
            c.assets.open("citiesdb.bin").use { ins ->
                XZInputStream(ins.buffered(1 shl 16)).use { xz -> tmp.outputStream().use { xz.copyTo(it, 1 shl 16) } }
            }
            SQLiteDatabase.openDatabase(tmp.absolutePath, null, SQLiteDatabase.OPEN_READWRITE).use { db ->
                db.execSQL("CREATE INDEX IF NOT EXISTS index_cities_name ON cities (name)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_cities_country_code ON cities (country_code)")
            }
            if (out.exists()) out.delete()
            tmp.renameTo(out)
            marker.writeText(CITIES_DB_VERSION)
        }
        return out
    }

    @Provides @Singleton
    fun citiesDb(@ApplicationContext c: Context): CitiesDatabase =
        Room.databaseBuilder(c, CitiesDatabase::class.java, extractCitiesDb(c).absolutePath)
            .build()

    @Provides fun cityDao(db: CitiesDatabase): CityDao = db.cityDao()

    @Provides @Singleton
    fun userDb(@ApplicationContext c: Context): UserDatabase =
        Room.databaseBuilder(c, UserDatabase::class.java, "user.db").build()

    @Provides fun userDao(db: UserDatabase): UserDao = db.userDao()
}
