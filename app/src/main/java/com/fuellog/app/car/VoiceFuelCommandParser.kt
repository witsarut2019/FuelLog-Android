package com.fuellog.app.car

import com.fuellog.app.data.model.FuelType
import java.util.Locale

data class ParsedVoiceFuelCommand(
    val rawText: String,
    val fuelType: FuelType? = null,
    val totalCostThb: Double? = null,
    val litersOrKwh: Double? = null,
    val odometerKm: Double? = null,
    val stationName: String? = null
) {
    val hasActionableAmount: Boolean
        get() = (totalCostThb != null && totalCostThb > 0.0) || (litersOrKwh != null && litersOrKwh > 0.0)
}

/**
 * Parses spoken or typed Thai / English quick fuel & EV charging commands, e.g.:
 * - "เติมแก๊สโซฮอล์ 95 หนึ่งพันบาท"
 * - "เติมดีเซล 800 บาท 45200 กม ปตท"
 * - "เติม E20 35 ลิตร บางจาก"
 * - "charge ev 350 baht 42 kwh"
 */
object VoiceFuelCommandParser {

    private val thaiWordNumbers = listOf(
        "สองพันห้า" to "2500",
        "สองพัน" to "2000",
        "พันห้า" to "1500",
        "หนึ่งพันห้า" to "1500",
        "หนึ่งพัน" to "1000",
        "พันนึง" to "1000",
        "พันหนึ่ง" to "1000",
        "เก้าร้อย" to "900",
        "แปดร้อย" to "800",
        "เจ็ดร้อย" to "700",
        "หกร้อย" to "600",
        "ห้าร้อย" to "500",
        "สี่ร้อย" to "400",
        "สามร้อย" to "300",
        "สองร้อย" to "200",
        "หนึ่งร้อย" to "100",
        "ร้อยนึง" to "100"
    )

    private val stationKeywords = listOf(
        "ปตท" to "PTT Station",
        "ptt" to "PTT Station",
        "บางจาก" to "Bangchak",
        "bangchak" to "Bangchak",
        "เชลล์" to "Shell",
        "shell" to "Shell",
        "คาลเท็กซ์" to "Caltex",
        "caltex" to "Caltex",
        "พีที" to "PT Station",
        "pt " to "PT Station",
        "ซัสโก้" to "Susco",
        "susco" to "Susco",
        "เอสโซ่" to "Esso",
        "esso" to "Esso",
        "pluz" to "EV Station PluZ",
        "volta" to "PEA VOLTA",
        "elexa" to "EleXA",
        "tesla" to "Tesla Supercharger"
    )

    fun parse(input: String): ParsedVoiceFuelCommand {
        val raw = input.trim()
        if (raw.isBlank()) return ParsedVoiceFuelCommand(rawText = "")

        var normalized = raw
            .replace(",", "")
            .replace("฿", " บาท ")
            .lowercase(Locale.ROOT)

        // Replace common Thai spoken numbers before numeric extraction
        thaiWordNumbers.forEach { (word, digits) ->
            normalized = normalized.replace(word, " $digits ")
        }

        val fuelType = detectFuelType(normalized)
        val stationName = detectStation(normalized)

        // Remove fuel grade numbers (95, 91, 20, 85, 7) from a working copy so they aren't confused with Baht/Liters
        val cleanedForNumbers = normalized
            .replace(Regex("(แก๊สโซฮอล์|gasohol|เบนซิน|benzine|benzene|ดีเซล|diesel|e)\\s*(95|91|20|85|b7|b10|b20|7)"), " ")
            .replace(Regex("\\b(e20|e85|b7|b10|b20|g95|g91)\\b"), " ")

        val cost = extractValueWithUnits(
            cleanedForNumbers,
            listOf("บาท", "baht", "thb", "bht")
        )
        val liters = extractValueWithUnits(
            cleanedForNumbers,
            listOf("ลิตร", "liter", "liters", "litre", "litres", "kwh", "หน่วย")
        )
        val odo = extractValueWithUnits(
            cleanedForNumbers,
            listOf("กม", "กิโล", "กิโลเมตร", "ไมล์", "km", "odo")
        )

        // Fallback: if user just said "แก๊สโซฮอล์ 95 1000" with no unit word, treat a 50..20000 number as Baht
        val inferredCost = cost ?: run {
            val allNums = Regex("\\b(\\d+(?:\\.\\d+)?)\\b")
                .findAll(cleanedForNumbers)
                .mapNotNull { it.groupValues[1].toDoubleOrNull() }
                .filter { it != liters && it != odo }
                .toList()
            allNums.firstOrNull { it in 50.0..20_000.0 }
        }

        // Fallback odometer: any standalone number > 10000 not used as cost
        val inferredOdo = odo ?: run {
            Regex("\\b(\\d{5,7})\\b")
                .findAll(cleanedForNumbers)
                .mapNotNull { it.groupValues[1].toDoubleOrNull() }
                .firstOrNull { it != inferredCost && it in 1_000.0..2_000_000.0 }
        }

        return ParsedVoiceFuelCommand(
            rawText = raw,
            fuelType = fuelType,
            totalCostThb = inferredCost,
            litersOrKwh = liters,
            odometerKm = inferredOdo,
            stationName = stationName
        )
    }

    private fun extractValueWithUnits(text: String, units: List<String>): Double? {
        val unitPattern = units.joinToString("|") { Regex.escape(it) }
        // Match "<number> <unit>" (e.g., "1000 บาท", "35.5 ลิตร")
        val after = Regex("(\\d+(?:\\.\\d+)?)\\s*(?:$unitPattern)")
            .find(text)
            ?.groupValues?.getOrNull(1)
            ?.toDoubleOrNull()
        if (after != null && after > 0.0) return after

        // Match "<unit> <number>" (e.g., "ไมล์ 45200")
        val before = Regex("(?:$unitPattern)\\s*[:=]?\\s*(\\d+(?:\\.\\d+)?)")
            .find(text)
            ?.groupValues?.getOrNull(1)
            ?.toDoubleOrNull()
        if (before != null && before > 0.0) return before

        return null
    }

    private fun detectFuelType(text: String): FuelType? = when {
        text.contains("ชาร์จ") || text.contains("ev") || text.contains("kwh") || text.contains("ไฟฟ้า") -> FuelType.EV
        text.contains("e85") || text.contains("อี 85") || text.contains("อี85") -> FuelType.E85
        text.contains("e20") || text.contains("อี 20") || text.contains("อี20") -> FuelType.E20
        (text.contains("พรีเมียม") || text.contains("premium")) && (text.contains("ดีเซล") || text.contains("diesel")) -> FuelType.DIESEL_PREMIUM
        text.contains("ดีเซล") || text.contains("diesel") || text.contains("b7") -> FuelType.DIESEL_B7
        text.contains("เบนซิน") || text.contains("benzene") || text.contains("benzine") -> FuelType.BENZENE_95
        text.contains("91") -> FuelType.GASOHOL_91
        text.contains("95") || text.contains("แก๊สโซฮอล์") || text.contains("gasohol") -> FuelType.GASOHOL_95
        text.contains("lpg") || text.contains("แอลพีจี") -> FuelType.LPG
        text.contains("ngv") || text.contains("เอ็นจีวี") -> FuelType.NGV
        else -> null
    }

    private fun detectStation(text: String): String? {
        val padded = "$text "
        return stationKeywords.firstOrNull { (k, _) -> padded.contains(k) }?.second
    }
}
