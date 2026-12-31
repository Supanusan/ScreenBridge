package com.screenbridge.mobile.discovery

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import android.os.Build
import android.util.Log
import com.screenbridge.shared.common.ScreenBridgeConstants
import com.screenbridge.shared.models.DiscoveryState
import com.screenbridge.shared.models.ReceiverDevice
import com.screenbridge.shared.network.DiscoveryUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.ArrayDeque
import java.util.concurrent.Executors

data class MobileDiscoverySnapshot(
    val discoveryState: DiscoveryState = DiscoveryState.Searching,
    val devices: List<ReceiverDevice> = emptyList()
)

/**
 * Discovers ScreenBridge TV receivers on the local Wi-Fi network using Android NSD (mDNS).
 *
 * API compatibility:
 * - API 34+ (Android 14+): uses registerServiceInfoCallback for live resolution updates.
 * - API 24–33 (Android 7.0–13): uses a serialized resolveService queue to prevent
 *   FAILURE_ALREADY_ACTIVE errors when multiple services are found simultaneously.
 */
class MobileNsdDiscoveryManager(
    context: Context,
    private val serviceType: String = ScreenBridgeConstants.NSD_SERVICE_TYPE
) {
    private val appContext = context.applicationContext
    private val nsdManager = appContext.getSystemService(Context.NSD_SERVICE) as? NsdManager
    private val wifiManager = appContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
    private val connectivityManager =
        appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val callbackExecutor = Executors.newSingleThreadExecutor()
    private val lock = Any()

    private val _snapshot = MutableStateFlow(MobileDiscoverySnapshot())
    val snapshot: StateFlow<MobileDiscoverySnapshot> = _snapshot.asStateFlow()

    private val discoveredDevices = LinkedHashMap<String, ReceiverDevice>()
    private val pendingResolutions = ArrayDeque<NsdServiceInfo>()
    private val activeInfoCallbacks = LinkedHashMap<String, NsdManager.ServiceInfoCallback>()

    private var isStarted = false
    private var isResolving = false
    private var discoveryListener: NsdManager.DiscoveryListener? = null
    private var multicastLock: WifiManager.MulticastLock? = null
    private var networkCallbackRegistered = false
    private var searchTimeoutJob: Job? = null

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            Log.d(TAG, "Default network available; refreshing discovery")
            if (isStarted) {
                refreshDiscovery()
            }
        }

        override fun onLost(network: Network) {
            Log.d(TAG, "Default network lost")
            if (isStarted) {
                stopDiscoveryInternal(clearDevices = true)
                _snapshot.value = MobileDiscoverySnapshot(
                    discoveryState = DiscoveryState.Error("Wi-Fi network disconnected."),
                    devices = emptyList()
                )
            }
        }
    }

    fun startDiscovery() {
        synchronized(lock) {
            isStarted = true
            registerNetworkCallbackLocked()
        }
        beginDiscoverySession(clearDevices = false)
    }

    fun refreshDiscovery() {
        synchronized(lock) {
            isStarted = true
            registerNetworkCallbackLocked()
        }
        stopDiscoveryInternal(clearDevices = true)
        beginDiscoverySession(clearDevices = true)
    }

    fun stopDiscovery() {
        synchronized(lock) {
            isStarted = false
            unregisterNetworkCallbackLocked()
        }
        stopDiscoveryInternal(clearDevices = false)
        releaseMulticastLock()
    }

    fun release() {
        stopDiscovery()
        scope.cancel()
        callbackExecutor.shutdownNow()
    }

    private fun beginDiscoverySession(clearDevices: Boolean) {
        val manager = nsdManager
        if (manager == null) {
            _snapshot.value = MobileDiscoverySnapshot(
                discoveryState = DiscoveryState.Error("NSD discovery service is unavailable."),
                devices = emptyList()
            )
            return
        }

        synchronized(lock) {
            if (discoveryListener != null) {
                return
            }
            if (clearDevices) {
                discoveredDevices.clear()
            }
        }

        acquireMulticastLock()
        _snapshot.value = MobileDiscoverySnapshot(
            discoveryState = DiscoveryState.Searching,
            devices = currentDeviceList()
        )
        startNoDevicesTimeout()

        val listener = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(regType: String) {
                Log.i(TAG, "NSD discovery started for $regType")
            }

            override fun onServiceFound(serviceInfo: NsdServiceInfo) {
                if (!DiscoveryUtils.isMatchingServiceType(serviceInfo.serviceType, serviceType)) {
                    return
                }
                Log.d(TAG, "Found ScreenBridge service: ${serviceInfo.serviceName}")
                resolveServiceCompat(serviceInfo)
            }

            override fun onServiceLost(serviceInfo: NsdServiceInfo) {
                val name = serviceInfo.serviceName ?: return
                Log.i(TAG, "Lost ScreenBridge service: $name")
                unregisterServiceInfoCallbackCompat(name)
                removeDeviceByName(name)
            }

            override fun onDiscoveryStopped(serviceType: String) {
                Log.i(TAG, "NSD discovery stopped for $serviceType")
            }

            override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
                Log.e(TAG, "Start discovery failed with code $errorCode")
                synchronized(lock) {
                    discoveryListener = null
                }
                searchTimeoutJob?.cancel()
                _snapshot.value = MobileDiscoverySnapshot(
                    discoveryState = DiscoveryState.Error("Unable to start TV discovery (error $errorCode)."),
                    devices = currentDeviceList()
                )
            }

            override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {
                Log.w(TAG, "Stop discovery failed with code $errorCode")
            }
        }

        synchronized(lock) {
            discoveryListener = listener
        }

        try {
            manager.discoverServices(serviceType, NsdManager.PROTOCOL_DNS_SD, listener)
        } catch (e: Exception) {
            Log.e(TAG, "Exception starting discoverServices", e)
            synchronized(lock) {
                discoveryListener = null
            }
            searchTimeoutJob?.cancel()
            _snapshot.value = MobileDiscoverySnapshot(
                discoveryState = DiscoveryState.Error(
                    e.localizedMessage ?: "Failed to start local TV discovery."
                ),
                devices = currentDeviceList()
            )
        }
    }

    private fun stopDiscoveryInternal(clearDevices: Boolean) {
        searchTimeoutJob?.cancel()
        searchTimeoutJob = null

        val listenerToStop: NsdManager.DiscoveryListener?
        val callbacksToRemove: List<NsdManager.ServiceInfoCallback>
        synchronized(lock) {
            listenerToStop = discoveryListener
            discoveryListener = null
            pendingResolutions.clear()
            isResolving = false
            callbacksToRemove = activeInfoCallbacks.values.toList()
            activeInfoCallbacks.clear()
            if (clearDevices) {
                discoveredDevices.clear()
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            callbacksToRemove.forEach { callback ->
                try {
                    nsdManager?.unregisterServiceInfoCallback(callback)
                } catch (e: Exception) {
                    Log.w(TAG, "Error unregistering ServiceInfoCallback", e)
                }
            }
        }

        if (listenerToStop != null) {
            try {
                nsdManager?.stopServiceDiscovery(listenerToStop)
            } catch (e: IllegalArgumentException) {
                Log.w(TAG, "Discovery listener already stopped", e)
            } catch (e: Exception) {
                Log.w(TAG, "Error stopping discovery", e)
            }
        }
    }

    private fun resolveServiceCompat(serviceInfo: NsdServiceInfo) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            registerServiceInfoCallbackApi34(serviceInfo)
        } else {
            enqueueLegacyResolve(serviceInfo)
        }
    }

    private fun registerServiceInfoCallbackApi34(serviceInfo: NsdServiceInfo) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return
        val manager = nsdManager ?: return
        val serviceName = serviceInfo.serviceName ?: return

        synchronized(lock) {
            if (activeInfoCallbacks.containsKey(serviceName)) return
        }

        val callback = object : NsdManager.ServiceInfoCallback {
            override fun onServiceInfoCallbackRegistrationFailed(errorCode: Int) {
                Log.w(TAG, "ServiceInfoCallback registration failed for $serviceName (code $errorCode)")
                synchronized(lock) {
                    activeInfoCallbacks.remove(serviceName)
                }
            }

            override fun onServiceUpdated(updatedInfo: NsdServiceInfo) {
                val host = DiscoveryUtils.selectPreferredIpv4(updatedInfo.hostAddresses)
                if (host != null) {
                    upsertDevice(
                        ReceiverDevice(
                            id = updatedInfo.serviceName ?: serviceName,
                            name = updatedInfo.serviceName ?: serviceName,
                            hostAddress = host,
                            port = updatedInfo.port
                        )
                    )
                }
            }

            override fun onServiceLost() {
                Log.i(TAG, "Service lost via callback: $serviceName")
                unregisterServiceInfoCallbackCompat(serviceName)
                removeDeviceByName(serviceName)
            }

            override fun onServiceInfoCallbackUnregistered() {
                synchronized(lock) {
                    activeInfoCallbacks.remove(serviceName)
                }
            }
        }

        synchronized(lock) {
            activeInfoCallbacks[serviceName] = callback
        }

        try {
            manager.registerServiceInfoCallback(serviceInfo, callbackExecutor, callback)
        } catch (e: Exception) {
            Log.w(TAG, "Failed to register ServiceInfoCallback for $serviceName", e)
            synchronized(lock) {
                activeInfoCallbacks.remove(serviceName)
            }
        }
    }

    private fun unregisterServiceInfoCallbackCompat(serviceName: String) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return
        val callback: NsdManager.ServiceInfoCallback?
        synchronized(lock) {
            callback = activeInfoCallbacks.remove(serviceName)
        }
        if (callback != null) {
            try {
                nsdManager?.unregisterServiceInfoCallback(callback)
            } catch (e: Exception) {
                Log.w(TAG, "Failed to unregister ServiceInfoCallback for $serviceName", e)
            }
        }
    }

    private fun enqueueLegacyResolve(serviceInfo: NsdServiceInfo) {
        synchronized(lock) {
            val alreadyQueued = pendingResolutions.any { it.serviceName == serviceInfo.serviceName }
            if (!alreadyQueued) {
                pendingResolutions.addLast(serviceInfo)
            }
            if (!isResolving) {
                processNextLegacyResolveLocked()
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun processNextLegacyResolveLocked() {
        val manager = nsdManager
        val next = pendingResolutions.pollFirst()
        if (manager == null || next == null) {
            isResolving = false
            return
        }
        isResolving = true

        try {
            manager.resolveService(
                next,
                object : NsdManager.ResolveListener {
                    override fun onResolveFailed(failedInfo: NsdServiceInfo, errorCode: Int) {
                        Log.w(TAG, "Resolve failed for ${failedInfo.serviceName} (code $errorCode)")
                        synchronized(lock) {
                            processNextLegacyResolveLocked()
                        }
                    }

                    override fun onServiceResolved(resolvedInfo: NsdServiceInfo) {
                        val hostAddress = resolvedInfo.host?.hostAddress
                        val name = resolvedInfo.serviceName
                        if (!name.isNullOrBlank() && !hostAddress.isNullOrBlank()) {
                            upsertDevice(
                                ReceiverDevice(
                                    id = name,
                                    name = name,
                                    hostAddress = hostAddress,
                                    port = resolvedInfo.port
                                )
                            )
                        }
                        synchronized(lock) {
                            processNextLegacyResolveLocked()
                        }
                    }
                }
            )
        } catch (e: Exception) {
            Log.w(TAG, "Exception calling resolveService for ${next.serviceName}", e)
            processNextLegacyResolveLocked()
        }
    }

    private fun upsertDevice(device: ReceiverDevice) {
        searchTimeoutJob?.cancel()
        val updatedList: List<ReceiverDevice>
        synchronized(lock) {
            discoveredDevices[device.id] = device
            updatedList = discoveredDevices.values.toList()
        }
        _snapshot.value = MobileDiscoverySnapshot(
            discoveryState = DiscoveryState.DevicesFound(updatedList.size),
            devices = updatedList
        )
    }

    private fun removeDeviceByName(serviceName: String) {
        val updatedList: List<ReceiverDevice>
        synchronized(lock) {
            discoveredDevices.remove(serviceName)
            updatedList = discoveredDevices.values.toList()
        }
        _snapshot.update { current ->
            val nextState = when {
                updatedList.isNotEmpty() -> DiscoveryState.DevicesFound(updatedList.size)
                current.discoveryState is DiscoveryState.Error -> current.discoveryState
                else -> DiscoveryState.NoDevicesFound
            }
            MobileDiscoverySnapshot(
                discoveryState = nextState,
                devices = updatedList
            )
        }
    }

    private fun startNoDevicesTimeout() {
        searchTimeoutJob?.cancel()
        searchTimeoutJob = scope.launch {
            delay(SEARCH_TIMEOUT_MS)
            val devices = currentDeviceList()
            if (devices.isEmpty()) {
                _snapshot.update { current ->
                    if (current.discoveryState is DiscoveryState.Searching) {
                        current.copy(discoveryState = DiscoveryState.NoDevicesFound)
                    } else {
                        current
                    }
                }
            }
        }
    }

    private fun currentDeviceList(): List<ReceiverDevice> {
        synchronized(lock) {
            return discoveredDevices.values.toList()
        }
    }

    private fun acquireMulticastLock() {
        synchronized(lock) {
            if (multicastLock?.isHeld == true) return
            try {
                multicastLock = wifiManager?.createMulticastLock("ScreenBridgeMobileNsdLock")?.apply {
                    setReferenceCounted(false)
                    acquire()
                }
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
        private const val TAG = "MobileNsdDiscovery"
        private const val SEARCH_TIMEOUT_MS = 6_000L
    }
}
