package com.fuellog.app.car

import java.util.Locale

enum class DtcSeverity { CRITICAL, WARNING, INFO }

data class Obd2DtcInfo(
    val code: String,
    val titleTh: String,
    val titleEn: String,
    val adviceTh: String,
    val adviceEn: String,
    val severity: DtcSeverity
)

data class Obd2TelemetrySnapshot(
    val rpm: Int? = null,
    val speedKmh: Int? = null,
    val coolantTempC: Int? = null,
    val batteryVoltage: Double? = null,
    val fuelLevelPercent: Int? = null,
    val odometerKm: Double? = null,
    val dtcCodes: List<Obd2DtcInfo> = emptyList(),
    val isDemo: Boolean = false,
    val timestampMillis: Long = System.currentTimeMillis()
)

/**
 * Pure Kotlin SAE J1979 OBD-II Mode 01 / Mode 03 & ELM327 response parser
 * with built-in Thai + English diagnostic fault code (DTC) dictionary.
 */
object Obd2Parser {

    private fun extractHexBytes(raw: String, modePrefix: String, pidHex: String? = null): List<Int>? {
        val cleaned = raw
            .uppercase(Locale.US)
            .replace("\r", " ")
            .replace("\n", " ")
            .replace(">", " ")
            .replace("SEARCHING...", "")
            .replace(" ", "")
        val target = if (pidHex != null) "$modePrefix$pidHex" else modePrefix
        val idx = cleaned.indexOf(target)
        if (idx < 0) return null
        val payload = cleaned.substring(idx + target.length)
        val hexOnly = payload.takeWhile { it in '0'..'9' || it in 'A'..'F' }
        if (hexOnly.length < 2) return null
        return hexOnly.chunked(2)
            .filter { it.length == 2 }
            .mapNotNull { it.toIntOrNull(16) }
    }

    /** Mode 01 PID 0C: Engine RPM = ((A * 256) + B) / 4 */
    fun parseRpm(raw: String): Int? {
        val bytes = extractHexBytes(raw, "41", "0C") ?: return null
        if (bytes.size < 2) return null
        return ((bytes[0] * 256) + bytes[1]) / 4
    }

    /** Mode 01 PID 0D: Vehicle speed in km/h = A */
    fun parseSpeedKmh(raw: String): Int? {
        val bytes = extractHexBytes(raw, "41", "0D") ?: return null
        return bytes.firstOrNull()
    }

    /** Mode 01 PID 05: Engine coolant temperature in °C = A - 40 */
    fun parseCoolantTempC(raw: String): Int? {
        val bytes = extractHexBytes(raw, "41", "05") ?: return null
        return bytes.firstOrNull()?.minus(40)
    }

    /** Mode 01 PID 2F: Fuel tank level % = (A * 100) / 255 */
    fun parseFuelLevelPercent(raw: String): Int? {
        val bytes = extractHexBytes(raw, "41", "2F") ?: return null
        val a = bytes.firstOrNull() ?: return null
        return ((a * 100.0) / 255.0).toInt().coerceIn(0, 100)
    }

    /** Mode 01 PID A6: Odometer in km = ((A*2^24 + B*2^16 + C*2^8 + D) / 10.0) */
    fun parseOdometerKm(raw: String): Double? {
        val bytes = extractHexBytes(raw, "41", "A6") ?: return null
        if (bytes.size < 4) return null
        val rawValue = (bytes[0].toLong() shl 24) or
            (bytes[1].toLong() shl 16) or
            (bytes[2].toLong() shl 8) or
            bytes[3].toLong()
        if (rawValue <= 0L) return null
        return rawValue / 10.0
    }

    /** ELM327 ATRV: 12V battery voltage, e.g. "14.2V" */
    fun parseBatteryVoltage(raw: String): Double? {
        val match = Regex("(\\d{1,2}\\.\\d{1,2})\\s*V?", RegexOption.IGNORE_CASE).find(raw)
        val v = match?.groupValues?.getOrNull(1)?.toDoubleOrNull() ?: return null
        return v.takeIf { it in 5.0..20.0 }
    }

    /** Mode 03: Stored Diagnostic Trouble Codes (2 bytes per DTC) */
    fun parseDtcCodes(raw: String): List<String> {
        val bytes = extractHexBytes(raw, "43") ?: return emptyList()
        val prefixes = charArrayOf('P', 'C', 'B', 'U')
        val codes = mutableListOf<String>()
        var i = 0
        while (i + 1 < bytes.size) {
            val b1 = bytes[i]
            val b2 = bytes[i + 1]
            i += 2
            if (b1 == 0 && b2 == 0) continue
            val letter = prefixes[(b1 shr 6) and 0x03]
            val d1 = (b1 shr 4) and 0x03
            val d2 = b1 and 0x0F
            val d3 = (b2 shr 4) and 0x0F
            val d4 = b2 and 0x0F
            codes += String.format(Locale.US, "%c%d%X%X%X", letter, d1, d2, d3, d4)
        }
        return codes.distinct()
    }

    fun describeDtc(code: String): Obd2DtcInfo {
        val normalized = code.trim().uppercase(Locale.US)
        return dtcDictionary[normalized] ?: Obd2DtcInfo(
            code = normalized,
            titleTh = "รหัสแจ้งเตือนระบบรถ ($normalized)",
            titleEn = "Diagnostic Trouble Code ($normalized)",
            adviceTh = "แนะนำให้ตรวจสอบเพิ่มเติมที่ศูนย์บริการหรืออู่มาตรฐาน",
            adviceEn = "Have this code inspected at a service center.",
            severity = if (normalized.startsWith("P03") || normalized.startsWith("P0A")) {
                DtcSeverity.CRITICAL
            } else {
                DtcSeverity.WARNING
            }
        )
    }

