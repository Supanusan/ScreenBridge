package com.screenbridge.shared.network

import com.screenbridge.shared.common.ScreenBridgeConstants
import com.screenbridge.shared.models.ReceiverDevice
import java.net.Inet4Address
import java.net.InetAddress

sealed class ManualEndpointResult {
    data class Success(val device: ReceiverDevice) : ManualEndpointResult()
    data class Invalid(val errorMessage: String) : ManualEndpointResult()
}

/**
 * Pure Kotlin helper logic for NSD/mDNS discovery and manual IP fallback.
 * All functions are safe on Android API 24+ and fully unit-testable on the JVM.
 */
object DiscoveryUtils {

    private const val MAX_NSD_NAME_BYTES = 63

    /**
     * Normalizes an NSD service type by trimming whitespace and trailing dots for comparison.
     */
    fun normalizeServiceType(serviceType: String): String {
        return serviceType.trim().trimEnd('.')
    }

    /**
     * Returns true if [candidateType] matches [expectedType] ignoring trailing dots and case.
     */
    fun isMatchingServiceType(
        candidateType: String,
        expectedType: String = ScreenBridgeConstants.NSD_SERVICE_TYPE
    ): Boolean {
        return normalizeServiceType(candidateType)
            .equals(normalizeServiceType(expectedType), ignoreCase = true)
    }

    /**
     * Builds a sanitized, length-bounded NSD service name suitable for mDNS advertising.
     */
    fun buildServiceName(
        deviceModel: String,
        prefix: String = ScreenBridgeConstants.APP_NAME
    ): String {
        val sanitizedModel = deviceModel
            .trim()
            .replace(Regex("[^A-Za-z0-9\\s-]"), "")
            .replace(Regex("\\s+"), " ")
            .ifBlank { "TV" }

        val full = "$prefix-$sanitizedModel"
        val bytes = full.toByteArray(Charsets.UTF_8)
        if (bytes.size <= MAX_NSD_NAME_BYTES) {
            return full
        }

        // Safely truncate without breaking UTF-8 characters.
        var result = full
        while (result.toByteArray(Charsets.UTF_8).size > MAX_NSD_NAME_BYTES && result.isNotEmpty()) {
            result = result.dropLast(1)
        }
        return result.trimEnd('-', ' ')
    }

    /**
     * Selects the preferred IPv4 address from resolved [InetAddress] candidates.
     */
    fun selectPreferredIpv4(addresses: List<InetAddress>): String? {
        val ipv4 = addresses.filterIsInstance<Inet4Address>()
        return ipv4.firstOrNull { !it.isLoopbackAddress && it.isSiteLocalAddress }?.hostAddress
            ?: ipv4.firstOrNull { !it.isLoopbackAddress }?.hostAddress
    }

    /**
     * Validates a manual IPv4 address and optional port string.
     */
    fun validateManualEndpoint(
        ipInput: String,
        portInput: String = ScreenBridgeConstants.DEFAULT_SIGNALING_PORT.toString(),
        displayName: String? = null
    ): ManualEndpointResult {
        val ip = ipInput.trim()
        if (ip.isEmpty()) {
            return ManualEndpointResult.Invalid("Please enter the TV's IPv4 address.")
        }

        if (!isValidIpv4(ip)) {
            return ManualEndpointResult.Invalid("Invalid IPv4 address (example: 192.168.1.42).")
        }

        val trimmedPort = portInput.trim()
        val port = if (trimmedPort.isEmpty()) {
            ScreenBridgeConstants.DEFAULT_SIGNALING_PORT
        } else {
            val parsed = trimmedPort.toIntOrNull()
            if (parsed == null || parsed !in 1..65535) {
                return ManualEndpointResult.Invalid("Port must be a number between 1 and 65535.")
            }
            parsed
        }

        val name = displayName?.trim().takeUnless { it.isNullOrEmpty() } ?: "TV ($ip)"
        val device = ReceiverDevice(
            id = "manual:$ip:$port",
            name = name,
            hostAddress = ip,
            port = port,
            isManualEntry = true
        )
        return ManualEndpointResult.Success(device)
    }

    fun isValidIpv4(ip: String): Boolean {
        val parts = ip.split('.')
        if (parts.size != 4) return false
        return parts.all { part ->
            if (part.isEmpty() || part.length > 3) return false
            if (!part.all { it.isDigit() }) return false
            if (part.length > 1 && part.startsWith('0')) return false
            val value = part.toIntOrNull() ?: return false
            value in 0..255
        }
    }
}
