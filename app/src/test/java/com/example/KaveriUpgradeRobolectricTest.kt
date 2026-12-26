package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.agent.CommandRouter
import com.example.data.security.ApiProviderType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class KaveriUpgradeRobolectricTest {

    @Test
    fun `app name and package metadata stay preserved`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Kaveri AI", context.getString(R.string.app_name))
        assertTrue(ApiProviderType.entries.size == 14)
    }

    @Test
    fun `command router returns valid telemetry and handles missing termux honestly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val router = CommandRouter(context)
        val telemetry = router.getTelemetry()
        assertNotNull(telemetry.modelName)
        assertNotNull(telemetry.androidVersion)

        val termuxResult = router.openTermux()
        assertFalse("Termux should not be falsely reported as installed in Robolectric", termuxResult.succeeded)
        assertTrue(termuxResult.detail.contains("Termux"))
    }

    @Test
    fun `command router handles unknown commands by routing to AI`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val router = CommandRouter(context)
        val result = router.routeNaturalCommand("write a poem about monsoon rain")
        assertFalse(result.handledLocally)
    }
}
