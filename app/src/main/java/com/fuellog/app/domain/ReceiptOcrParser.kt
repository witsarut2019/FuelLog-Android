package com.fuellog.app.domain

import java.util.Locale

data class ParsedReceiptData(
    val totalCost: Double? = null,
    val liters: Double? = null,
    val pricePerLiter: Double? = null,
    val stationName: String? = null
)

/**
 * Heuristic OCR text parser for Thai gas station receipts & bank transfer slips.
 * Extracts total amount, fuel volume (liters/kWh), unit price, and station/brand name.
 */
object ReceiptOcrParser {

    private val numberRegex = Regex("""(\d{1,3}(?:,\d{3})*(?:\.\d{1,3})|\d+(?:\.\d{1,3}))""")

    private val totalKeywords = listOf(
        "total", "amount", "grand total", "net", "sale", "baht", "thb",
        "รวม", "ยอดเงิน", "ยอดชำระ", "สุทธิ", "จำนวนเงิน", "บาท"
    )
    private val literKeywords = listOf(
        "litre", "liter", "vol", "volume", "qty", "quantity", "kwh", "ลิตร", "ปริมาณ"
    )
    private val priceKeywords = listOf(
        "price", "unit", "rate", "/l", "baht/l", "บาท/ลิตร", "ราคา/ลิตร", "ราคาต่อลิตร"
    )

    fun parse(rawText: String): ParsedReceiptData {
        if (rawText.isBlank()) return ParsedReceiptData()

        val lines = rawText
            .lines()
            .map { it.trim() }
            .filter { it.isNotBlank() }

        val station = detectStationName(rawText)

        var totalCost: Double? = null
        var liters: Double? = null
        var pricePerLiter: Double? = null

        for (line in lines) {
            val lower = line.lowercase(Locale.US)
            val nums = extractNumbers(line)
            if (nums.isEmpty()) continue

            if (pricePerLiter == null && priceKeywords.any { lower.contains(it) }) {
                nums.firstOrNull { it in 5.0..95.0 }?.let { pricePerLiter = it }
            }

            if (liters == null && literKeywords.any { lower.contains(it) }) {
                nums.firstOrNull { it in 1.0..250.0 }?.let { liters = it }
            }

            if (totalKeywords.any { lower.contains(it) }) {
                val candidate = nums.lastOrNull { it in 20.0..100_000.0 }
                if (candidate != null && (totalCost == null || candidate > totalCost!!)) {
                    totalCost = candidate
                }
            }
        }

        // Inline unit regex fallback (e.g., "35.42 L" or "1,250.00 THB")
        if (liters == null) {
            val lMatch = Regex("""(\d+(?:\.\d{1,3})?)\s*(?:l\b|ltr|litres?|liters?|kwh|ลิตร)""", RegexOption.IGNORE_CASE)
                .find(rawText)
            liters = lMatch?.groupValues?.getOrNull(1)?.toDoubleOrNull()?.takeIf { it in 1.0..250.0 }
        }
        if (totalCost == null) {
            val bMatch = Regex("""(?:thb|฿)\s*(\d{1,3}(?:,\d{3})*(?:\.\d{1,2})?)|(\d{1,3}(?:,\d{3})*(?:\.\d{1,2})?)\s*(?:thb|baht|บาท)""", RegexOption.IGNORE_CASE)
                .find(rawText)
            val numStr = bMatch?.groupValues?.getOrNull(1)?.ifBlank { bMatch.groupValues.getOrNull(2) }
            totalCost = numStr?.replace(",", "")?.toDoubleOrNull()?.takeIf { it in 20.0..100_000.0 }
        }

        // Cross-calculate missing third value when two are known
        if (pricePerLiter == null && totalCost != null && liters != null && liters!! > 0.0) {
            val calc = totalCost!! / liters!!
            if (calc in 3.0..120.0) pricePerLiter = calc
        } else if (liters == null && totalCost != null && pricePerLiter != null && pricePerLiter!! > 0.0) {
            val calc = totalCost!! / pricePerLiter!!
            if (calc in 1.0..250.0) liters = calc
        } else if (totalCost == null && liters != null && pricePerLiter != null) {
            totalCost = liters!! * pricePerLiter!!
        }

        return ParsedReceiptData(
            totalCost = totalCost,
            liters = liters,
            pricePerLiter = pricePerLiter,
            stationName = station
        )
    }

    private fun extractNumbers(line: String): List<Double> {
        return numberRegex.findAll(line)
            .mapNotNull { it.value.replace(",", "").toDoubleOrNull() }
            .toList()
    }

    private fun detectStationName(text: String): String? {
        val lower = text.lowercase(Locale.US)
        return when {
            lower.contains("ptt") || lower.contains("ปตท") || lower.contains("ptt or") -> "PTT Station"
            lower.contains("bangchak") || lower.contains("บางจาก") || lower.contains("bcp") -> "Bangchak"
            lower.contains("shell") || lower.contains("เชลล์") -> "Shell"
            lower.contains("caltex") || lower.contains("คาลเท็กซ์") -> "Caltex"
            lower.contains("susco") || lower.contains("ซัสโก้") -> "SUSCO"
            lower.contains("esso") || lower.contains("เอสโซ่") -> "Esso"
            lower.contains("ptg") || Regex("""(^|\W)pt(\W|$)""").containsMatchIn(lower) -> "PT"
            lower.contains("easy pass") || lower.contains("easypass") || lower.contains("exat") -> "Easy Pass (EXAT)"
            else -> null
        }
    }
}
