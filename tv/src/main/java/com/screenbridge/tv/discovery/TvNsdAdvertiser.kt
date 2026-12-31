package com.screenbridge.tv.discovery

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import android.os.Build
import android.util.Log
import com.screenbridge.shared.common.ScreenBridgeConstants
import com.screenbridge.shared.models.AdvertisingState
import com.screenbridge.shared.network.DiscoveryUtils
import com.screenbridge.shared.network.LocalNetworkUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Registers the Google TV / Android TV receiver on the local network using Android NSD (mDNS).
 * Compatible with Android 7.0 (API 24) and newer.
 */
class TvNsdAdvertiser(
    context: Context,
    private val servicePort: Int = ScreenBridgeConstants.DEFAULT_SIGNALING_PORT
) {
    private val appContext = context.applicationContext
    private val nsdManager = appContext.getSystemService(Context.NSD_SERVICE) as? NsdManager
    private val wifiManager = appContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
    private val connectivityManager =
        appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager

    private val _advertisingState = MutableStateFlow<AdvertisingState>(AdvertisingState.Idle)
    val advertisingState: StateFlow<AdvertisingState> = _advertisingState.asStateFlow()

    private val lock = Any()
    private var registrationListener: NsdManager.RegistrationListener? = null
    private var multicastLock: WifiManager.MulticastLock? = null
    private var networkCallbackRegistered = false
    private var isStarted = false
    private var activeServiceName: String? = null

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            Log.d(TAG, "Default network available; restarting NSD advertising")
            if (isStarted) {
                restartAdvertising()
            }
        }

        override fun onLost(network: Network) {
            Log.d(TAG, "Default network lost")
            if (isStarted) {
                unregisterCurrentService()
                _advertisingState.value = AdvertisingState.Error("Wi-Fi network disconnected.")
            }
        }
    }

    fun startAdvertising(deviceModel: String = Build.MODEL) {
        synchronized(lock) {
            isStarted = true
            registerNetworkCallbackLocked()
        }
        registerServiceInternal(deviceModel)
    }

    fun restartAdvertising(deviceModel: String = Build.MODEL) {
        unregisterCurrentService()
        registerServiceInternal(deviceModel)
    }

    fun stopAdvertising() {
        synchronized(lock) {
            isStarted = false
            unregisterNetworkCallbackLocked()
        }
        unregisterCurrentService()
        releaseMulticastLock()
        _advertisingState.value = AdvertisingState.Idle
    }

    private fun registerServiceInternal(deviceModel: String) {
        val manager = nsdManager
        if (manager == null) {
            _advertisingState.value = AdvertisingState.Error("NSD service is unavailable on this device.")
            return
        }

        val localIp = LocalNetworkUtils.getLocalIpv4Address()
        if (localIp == null) {
            _advertisingState.value = AdvertisingState.Error("Not connected to a local Wi-Fi network.")
            return
        }

        acquireMulticastLock()
        _advertisingState.value = AdvertisingState.Starting

        val serviceName = DiscoveryUtils.buildServiceName(deviceModel)
        val serviceInfo = NsdServiceInfo().apply {
            this.serviceName = serviceName
            this.serviceType = ScreenBridgeConstants.NSD_SERVICE_TYPE
            this.port = servicePort
            // Set TXT attributes for receiver metadata (API 21+).
            setAttribute("v", ScreenBridgeConstants.PROTOCOL_VERSION.toString())
            setAttribute("model", deviceModel.take(40))
        }

        val listener = object : NsdManager.RegistrationListener {
            override fun onServiceRegistered(registeredInfo: NsdServiceInfo) {
                val resolvedName = registeredInfo.serviceName ?: serviceName
                synchronized(lock) {
                    activeServiceName = resolvedName
                }
                Log.i(TAG, "NSD service registered: $resolvedName ($localIp:$servicePort)")
                _advertisingState.value = AdvertisingState.Active(
                    serviceName = resolvedName,
                    hostAddress = LocalNetworkUtils.getLocalIpv4Address() ?: localIp,
                    port = servicePort
                )
            }

            override fun onRegistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {
                Log.e(TAG, "NSD registration failed with code $errorCode")
                synchronized(lock) {
                    registrationListener = null
                }
                _advertisingState.value = AdvertisingState.Error(
                    "Unable to advertise receiver (NSD error $errorCode)."
                )
            }

            override fun onServiceUnregistered(serviceInfo: NsdServiceInfo) {
                Log.i(TAG, "NSD service unregistered: ${serviceInfo.serviceName}")
                synchronized(lock) {
                    activeServiceName = null
                }
            }

            override fun onUnregistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {
                Log.w(TAG, "NSD unregistration failed with code $errorCode")
            }
        }

        synchronized(lock) {
            registrationListener = listener
        }

        try {
            manager.registerService(serviceInfo, NsdManager.PROTOCOL_DNS_SD, listener)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to call registerService", e)
            synchronized(lock) {
                registrationListener = null
            }
            _advertisingState.value = AdvertisingState.Error(
                e.localizedMessage ?: "Failed to start local TV advertising."
            )
        }
    }

    private fun unregisterCurrentService() {
        val listenerToRemove: NsdManager.RegistrationListener?
        synchronized(lock) {
            listenerToRemove = registrationListener
            registrationListener = null
            activeServiceName = null
        }
        if (listenerToRemove != null) {
            try {
                nsdManager?.unregisterService(listenerToRemove)
            } catch (e: IllegalArgumentException) {
                Log.w(TAG, "Service listener already unregistered", e)
            } catch (e: Exception) {
                Log.w(TAG, "Error unregistering NSD service", e)
            }
        }
    }

    private fun acquireMulticastLock() {
        synchronized(lock) {
            if (multicastLock?.isHeld == true) return
            try {
                val created = wifiManager?.createMulticastLock("ScreenBridgeTvNsdLock")?.apply {
                    setReferenceCounted(false)
                    acquire()
                }
                multicastLock = created
            } catch (e: Exception) {
                Log.w(TAG, "Could not acquire MulticastLock", e)
            }
        }
    }

    private fun releaseMulticastLock() {
        synchronized(lock) {
            try {
                if (multicastLock?.isHeld == true) {
                    multicastLock?.release()
                }
            } catch (e: Exception) {
                Log.w(TAG, "Could not release MulticastLock", e)
            } finally {
                multicastLock = null
            }
        }
    }

    private fun registerNetworkCallbackLocked() {
        if (networkCallbackRegistered) return
        val cm = connectivityManager ?: return
        try {
            // registerDefaultNetworkCallback is available on API 24+ (minSdk = 24).
            cm.registerDefaultNetworkCallback(networkCallback)
            networkCallbackRegistered = true
        } catch (e: Exception) {
            Log.w(TAG, "Could not register network callback", e)
        }
    }

    private fun unregisterNetworkCallbackLocked() {
        if (!networkCallbackRegistered) return
        val cm = connectivityManager ?: return
        try {
            cm.unregisterNetworkCallback(networkCallback)
        } catch (e: Exception) {
            Log.w(TAG, "Could not unregister network callback", e)
        } finally {
            networkCallbackRegistered = false
        }
    }

    companion object {
        private const val TAG = "TvNsdAdvertiser"
    }
}
