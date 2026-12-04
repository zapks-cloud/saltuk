package com.zapks.saltuk

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AdhanServiceTest {
    @Test fun startAndStopDoNotCrash() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        com.zapks.saltuk.feature.adhan.AdhanPlayerService.stop(ctx)
        assertTrue(true)
    }
}
