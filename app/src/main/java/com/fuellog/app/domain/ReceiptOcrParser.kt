package com.fuellog.app.domain

import java.util.Locale
import kotlin.math.abs

data class ParsedReceiptData(
    val totalCost: Double? = null,
    val liters: Double? = null,
    val pricePerLiter: Double? = null,
    val stationName: String? = null
)

/**
 * Smart OCR text parser tailored for Thai gas station receipts & Thai bank transfer slips.
 * Works accurately even when on-device Latin OCR only recognizes digits and English tokens:
 * 1. Keyword-based extraction (EN + TH)
 * 2. Mathematical triplet verification: finds (pricePerLiter, liters, totalCost) where price * liters ≈ total
 * 3. Smart 2-decimal (.XX) monetary amount fallback for Thai bank slips (ignoring 0.00 fees, dates, times, ref IDs)
 */
object ReceiptOcrParser {

    private val numberRegex = Regex("""(?<!\d)(\d{1,3}(?:,\d{3})*(?:\.\d{1,3})|\d+(?:\.\d{1,3}))(?!\d)""")
    private val money2DecRegex = Regex("""(?<!\d)(\d{1,3}(?:,\d{3})*\.\d{2}|\d{1,6}\.\d{2})(?!\d)""")
    private val dateOrTimeRegex = Regex("""\b\d{1,4}[/:-]\d{1,2}(?:[/:-]\d{2,4})?\b|\b\d{1,2}\.\d{1,2}\.\d{2,4}\b""")

    private val totalKeywords = listOf(
        "total", "amount", "grand total", "net", "sale", "baht", "thb", "pay", "paid",
        "รวม", "ยอดเงิน", "ยอดชำระ", "สุทธิ", "จำนวนเงิน", "บาท"
    )
    private val literKeywords = listOf(
        "litre", "liter", "vol", "volume", "qty", "quantity", "kwh", "ลิตร", "ปริมาณ"
    )
    private val priceKeywords = listOf(
        "price", "unit", "rate", "/l", "baht/l", "บาท/ลิตร", "ราคา/ลิตร", "ราคาต่อลิตร"
    )
    private val feeKeywords = listOf(
        "fee", "vat", "tax", "change", "cash", "ทอน", "ค่าธรรมเนียม", "ภาษี"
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

        // Pass 1: Keyword-guided extraction
        for (line in lines) {
            val lower = line.lowercase(Locale.US)
            val cleanedLine = dateOrTimeRegex.replace(line, " ")
            val nums = extractNumbers(cleanedLine)
            if (nums.isEmpty()) continue

            if (pricePerLiter == null && priceKeywords.any { lower.contains(it) }) {
                nums.firstOrNull { it in 5.0..95.0 }?.let { pricePerLiter = it }
            }

            if (liters == null && literKeywords.any { lower.contains(it) }) {
                nums.firstOrNull { it in 1.0..250.0 }?.let { liters = it }
            }

            if (totalKeywords.any { lower.contains(it) } && !feeKeywords.any { lower.contains(it) }) {
                val candidate = nums.lastOrNull { it in 10.0..100_000.0 }
                if (candidate != null && (totalCost == null || candidate > totalCost!!)) {
                    totalCost = candidate
                }
            }
        }

        // Pass 2: Inline unit regex fallback (e.g., "35.42 L" or "1,250.00 THB")
        if (liters == null) {
            val lMatch = Regex("""(\d+(?:\.\d{1,3})?)\s*(?:l\b|ltr|litres?|liters?|kwh|ลิตร)""", RegexOption.IGNORE_CASE)
                .find(rawText)
            liters = lMatch?.groupValues?.getOrNull(1)?.toDoubleOrNull()?.takeIf { it in 1.0..250.0 }
        }
        if (totalCost == null) {
            val bMatch = Regex("""(?:thb|฿)\s*(\d{1,3}(?:,\d{3})*(?:\.\d{1,2})?)|(\d{1,3}(?:,\d{3})*(?:\.\d{1,2})?)\s*(?:thb|baht|บาท)""", RegexOption.IGNORE_CASE)
                .find(rawText)
            val numStr = bMatch?.groupValues?.getOrNull(1)?.ifBlank { bMatch.groupValues.getOrNull(2) }
            totalCost = numStr?.replace(",", "")?.toDoubleOrNull()?.takeIf { it in 10.0..100_000.0 }
        }

        // Pass 3: Mathematical triplet solver (pricePerLiter * liters ≈ totalCost)
        // Solves Thai-only fuel receipts even when Latin OCR misses all Thai labels!
        if (totalCost == null || liters == null || pricePerLiter == null) {
            val cleanedAll = dateOrTimeRegex.replace(rawText, " ")
            val decimalNums = extractDecimalNumbers(cleanedAll)
                .filter { it in 1.0..100_000.0 }
                .distinct()

            val triplet = findFuelTriplet(decimalNums)
            if (triplet != null) {
                if (pricePerLiter == null) pricePerLiter = triplet.first
                if (liters == null) liters = triplet.second
                if (totalCost == null) totalCost = triplet.third
            }
        }

        // Pass 4: Cross-calculate missing third value when two are known
        if (pricePerLiter == null && totalCost != null && liters != null && liters!! > 0.0) {
            val calc = totalCost!! / liters!!
            if (calc in 3.0..120.0) pricePerLiter = calc
        } else if (liters == null && totalCost != null && pricePerLiter != null && pricePerLiter!! > 0.0) {
            val calc = totalCost!! / pricePerLiter!!
            if (calc in 1.0..250.0) liters = calc
        } else if (totalCost == null && liters != null && pricePerLiter != null) {
            totalCost = liters!! * pricePerLiter!!
        }

        // Pass 5: Smart 2-decimal (.XX) monetary fallback for Thai bank transfer slips & receipts
        if (totalCost == null) {
            val nonFeeLines = lines.filterNot { line ->
                val lower = line.lowercase(Locale.US)
                feeKeywords.any { lower.contains(it) }
            }
            val moneyCandidates = nonFeeLines.flatMap { line ->
                val cleaned = dateOrTimeRegex.replace(line, " ")
                money2DecRegex.findAll(cleaned)
                    .mapNotNull { it.value.replace(",", "").toDoubleOrNull() }
                    .filter { it in 10.0..100_000.0 }
                    .toList()
            }
            // Prefer the largest plausible .XX amount (bank slips have fee 0.00 + main amount e.g. 1,250.00)
            totalCost = moneyCandidates.maxOrNull()
        }

        return ParsedReceiptData(
            totalCost = totalCost,
            liters = liters,
            pricePerLiter = pricePerLiter,
            stationName = station
        )
    }

