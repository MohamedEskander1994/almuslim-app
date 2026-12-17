package com.almuslim.app

import android.content.Context
import android.content.Intent
import com.almuslim.app.notify.AdhanStopKeys
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class VolumeStopTest {

    private val context: Context
        get() = androidx.test.core.app.ApplicationProvider.getApplicationContext()

    @Test
    fun volumeKeyCallsStop() {
        var stopped = false
        AdhanStopKeys.register(context) { stopped = true }
        context.sendBroadcast(Intent(AdhanStopKeys.VOLUME_CHANGED_ACTION))
        shadowOf(android.os.Looper.getMainLooper()).idle()
        assertTrue(stopped)
        AdhanStopKeys.unregister()
    }

    @Test
    fun unrelatedBroadcastDoesNotStop() {
        var stopped = false
        AdhanStopKeys.register(context) { stopped = true }
        context.sendBroadcast(Intent(Intent.ACTION_BATTERY_CHANGED))
        shadowOf(android.os.Looper.getMainLooper()).idle()
        assertFalse(stopped)
        AdhanStopKeys.unregister()
    }

    @Test
    fun volumeChangeBeforeRegisterIsIgnored() {
        var stopped = false
        context.sendBroadcast(Intent(AdhanStopKeys.VOLUME_CHANGED_ACTION))
        shadowOf(android.os.Looper.getMainLooper()).idle()
        AdhanStopKeys.register(context) { stopped = true }
        shadowOf(android.os.Looper.getMainLooper()).idle()
        assertFalse(stopped)
        AdhanStopKeys.unregister()
    }

    @Test
    fun afterUnregisterVolumeKeyDoesNothing() {
        var stopped = false
        AdhanStopKeys.register(context) { stopped = true }
        AdhanStopKeys.unregister()
        context.sendBroadcast(Intent(AdhanStopKeys.VOLUME_CHANGED_ACTION))
        shadowOf(android.os.Looper.getMainLooper()).idle()
        assertFalse(stopped)
    }
}
