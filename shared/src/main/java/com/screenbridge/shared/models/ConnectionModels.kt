package com.screenbridge.shared.models

/**
 * High-level connection lifecycle shared by ScreenBridge Mobile and TV.
 */
enum class ConnectionState(val label: String) {
    WAITING("Waiting"),
    DISCOVERING("Discovering"),
    CONNECTING("Connecting"),
    CONNECTED("Connected"),
    STREAMING("Streaming"),
    DISCONNECTED("Disconnected"),
    ERROR("Error")
}

/**
 * Represents a ScreenBridge TV receiver discovered on the local network or entered manually.
 */
data class ReceiverDevice(
    val id: String,
    val name: String,
    val hostAddress: String,
    val port: Int,
    val isManualEntry: Boolean = false
)