    /**
     * Finds (pricePerLiter, liters, totalCost) among decimal numbers where price * liters ≈ total (within 2%).
     */
    private fun findFuelTriplet(nums: List<Double>): Triple<Double, Double, Double>? {
        if (nums.size < 3) return null
        val sorted = nums.sorted()
        var best: Triple<Double, Double, Double>? = null
        var bestErr = Double.MAX_VALUE

        for (i in sorted.indices) {
            val a = sorted[i]
            if (a !in 1.0..200.0) continue
            for (j in (i + 1) until sorted.size) {
                val b = sorted[j]
                if (b !in 1.0..200.0) continue
                val product = a * b
                if (product < 50.0 || product > 50_000.0) continue
                for (k in (j + 1) until sorted.size) {
                    val c = sorted[k]
                    val relErr = abs(product - c) / c
                    if (relErr <= 0.02 && relErr < bestErr) {
                        // Distinguish Thai retail fuel price (typically 18..62 THB/L) from liters
                        val (price, vol) = when {
                            a in 18.0..62.0 && b !in 18.0..62.0 -> a to b
                            b in 18.0..62.0 && a !in 18.0..62.0 -> b to a
                            // If both are in 18..62, Thai fuel price is usually higher than small fill or ~30-45
                            b in 28.0..52.0 -> b to a
                            else -> a to b
                        }
                        bestErr = relErr
                        best = Triple(price, vol, c)
                    }
                }
            }
        }
        return best
    }

    private fun extractNumbers(line: String): List<Double> {
        return numberRegex.findAll(line)
            .mapNotNull { it.value.replace(",", "").toDoubleOrNull() }
            .toList()
    }

    private fun extractDecimalNumbers(text: String): List<Double> {
        return Regex("""(?<!\d)(\d{1,3}(?:,\d{3})*\.\d{1,3}|\d{1,6}\.\d{1,3})(?!\d)""")
            .findAll(text)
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
