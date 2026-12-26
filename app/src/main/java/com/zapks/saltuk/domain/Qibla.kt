package com.zapks.saltuk.domain

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/**
 * اتجاه القبلة: زاوية الدائرة العظمى من موقع المستخدم إلى الكعبة،
 * تُحسب محلياً بلا شبكة ولا أي إذن إضافي.
 */
object Qibla {
    /** إحداثيات الكعبة المشرفة. */
    const val KAABA_LAT = 21.4225
    const val KAABA_LON = 39.8262

    /** اتجاه القبلة الحقيقي (من الشمال الحقيقي) بالدرجات، 0 إلى 360. */
    fun bearing(latitude: Double, longitude: Double): Double {
        val phi1 = Math.toRadians(latitude)
        val phi2 = Math.toRadians(KAABA_LAT)
        val deltaLambda = Math.toRadians(KAABA_LON - longitude)
        val y = sin(deltaLambda) * cos(phi2)
        val x = cos(phi1) * sin(phi2) - sin(phi1) * cos(phi2) * cos(deltaLambda)
        return (Math.toDegrees(atan2(y, x)) + 360.0) % 360.0
    }

    /**
     * الاتجاه المغناطيسي الذي يشير إليه الهاتف: نطرح الانحراف المغناطيسي
     * (المقدار الذي يميل فيه الشمال المغناطيسي عن الحقيقي) من اتجاه القبلة الحقيقي.
     */
    fun magneticBearing(trueBearing: Double, declination: Double): Double =
        (trueBearing - declination + 360.0) % 360.0

    /** أقل فرق زاوي بين اتجاهين، 0 إلى 180. */
    fun angleDelta(a: Double, b: Double): Double {
        val d = Math.abs((a - b) % 360.0)
        return if (d > 180.0) 360.0 - d else d
    }
}
