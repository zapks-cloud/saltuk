package com.zapks.saltuk

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationManager
import androidx.core.location.LocationManagerCompat
import androidx.core.os.CancellationSignal
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.Executors
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

/** تحديد الموقع بواسطة خدمات النظام فقط (بدون خدمات Google ولا إنترنت). */
@Singleton
class LocationHelper @Inject constructor(@ApplicationContext private val ctx: Context) {
    private val executor = Executors.newSingleThreadExecutor()

    @SuppressLint("MissingPermission")
    suspend fun current(): Location? {
        val lm = ctx.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val providers = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER)
            .filter { runCatching { lm.isProviderEnabled(it) }.getOrDefault(false) }
        for (p in providers) {
            val loc = withTimeoutOrNull(12_000) {
                suspendCancellableCoroutine<Location?> { cont ->
                    val signal = CancellationSignal()
                    cont.invokeOnCancellation { signal.cancel() }
                    runCatching {
                        LocationManagerCompat.getCurrentLocation(lm, p, signal, executor) { cont.resume(it) }
                    }.onFailure { cont.resume(null) }
                }
            }
            if (loc != null) return loc
        }
        // آخر موقع معروف كحل أخير
        return runCatching { providers.firstNotNullOfOrNull { lm.getLastKnownLocation(it) } }.getOrNull()
    }
}
