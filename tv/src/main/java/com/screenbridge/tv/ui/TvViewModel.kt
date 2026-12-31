package com.screenbridge.tv.ui

import android.os.Build
import androidx.lifecycle.ViewModel
import com.screenbridge.shared.models.ConnectionState
import com.screenbridge.shared.network.LocalNetworkUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class TvUiState(
    val receiverState: ConnectionState = ConnectionState.WAITING,
    val deviceName: String = "${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${Build.MODEL}",
    val localIpAddress: String? = null,
    val connectedPhoneName: String? = null,
    val androidVersionLabel: String = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"
)

class TvViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(
        TvUiState(
            localIpAddress = LocalNetworkUtils.getLocalIpv4Address()
        )
    )
    val uiState: StateFlow<TvUiState> = _uiState.asStateFlow()

    fun refreshNetworkInfo() {
        _uiState.value = _uiState.value.copy(
            localIpAddress = LocalNetworkUtils.getLocalIpv4Address()
        )
    }
}
