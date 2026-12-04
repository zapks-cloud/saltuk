package com.zapks.saltuk.di

import android.content.Context
import androidx.room.Room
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
    /** تُنسخ قاعدة المدن من assets/cities.db عند أول تشغيل. */
    @Provides @Singleton
    fun citiesDb(@ApplicationContext c: Context): CitiesDatabase =
        Room.databaseBuilder(c, CitiesDatabase::class.java, "cities_room.db")
            .createFromAsset("cities.db")
            .build()

    @Provides fun cityDao(db: CitiesDatabase): CityDao = db.cityDao()

    @Provides @Singleton
    fun userDb(@ApplicationContext c: Context): UserDatabase =
        Room.databaseBuilder(c, UserDatabase::class.java, "user.db").build()

    @Provides fun userDao(db: UserDatabase): UserDao = db.userDao()
}
