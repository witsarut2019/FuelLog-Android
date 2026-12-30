package com.fuellog.app.car

import android.annotation.SuppressLint
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.io.OutputStream
import java.util.UUID

/**
 * Native Bluetooth RFCOMM (SPP) client for ELM327 OBD-II dongles.
 * Supports real-time PID polling, Mode 03 DTC scanning, and a safe offline Demo simulator.
 */
object Obd2Elm327Client {

    private val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

    @SuppressLint("MissingPermission")
    suspend fun readSnapshot(
        context: Context,
        deviceAddress: String
    ): Result<Obd2TelemetrySnapshot> = withContext(Dispatchers.IO) {
        if (!BluetoothCarHelper.hasBluetoothConnectPermission(context)) {
            return@withContext Result.failure(SecurityException("Missing BLUETOOTH_CONNECT permission"))
        }
        val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        val adapter = manager?.adapter
            ?: return@withContext Result.failure(IllegalStateException("Bluetooth unavailable"))
        if (!adapter.isEnabled) {
            return@withContext Result.failure(IllegalStateException("Bluetooth is turned off"))
        }

        var socket: BluetoothSocket? = null
        try {
            val device = adapter.getRemoteDevice(deviceAddress)
            socket = device.createRfcommSocketToServiceRecord(SPP_UUID)
            socket.connect()

            val input = socket.inputStream
            val output = socket.outputStream

            // Standard ELM327 initialization sequence
            sendCommand(input, output, "ATZ", 600L)
            sendCommand(input, output, "ATE0", 250L)
            sendCommand(input, output, "ATL0", 200L)
            sendCommand(input, output, "ATS0", 200L)
            sendCommand(input, output, "ATSP0", 300L)

            val voltRaw = sendCommand(input, output, "ATRV", 300L)
            val rpmRaw = sendCommand(input, output, "010C", 350L)
            val speedRaw = sendCommand(input, output, "010D", 300L)
            val coolantRaw = sendCommand(input, output, "0105", 300L)
            val fuelRaw = sendCommand(input, output, "012F", 300L)
            val odoRaw = sendCommand(input, output, "01A6", 350L)
            val dtcRaw = sendCommand(input, output, "03", 450L)

            val dtcs = Obd2Parser.parseDtcCodes(dtcRaw).map { Obd2Parser.describeDtc(it) }

            Result.success(
                Obd2TelemetrySnapshot(
                    rpm = Obd2Parser.parseRpm(rpmRaw),
                    speedKmh = Obd2Parser.parseSpeedKmh(speedRaw),
                    coolantTempC = Obd2Parser.parseCoolantTempC(coolantRaw),
                    batteryVoltage = Obd2Parser.parseBatteryVoltage(voltRaw),
                    fuelLevelPercent = Obd2Parser.parseFuelLevelPercent(fuelRaw),
                    odometerKm = Obd2Parser.parseOdometerKm(odoRaw),
                    dtcCodes = dtcs,
                    isDemo = false
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            runCatching { socket?.close() }
        }
    }

    private suspend fun sendCommand(
        input: InputStream,
        output: OutputStream,
        command: String,
        waitMs: Long
    ): String {
        output.write("$command\r".toByteArray(Charsets.US_ASCII))
        output.flush()
        delay(waitMs)
        val sb = StringBuilder()
        val buf = ByteArray(512)
        val deadline = System.currentTimeMillis() + 1200L
        while (System.currentTimeMillis() < deadline) {
            val avail = input.available()
            if (avail > 0) {
                val read = input.read(buf, 0, avail.coerceAtMost(buf.size))
                if (read > 0) {
                    val chunk = String(buf, 0, read, Charsets.US_ASCII)
                    sb.append(chunk)
                    if (chunk.contains(">")) break
                }
            } else {
                if (sb.contains(">")) break
                delay(40L)
            }
        }
        return sb.toString()
    }

    /**
     * Generates a realistic simulated OBD-II snapshot so users can explore gauges & Thai DTC alerts
     * even before connecting a physical ELM327 Bluetooth dongle.
     */
    fun generateDemoSnapshot(baseOdometerKm: Double = 45280.0, includeSampleDtc: Boolean = false): Obd2TelemetrySnapshot {
        val sampleDtcs = if (includeSampleDtc) {
            listOf(Obd2Parser.describeDtc("P0133"), Obd2Parser.describeDtc("P0442"))
        } else {
            emptyList()
        }
        return Obd2TelemetrySnapshot(
            rpm = 820,
            speedKmh = 0,
            coolantTempC = 88,
            batteryVoltage = 14.1,
            fuelLevelPercent = 64,
            odometerKm = (baseOdometerKm + 12.4).coerceAtLeast(100.0),
            dtcCodes = sampleDtcs,
            isDemo = true
        )
    }
}
