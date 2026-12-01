package com.example.data.remote

import android.content.Context
import android.content.Intent
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class CastDevice(
    val id: String,
    val name: String,
    val protocol: String, // Chromecast or DLNA/LAN
    val hostAddress: String = ""
)

/**
 * Real Android NsdManager LAN discovery scanning for Chromecast (`_googlecast._tcp.`)
 * and UPnP/DLNA media renderers (`_airplay._tcp.`) on the local Wi-Fi network.
 */
class CastDiscoveryManager(private val context: Context) {
    private val nsdManager: NsdManager? =
        context.getSystemService(Context.NSD_SERVICE) as? NsdManager

    private val _devices = MutableStateFlow<List<CastDevice>>(emptyList())
    val devices: StateFlow<List<CastDevice>> = _devices.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _connectedDevice = MutableStateFlow<CastDevice?>(null)
    val connectedDevice: StateFlow<CastDevice?> = _connectedDevice.asStateFlow()

    private val activeListeners = mutableListOf<NsdManager.DiscoveryListener>()

    fun startDiscovery() {
        stopDiscovery()
        val manager = nsdManager ?: return
        _devices.value = emptyList()
        _isScanning.value = true

        val serviceTypes = listOf(
            "_googlecast._tcp." to "Chromecast",
            "_airplay._tcp." to "DLNA / AirPlay"
        )

        serviceTypes.forEach { (serviceType, protocolLabel) ->
            val listener = object : NsdManager.DiscoveryListener {
                override fun onDiscoveryStarted(regType: String) {
                    _isScanning.value = true
                }

                override fun onServiceFound(serviceInfo: NsdServiceInfo) {
                    val deviceName = serviceInfo.serviceName.ifBlank { "Smart Display" }
                    val id = "${serviceInfo.serviceType}_${deviceName}"
                    _devices.update { current ->
                        if (current.any { it.id == id }) current
                        else current + CastDevice(
                            id = id,
                            name = deviceName,
                            protocol = protocolLabel,
                            hostAddress = serviceInfo.serviceType
                        )
                    }
                }

                override fun onServiceLost(serviceInfo: NsdServiceInfo) {
                    val id = "${serviceInfo.serviceType}_${serviceInfo.serviceName}"
                    _devices.update { list -> list.filterNot { it.id == id } }
                }

                override fun onDiscoveryStopped(serviceType: String) {
                    _isScanning.value = false
                }

                override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
                    Log.w("CastDiscovery", "NSD start failed ($serviceType): $errorCode")
                    _isScanning.value = false
                }

                override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {
                    Log.w("CastDiscovery", "NSD stop failed ($serviceType): $errorCode")
                }
            }

            try {
                manager.discoverServices(serviceType, NsdManager.PROTOCOL_DNS_SD, listener)
                activeListeners.add(listener)
            } catch (e: Exception) {
                Log.w("CastDiscovery", "Unable to start NSD for $serviceType: ${e.message}")
                _isScanning.value = false
            }
        }
    }

    fun stopDiscovery() {
        val manager = nsdManager ?: return
        activeListeners.forEach { listener ->
            runCatching { manager.stopServiceDiscovery(listener) }
        }
        activeListeners.clear()
        _isScanning.value = false
    }

    fun selectDevice(device: CastDevice) {
        _connectedDevice.value = device
    }

    fun disconnect() {
        _connectedDevice.value = null
    }

    fun launchSystemCastShare(mediaUrl: String, title: String) {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, mediaUrl)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching {
            context.startActivity(
                Intent.createChooser(shareIntent, "Cast or Open Media").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        }
    }
}
