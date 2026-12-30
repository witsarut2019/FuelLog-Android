package com.fuellog.app.car

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat

data class PairedBluetoothDeviceInfo(
    val name: String,
    val address: String
)

/**
 * Helper for safe Android 12+ BLUETOOTH_CONNECT permission checks and paired car/OBD device listing.
 */
object BluetoothCarHelper {

    fun hasBluetoothConnectPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    @SuppressLint("MissingPermission")
    fun getPairedDevices(context: Context): List<PairedBluetoothDeviceInfo> {
        if (!hasBluetoothConnectPermission(context)) return emptyList()
        return runCatching {
            val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
            val adapter = manager?.adapter ?: return emptyList()
            if (!adapter.isEnabled) return emptyList()
            adapter.bondedDevices.orEmpty()
                .map { dev ->
                    PairedBluetoothDeviceInfo(
                        name = dev.name?.takeIf { it.isNotBlank() } ?: dev.address,
                        address = dev.address
                    )
                }
                .sortedBy { it.name.lowercase() }
        }.getOrDefault(emptyList())
    }
}
