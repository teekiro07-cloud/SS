package com.yaseenlibrary.print.printer.discovery

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import com.yaseenlibrary.print.domain.models.ConnectionMethod
import com.yaseenlibrary.print.domain.models.ConnectionStatus
import com.yaseenlibrary.print.domain.models.PrinterInfo
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import java.util.concurrent.ConcurrentHashMap

class NsdPrinterDiscovery(private val context: Context) {
    private val nsdManager = context.getSystemService(Context.NSD_SERVICE) as NsdManager
    private val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager

    private val serviceTypes = listOf(
        "_ipp._tcp." to ConnectionMethod.WIFI_IPP,
        "_ipps._tcp." to ConnectionMethod.IPPS,
        "_printer._tcp." to ConnectionMethod.LPD,
        "_pdl-datastream._tcp." to ConnectionMethod.RAW_TCP
    )

    fun discoverPrinters(): Flow<List<PrinterInfo>> = callbackFlow {
        val discovered = ConcurrentHashMap<String, PrinterInfo>()
        val listeners = mutableListOf<NsdManager.DiscoveryListener>()
        val multicastLock = wifiManager.createMulticastLock("yaseen_nsd_lock").apply {
            setReferenceCounted(true)
            runCatching { acquire() }
        }

        fun emitSnapshot() {
            trySend(discovered.values.sortedBy { it.name })
        }

        serviceTypes.forEach { (serviceType, method) ->
            val listener = object : NsdManager.DiscoveryListener {
                override fun onDiscoveryStarted(regType: String) {}

                override fun onServiceFound(serviceInfo: NsdServiceInfo) {
                    @Suppress("DEPRECATION")
                    nsdManager.resolveService(serviceInfo, object : NsdManager.ResolveListener {
                        override fun onResolveFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {}

                        override fun onServiceResolved(resolved: NsdServiceInfo) {
                            @Suppress("DEPRECATION")
                            val host = resolved.host?.hostAddress ?: return
                            val port = resolved.port.takeIf { it > 0 } ?: method.defaultPort
                            val txt = resolved.attributes
                            val rp = txt["rp"]?.toString(Charsets.UTF_8)?.let {
                                if (it.startsWith("/")) it else "/$it"
                            } ?: "/ipp/print"
                            val model = txt["ty"]?.toString(Charsets.UTF_8)
                                ?: txt["product"]?.toString(Charsets.UTF_8)
                                ?: ""
                            val key = "$host:$port:${method.name}"
                            discovered[key] = PrinterInfo(
                                name = resolved.serviceName,
                                model = model,
                                ipAddress = host,
                                port = port,
                                resourcePath = rp,
                                connectionMethod = method,
                                status = ConnectionStatus.NOT_CONNECTED
                            )
                            emitSnapshot()
                        }
                    })
                }

                override fun onServiceLost(serviceInfo: NsdServiceInfo) {
                    discovered.entries.removeIf { it.value.name == serviceInfo.serviceName }
                    emitSnapshot()
                }

                override fun onDiscoveryStopped(serviceType: String) {}
                override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {}
                override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {}
            }
            listeners.add(listener)
            runCatching {
                nsdManager.discoverServices(serviceType, NsdManager.PROTOCOL_DNS_SD, listener)
            }
        }

        awaitClose {
            listeners.forEach { listener ->
                runCatching { nsdManager.stopServiceDiscovery(listener) }
            }
            runCatching {
                if (multicastLock.isHeld) multicastLock.release()
            }
        }
    }
}
