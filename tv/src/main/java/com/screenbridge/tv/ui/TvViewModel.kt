package com.screenbridge.tv.ui

import android.app.Application
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.screenbridge.shared.common.ScreenBridgeConstants
import com.screenbridge.shared.models.AdvertisingState
import com.screenbridge.shared.models.ConnectionState
import com.screenbridge.shared.network.LocalNetworkUtils
import com.screenbridge.tv.discovery.TvNsdAdvertiser
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TvUiState(
    val receiverState: ConnectionState = ConnectionState.WAITING,
    val advertisingState: AdvertisingState = AdvertisingState.Idle,
    val deviceName: String = "${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${Build.MODEL}",
    val localIpAddress: String? = null,
    val port: Int = ScreenBridgeConstants.DEFAULT_SIGNALING_PORT,
    val connectedPhoneName: String? = null,
    val androidVersionLabel: String = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"
)

class TvViewModel(application: Application) : AndroidViewModel(application) {
    private val advertiser = TvNsdAdvertiser(
        context = application,
        servicePort = ScreenBridgeConstants.DEFAULT_SIGNALING_PORT
    )

    private val _uiState = MutableStateFlow(
        TvUiState(
            localIpAddress = LocalNetworkUtils.getLocalIpv4Address()
        )
    )
    val uiState: StateFlow<TvUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            advertiser.advertisingState.collect { state ->
                val updatedIp = when (state) {
                    is AdvertisingState.Active -> state.hostAddress ?: LocalNetworkUtils.getLocalIpv4Address()
                    else -> LocalNetworkUtils.getLocalIpv4Address()
                }
                _uiState.update {
                    it.copy(
                        advertisingState = state,
                        localIpAddress = updatedIp
                    )
                }
            }
        }
        advertiser.startAdvertising(Build.MODEL)
    }

    fun refreshNetworkInfo() {
        _uiState.update {
            it.copy(localIpAddress = LocalNetworkUtils.getLocalIpv4Address())
        }
        advertiser.restartAdvertising(Build.MODEL)
    }

    override fun onCleared() {
        advertiser.stopAdvertising()
        super.onCleared()
    }
}