    private val dtcDictionary: Map<String, Obd2DtcInfo> = mapOf(
        "P0101" to Obd2DtcInfo(
            "P0101",
            "เซ็นเซอร์แอร์โฟลว์ (MAF) อ่านค่าผิดปกติ",
            "Mass Air Flow (MAF) Sensor Range/Performance",
            "ลองล้างเซ็นเซอร์แอร์โฟลว์และตรวจกรองอากาศ (อาจทำให้รถกินน้ำมันขึ้น)",
            "Clean MAF sensor and inspect air filter; may increase fuel usage.",
            DtcSeverity.WARNING
        ),
        "P0115" to Obd2DtcInfo(
            "P0115",
            "เซ็นเซอร์อุณหภูมิน้ำหล่อเย็นผิดปกติ",
            "Engine Coolant Temperature Sensor Circuit",
            "ตรวจปลั๊กเซ็นเซอร์น้ำหล่อเย็นและระดับน้ำในหม้อน้ำ",
            "Inspect coolant temp sensor wiring and coolant level.",
            DtcSeverity.WARNING
        ),
        "P0128" to Obd2DtcInfo(
            "P0128",
            "วาล์วน้ำ (Thermostat) ทำงานช้ากว่าปกติ",
            "Coolant Thermostat Below Regulating Temp",
            "เครื่องยนต์ร้อนช้ากว่าปกติ อาจทำให้สิ้นเปลืองน้ำมันมากขึ้น ควรตรวจวาล์วน้ำ",
            "Engine warming slowly; inspect thermostat to restore fuel economy.",
            DtcSeverity.INFO
        ),
        "P0133" to Obd2DtcInfo(
            "P0133",
            "เซ็นเซอร์ออกซิเจน (O2 Sensor) ตอบสนองช้า",
            "O2 Sensor Circuit Slow Response (Bank 1 Sensor 1)",
            "อาจทำให้ส่วนผสมน้ำมันหนาและกินน้ำมันขึ้น ควรตรวจ O2 Sensor",
            "May cause rich mixture and higher fuel consumption; inspect O2 sensor.",
            DtcSeverity.WARNING
        ),
        "P0171" to Obd2DtcInfo(
            "P0171",
            "ส่วนผสมน้ำมันบางเกินไป (System Too Lean)",
            "System Too Lean (Bank 1)",
            "ตรวจท่อแวคคั่มรั่ว, กรองอากาศ, ปั๊มติ๊ก หรือหัวฉีด",
            "Check vacuum leaks, MAF sensor, fuel pump pressure, or injectors.",
            DtcSeverity.WARNING
        ),
        "P0172" to Obd2DtcInfo(
            "P0172",
            "ส่วนผสมน้ำมันหนาเกินไป (System Too Rich)",
            "System Too Rich (Bank 1)",
            "รถจะกินน้ำมันผิดปกติ ควรตรวจหัวฉีด, O2 Sensor และกรองอากาศ",
            "High fuel consumption likely; inspect injectors, O2 sensor, and air filter.",
            DtcSeverity.WARNING
        ),
        "P0300" to Obd2DtcInfo(
            "P0300",
            "เครื่องยนต์จุดระเบิดผิดพลาดหลายสูบ (Random Misfire)",
            "Random/Multiple Cylinder Misfire Detected",
            "ควรนำเข้าตรวจทันที — ตรวจหัวเทียน, คอยล์จุดระเบิด และหัวฉีด",
            "Inspect promptly — check spark plugs, ignition coils, and fuel injectors.",
            DtcSeverity.CRITICAL
        ),
        "P0301" to Obd2DtcInfo(
            "P0301",
            "สูบที่ 1 จุดระเบิดผิดพลาด (Cylinder 1 Misfire)",
            "Cylinder 1 Misfire Detected",
            "ตรวจหัวเทียนและคอยล์จุดระเบิดสูบที่ 1",
            "Check spark plug and ignition coil on cylinder 1.",
            DtcSeverity.CRITICAL
        ),
        "P0420" to Obd2DtcInfo(
            "P0420",
            "ประสิทธิภาพแคตตาไลติกต่ำกว่าเกณฑ์",
            "Catalyst System Efficiency Below Threshold",
            "ตรวจแคตตาไลติกและเซ็นเซอร์ออกซิเจนตัวหลัง",
            "Inspect catalytic converter and downstream O2 sensor.",
            DtcSeverity.WARNING
        ),
        "P0442" to Obd2DtcInfo(
            "P0442",
            "พบการรั่วซึมเล็กน้อยในระบบไอน้ำมัน (EVAP)",
            "EVAP System Small Leak Detected",
            "ลองตรวจเช็กฝาถังน้ำมันว่าปิดแน่นสนิทหรือไม่",
            "First check if the fuel cap is tightly closed.",
            DtcSeverity.INFO
        ),
        "P0562" to Obd2DtcInfo(
            "P0562",
            "แรงดันไฟฟ้าแบตเตอรี่ 12V ต่ำเกินไป",
            "System Voltage Low",
            "ตรวจสภาพแบตเตอรี่ 12V และไดชาร์จก่อนแบตหมดกลางทาง",
            "Test 12V battery health and alternator charging output.",
            DtcSeverity.CRITICAL
        ),
        "P0A80" to Obd2DtcInfo(
            "P0A80",
            "แบตเตอรี่แรงดันสูง Hybrid/EV เสื่อมสภาพ",
            "Replace Hybrid/EV Battery Pack",
            "ควรนำรถเข้าศูนย์บริการเพื่อตรวจสุขภาพเซลล์แบตเตอรี่ Hybrid/EV",
            "Have the high-voltage Hybrid/EV battery cells inspected at a service center.",
            DtcSeverity.CRITICAL
        )
    )
}
