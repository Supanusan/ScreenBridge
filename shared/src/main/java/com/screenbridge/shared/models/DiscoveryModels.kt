package com.screenbridge.shared.models

/**
 * Clear UI state for local TV device discovery.
 */
sealed class DiscoveryState(val label: String) {
    data object Searching : DiscoveryState("Searching")
    data class DevicesFound(val count: Int) : DiscoveryState("Devices Found")
    data object NoDevicesFound : DiscoveryState("No Devices Found")
    data class Error(val message: String) : DiscoveryState("Error")
}

/**
 * Advertising state for the TV-side NSD/mDNS receiver registration.
 */
sealed class AdvertisingState(val label: String) {
    data object Idle : AdvertisingState("Idle")
    data object Starting : AdvertisingState("Starting")
    data class Active(
        val serviceName: String,
        val hostAddress: String?,
        val port: Int
    ) : AdvertisingState("Advertising")
    data class Error(val message: String) : AdvertisingState("Error")
}
