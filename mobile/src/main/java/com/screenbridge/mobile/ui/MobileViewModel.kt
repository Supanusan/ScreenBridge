package com.screenbridge.mobile.ui

import android.os.Build
import androidx.lifecycle.ViewModel
import com.screenbridge.shared.models.ConnectionState
import com.screenbridge.shared.models.ReceiverDevice
import com.screenbridge.shared.network.LocalNetworkUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class MobileUiState(
    val connectionState: ConnectionState = ConnectionState.WAITING,
    val discoveredDevices: List<ReceiverDevice> = emptyList(),
    val localIpAddress: String? = null,
    val androidVersionLabel: String = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
    val isMirroring: Boolean = false,
    val statusMessage: String = "Phase 1 setup complete. TV discovery will be enabled in Phase 2."
)

class MobileViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(
        MobileUiState(
            localIpAddress = LocalNetworkUtils.getLocalIpv4Address()
        )
    )
    val uiState: StateFlow<MobileUiState> = _uiState.asStateFlow()

    fun refreshNetworkInfo() {
        _uiState.value = _uiState.value.copy(
            localIpAddress = LocalNetworkUtils.getLocalIpv4Address()
        )
    }
}
