package com.screenbridge.shared

import com.screenbridge.shared.common.ScreenBridgeConstants
import com.screenbridge.shared.models.ConnectionState
import com.screenbridge.shared.models.ReceiverDevice
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SharedModelsTest {

    @Test
    fun `constants match protocol specification`() {
        assertEquals("ScreenBridge", ScreenBridgeConstants.APP_NAME)
        assertEquals("_screenbridge._tcp.", ScreenBridgeConstants.NSD_SERVICE_TYPE)
        assertTrue(ScreenBridgeConstants.DEFAULT_SIGNALING_PORT in 1024..65535)
    }

    @Test
    fun `connection state labels are readable`() {
        assertEquals("Waiting", ConnectionState.WAITING.label)
        assertEquals("Connecting", ConnectionState.CONNECTING.label)
        assertEquals("Connected", ConnectionState.CONNECTED.label)
        assertEquals("Disconnected", ConnectionState.DISCONNECTED.label)
    }

    @Test
    fun `receiver device defaults to discovered entry`() {
        val device = ReceiverDevice(
            id = "tv-1",
            name = "Living Room TV",
            hostAddress = "192.168.1.42",
            port = ScreenBridgeConstants.DEFAULT_SIGNALING_PORT
        )
        assertFalse(device.isManualEntry)
    }
}
