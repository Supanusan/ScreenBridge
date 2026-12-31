package com.screenbridge.mobile.ui

import android.app.Application
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.screenbridge.mobile.discovery.MobileNsdDiscoveryManager
import com.screenbridge.shared.common.ScreenBridgeConstants
import com.screenbridge.shared.models.ConnectionState
import com.screenbridge.shared.models.DiscoveryState
import com.screenbridge.shared.models.ReceiverDevice
import com.screenbridge.shared.network.DiscoveryUtils
import com.screenbridge.shared.network.LocalNetworkUtils
import com.screenbridge.shared.network.ManualEndpointResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MobileUiState(
    val connectionState: ConnectionState = ConnectionState.DISCOVERING,
    val discoveryState: DiscoveryState = DiscoveryState.Searching,
    val discoveredDevices: List<ReceiverDevice> = emptyList(),
    val selectedDevice: ReceiverDevice? = null,
    val manualIpInput: String = "",
    val manualPortInput: String = ScreenBridgeConstants.DEFAULT_SIGNALING_PORT.toString(),
    val manualInputError: String? = null,
    val localIpAddress: String? = null,
    val androidVersionLabel: String = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
    val isMirroring: Boolean = false,
    val statusMessage: String = "Searching local Wi-Fi for ScreenBridge TV receivers..."
)

class MobileViewModel(application: Application) : AndroidViewModel(application) {
    private val discoveryManager = MobileNsdDiscoveryManager(application)

    private val _uiState = MutableStateFlow(
        MobileUiState(
            localIpAddress = LocalNetworkUtils.getLocalIpv4Address()
        )
    )
    val uiState: StateFlow<MobileUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            discoveryManager.snapshot.collect { snapshot ->
                _uiState.update { current ->
                    val stillAvailable = current.selectedDevice?.let { selected ->
                        selected.isManualEntry || snapshot.devices.any { it.id == selected.id }
                    } ?: false

                    val nextSelected = if (stillAvailable) current.selectedDevice else null

                    val nextMessage = when (val state = snapshot.discoveryState) {
                        DiscoveryState.Searching -> "Searching local Wi-Fi for ScreenBridge TV receivers..."
                        is DiscoveryState.DevicesFound -> {
                            if (nextSelected != null) {
                                "Selected ${nextSelected.name} (${nextSelected.hostAddress}:${nextSelected.port}). Signaling starts in Phase 3."
                            } else {
                                "Found ${state.count} receiver(s). Select a TV to prepare connection."
                            }
                        }
                        DiscoveryState.NoDevicesFound -> {
                            if (nextSelected != null && nextSelected.isManualEntry) {
                                "Manual TV set to ${nextSelected.hostAddress}:${nextSelected.port}. Signaling starts in Phase 3."
                            } else {
                                "No TV receivers found. Ensure ScreenBridge TV is open on the same Wi-Fi or enter its IP manually."
                            }
                        }
                        is DiscoveryState.Error -> state.message
                    }

                    current.copy(
                        discoveryState = snapshot.discoveryState,
                        discoveredDevices = snapshot.devices,
                        selectedDevice = nextSelected,
                        connectionState = when (snapshot.discoveryState) {
                            DiscoveryState.Searching -> ConnectionState.DISCOVERING
                            is DiscoveryState.DevicesFound -> ConnectionState.WAITING
                            DiscoveryState.NoDevicesFound -> ConnectionState.WAITING
                            is DiscoveryState.Error -> ConnectionState.ERROR
                        },
                        localIpAddress = LocalNetworkUtils.getLocalIpv4Address(),
                        statusMessage = nextMessage
                    )
                }
            }
        }
        discoveryManager.startDiscovery()
    }

    fun refreshDiscovery() {
        _uiState.update {
            it.copy(localIpAddress = LocalNetworkUtils.getLocalIpv4Address())
        }
        discoveryManager.refreshDiscovery()
    }

    fun selectDevice(device: ReceiverDevice) {
        _uiState.update {
            it.copy(
                selectedDevice = device,
                manualInputError = null,
                statusMessage = "Selected ${device.name} (${device.hostAddress}:${device.port}). WebSocket signaling arrives in Phase 3."
            )
        }
    }

    fun updateManualIp(value: String) {
        _uiState.update { it.copy(manualIpInput = value, manualInputError = null) }
    }

    fun updateManualPort(value: String) {
        _uiState.update { it.copy(manualPortInput = value, manualInputError = null) }
    }

    fun submitManualEndpoint() {
        val current = _uiState.value
        when (val result = DiscoveryUtils.validateManualEndpoint(current.manualIpInput, current.manualPortInput)) {
            is ManualEndpointResult.Success -> {
                _uiState.update {
                    it.copy(
                        selectedDevice = result.device,
                        manualInputError = null,
                        statusMessage = "Manual TV set to ${result.device.hostAddress}:${result.device.port}. WebSocket signaling arrives in Phase 3."
                    )
                }
            }
            is ManualEndpointResult.Invalid -> {
                _uiState.update {
                    it.copy(manualInputError = result.errorMessage)
                }
            }
        }
    }

    override fun onCleared() {
        discoveryManager.release()
        super.onCleared()
    }
}
