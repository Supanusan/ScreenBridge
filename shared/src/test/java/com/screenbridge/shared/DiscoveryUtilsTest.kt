package com.screenbridge.shared

import com.screenbridge.shared.common.ScreenBridgeConstants
import com.screenbridge.shared.models.DiscoveryState
import com.screenbridge.shared.network.DiscoveryUtils
import com.screenbridge.shared.network.ManualEndpointResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.InetAddress

class DiscoveryUtilsTest {

    @Test
    fun `normalizeServiceType trims whitespace and trailing dots`() {
        assertEquals("_screenbridge._tcp", DiscoveryUtils.normalizeServiceType(" _screenbridge._tcp. "))
        assertEquals("_screenbridge._tcp", DiscoveryUtils.normalizeServiceType("_screenbridge._tcp"))
    }

    @Test
    fun `isMatchingServiceType ignores trailing dot and case`() {
        assertTrue(DiscoveryUtils.isMatchingServiceType("_screenbridge._tcp"))
        assertTrue(DiscoveryUtils.isMatchingServiceType("_SCREENBRIDGE._TCP."))
        assertFalse(DiscoveryUtils.isMatchingServiceType("_http._tcp."))
    }

    @Test
    fun `buildServiceName sanitizes and bounds length to 63 bytes`() {
        assertEquals("ScreenBridge-Singer Google TV", DiscoveryUtils.buildServiceName("Singer Google TV"))
        assertEquals("ScreenBridge-TV", DiscoveryUtils.buildServiceName("   "))

        val longName = DiscoveryUtils.buildServiceName("A".repeat(100))
        assertTrue(longName.toByteArray(Charsets.UTF_8).size <= 63)
    }

    @Test
    fun `selectPreferredIpv4 prefers site-local non-loopback IPv4`() {
        val addresses = listOf(
            InetAddress.getByName("127.0.0.1"),
            InetAddress.getByName("fe80::1"),
            InetAddress.getByName("192.168.1.55"),
            InetAddress.getByName("8.8.8.8")
        )
        assertEquals("192.168.1.55", DiscoveryUtils.selectPreferredIpv4(addresses))
    }

    @Test
    fun `selectPreferredIpv4 returns null when only loopback exists`() {
        val addresses = listOf(InetAddress.getByName("127.0.0.1"))
        assertNull(DiscoveryUtils.selectPreferredIpv4(addresses))
    }

    @Test
    fun `validateManualEndpoint accepts valid IPv4 and default port`() {
        val result = DiscoveryUtils.validateManualEndpoint("192.168.0.105", "")
        assertTrue(result is ManualEndpointResult.Success)
        val device = (result as ManualEndpointResult.Success).device
        assertEquals("192.168.0.105", device.hostAddress)
        assertEquals(ScreenBridgeConstants.DEFAULT_SIGNALING_PORT, device.port)
        assertTrue(device.isManualEntry)
    }

    @Test
    fun `validateManualEndpoint accepts valid custom port`() {
        val result = DiscoveryUtils.validateManualEndpoint("10.0.0.12", "9000", "Living Room")
        assertTrue(result is ManualEndpointResult.Success)
        val device = (result as ManualEndpointResult.Success).device
        assertEquals("Living Room", device.name)
        assertEquals(9000, device.port)
    }

    @Test
    fun `validateManualEndpoint rejects invalid inputs`() {
        assertTrue(DiscoveryUtils.validateManualEndpoint("", "8765") is ManualEndpointResult.Invalid)
        assertTrue(DiscoveryUtils.validateManualEndpoint("999.1.1.1", "8765") is ManualEndpointResult.Invalid)
        assertTrue(DiscoveryUtils.validateManualEndpoint("192.168.01.1", "8765") is ManualEndpointResult.Invalid)
        assertTrue(DiscoveryUtils.validateManualEndpoint("192.168.1.10", "0") is ManualEndpointResult.Invalid)
        assertTrue(DiscoveryUtils.validateManualEndpoint("192.168.1.10", "70000") is ManualEndpointResult.Invalid)
        assertTrue(DiscoveryUtils.validateManualEndpoint("192.168.1.10", "abc") is ManualEndpointResult.Invalid)
    }

    @Test
    fun `discovery state labels match UI specification`() {
        assertEquals("Searching", DiscoveryState.Searching.label)
        assertEquals("Devices Found", DiscoveryState.DevicesFound(2).label)
        assertEquals("No Devices Found", DiscoveryState.NoDevicesFound.label)
        assertEquals("Error", DiscoveryState.Error("boom").label)
    }
}
