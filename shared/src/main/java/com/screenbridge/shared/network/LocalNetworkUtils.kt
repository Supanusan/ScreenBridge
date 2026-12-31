package com.screenbridge.shared.network

import java.net.Inet4Address
import java.net.NetworkInterface

/**
 * Network helper utilities compatible with Android 7.0 (API 24) and newer.
 */
object LocalNetworkUtils {

    /**
     * Returns the device's first non-loopback site-local IPv4 address, or null if unavailable.
     */
    fun getLocalIpv4Address(): String? {
        return try {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return null
            for (networkInterface in interfaces) {
                if (!networkInterface.isUp || networkInterface.isLoopback) continue
                val addresses = networkInterface.inetAddresses
                for (address in addresses) {
                    if (!address.isLoopbackAddress && address is Inet4Address && address.isSiteLocalAddress) {
                        return address.hostAddress
                    }
                }
            }
            null
        } catch (_: Exception) {
            null
        }
    }
}
