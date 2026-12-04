package com.zapks.saltuk.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** مدينة من قاعدة GeoNames المرفقة مع التطبيق (للقراءة فقط). */
@Entity(
    tableName = "cities",
    indices = [Index(value = ["name"]), Index(value = ["country_code"])]
)
data class CityEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    @ColumnInfo(name = "name_ar") val nameAr: String?,
    @ColumnInfo(name = "alt_ar") val altAr: String?,
    @ColumnInfo(name = "country_code") val countryCode: String,
    val latitude: Double,
    val longitude: Double,
    val timezone: String,
    val population: Int
)
