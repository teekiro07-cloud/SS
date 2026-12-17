package com.yaseenlibrary.print.printer.connection

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.usb.UsbConstants
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbManager
import android.os.Build

data class UsbPrinterDevice(
    val device: UsbDevice,
    val displayName: String,
    val vendorId: Int,
    val productId: Int,
    val hasPermission: Boolean
)

class UsbPrinterManager(private val context: Context) {
    companion object {
        const val ACTION_USB_PERMISSION = "com.yaseenlibrary.print.USB_PERMISSION"
    }

    private val usbManager: UsbManager? =
        context.getSystemService(Context.USB_SERVICE) as? UsbManager

    fun isUsbHostSupported(): Boolean {
        return context.packageManager.hasSystemFeature(PackageManager.FEATURE_USB_HOST) && usbManager != null
    }

    fun discoverUsbPrinters(): List<UsbPrinterDevice> {
        val manager = usbManager ?: return emptyList()
        return manager.deviceList.values.filter { device ->
            (0 until device.interfaceCount).any { idx ->
                device.getInterface(idx).interfaceClass == UsbConstants.USB_CLASS_PRINTER
            }
        }.map { device ->
            UsbPrinterDevice(
                device = device,
                displayName = device.productName ?: "USB Printer (${device.vendorId}:${device.productId})",
                vendorId = device.vendorId,
                productId = device.productId,
                hasPermission = manager.hasPermission(device)
            )
        }
    }

    fun requestPermission(device: UsbDevice) {
        val manager = usbManager ?: return
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        val intent = PendingIntent.getBroadcast(
            context,
            0,
            Intent(ACTION_USB_PERMISSION).setPackage(context.packageName),
            flags
        )
        manager.requestPermission(device, intent)
    }

    fun sendBytesToUsbPrinter(device: UsbDevice, payload: ByteArray): Boolean {
        val manager = usbManager ?: return false
        if (!manager.hasPermission(device)) return false
        val usbInterface = (0 until device.interfaceCount)
            .map { device.getInterface(it) }
            .firstOrNull { it.interfaceClass == UsbConstants.USB_CLASS_PRINTER } ?: return false
        val outEndpoint = (0 until usbInterface.endpointCount)
            .map { usbInterface.getEndpoint(it) }
            .firstOrNull { it.direction == UsbConstants.USB_DIR_OUT && it.type == UsbConstants.USB_ENDPOINT_XFER_BULK }
            ?: return false

        val connection = manager.openDevice(device) ?: return false
        return try {
            if (!connection.claimInterface(usbInterface, true)) return false
            var offset = 0
            val chunkSize = 16384
            while (offset < payload.size) {
                val len = minOf(chunkSize, payload.size - offset)
                val chunk = payload.copyOfRange(offset, offset + len)
                val sent = connection.bulkTransfer(outEndpoint, chunk, len, 5000)
                if (sent < 0) return false
                offset += sent
            }
            true
        } finally {
            connection.releaseInterface(usbInterface)
            connection.close()
        }
    }
}
