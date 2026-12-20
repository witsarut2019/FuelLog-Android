package com.fuellog.app.domain

import com.fuellog.app.data.model.FuelType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

data class ThaiFuelPriceItem(
    val oilName: String,
    val mappedFuelType: FuelType?,
    val priceToday: Double,
    val priceTomorrow: Double,
    val diffTomorrow: Double
)

data class ThaiFuelPriceBoard(
    val dateLabel: String,
    val sourceLabel: String,
    val isLive: Boolean,
    val items: List<ThaiFuelPriceItem>
)

/**
 * Fetches live Thai retail oil prices from Bangchak's public API with in-memory caching
 * and graceful offline reference fallback.
 */
object ThaiFuelPriceService {

    private const val API_URL = "https://oil-price.bangchak.co.th/ApiOilPrice2/th"
    private const val CACHE_TTL_MS = 30 * 60 * 1000L

    @Volatile
    private var cachedBoard: ThaiFuelPriceBoard? = null
    @Volatile
    private var cachedAtMillis: Long = 0L

    suspend fun fetchPrices(forceRefresh: Boolean = false): ThaiFuelPriceBoard = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val existing = cachedBoard
        if (!forceRefresh && existing != null && (now - cachedAtMillis) < CACHE_TTL_MS) {
            return@withContext existing
        }

        val live = runCatching {
            if (!API_URL.startsWith("https://")) return@runCatching null
            val conn = (URL(API_URL).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = false
                connectTimeout = 6000
                readTimeout = 8000
                setRequestProperty("User-Agent", "FuelLogAndroid/1.0")
                setRequestProperty("Accept", "application/json")
            }
            try {
                if (conn.responseCode != 200) return@runCatching null
                val maxBytes = 1024 * 1024 // 1 MB response safety cap
                val body = conn.inputStream.use { input ->
                    val buffer = ByteArray(8192)
                    val out = java.io.ByteArrayOutputStream()
                    var total = 0
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        total += read
                        if (total > maxBytes) return@use null
                        out.write(buffer, 0, read)
                    }
                    out.toString(Charsets.UTF_8.name())
                } ?: return@runCatching null
                parseBangchakJson(body)
            } finally {
                conn.disconnect()
            }
        }.getOrNull()

        if (live != null && live.items.isNotEmpty()) {
            cachedBoard = live
            cachedAtMillis = now
            live
        } else {
            existing ?: fallbackBoard()
        }
    }

    fun parseBangchakJson(jsonText: String): ThaiFuelPriceBoard? {
        return runCatching {
            val rootArr = JSONArray(jsonText)
            if (rootArr.length() == 0) return null
            val obj = rootArr.getJSONObject(0)
            val dateNow = obj.optString("OilDateNow").ifBlank { obj.optString("OilPriceDate") }
            val oilListStr = obj.optString("OilList")
            if (oilListStr.isBlank()) return null
            val oilArr = JSONArray(oilListStr)

            val items = buildList {
                for (i in 0 until oilArr.length()) {
                    val item = oilArr.getJSONObject(i)
                    val name = item.optString("OilName").trim()
                    val today = item.optDouble("PriceToday", 0.0)
                    val tomorrow = item.optDouble("PriceTomorrow", today)
                    val diff = item.optDouble("PriceDifTomorrow", tomorrow - today)
                    if (name.isNotBlank() && today > 0.0) {
                        add(
                            ThaiFuelPriceItem(
                                oilName = name,
                                mappedFuelType = mapOilNameToFuelType(name),
                                priceToday = today,
                                priceTomorrow = tomorrow,
                                diffTomorrow = diff
                            )
                        )
                    }
                }
            }
            if (items.isEmpty()) return null
            ThaiFuelPriceBoard(
                dateLabel = dateNow,
                sourceLabel = "Bangchak / กทม. และปริมณฑล",
                isLive = true,
                items = items
            )
        }.getOrNull()
    }

    fun priceForFuelType(board: ThaiFuelPriceBoard, fuelType: FuelType): Double? {
        return board.items.firstOrNull { it.mappedFuelType == fuelType }?.priceToday
    }

    private fun mapOilNameToFuelType(name: String): FuelType? {
        val lower = name.lowercase(Locale.US)
        return when {
            lower.contains("e85") -> FuelType.E85
            lower.contains("e20") -> FuelType.E20
            lower.contains("97") || (lower.contains("พรีเมียม") && lower.contains("95")) -> FuelType.BENZENE_95
            lower.contains("95") -> FuelType.GASOHOL_95
            lower.contains("91") -> FuelType.GASOHOL_91
            lower.contains("พรีเมียม") && lower.contains("ดีเซล") -> FuelType.DIESEL_PREMIUM
            lower.contains("ดีเซล") -> FuelType.DIESEL_B7
            else -> null
        }
    }

    private fun fallbackBoard(): ThaiFuelPriceBoard = ThaiFuelPriceBoard(
        dateLabel = "Offline",
        sourceLabel = "ราคากลางอ้างอิง (ออฟไลน์)",
        isLive = false,
        items = listOf(
            ThaiFuelPriceItem("แก๊สโซฮอล์ 95 S EVO", FuelType.GASOHOL_95, 35.85, 35.85, 0.0),
            ThaiFuelPriceItem("แก๊สโซฮอล์ 91 S EVO", FuelType.GASOHOL_91, 35.48, 35.48, 0.0),
            ThaiFuelPriceItem("แก๊สโซฮอล์ E20 S EVO", FuelType.E20, 33.74, 33.74, 0.0),
            ThaiFuelPriceItem("แก๊สโซฮอล์ E85 S EVO", FuelType.E85, 33.49, 33.49, 0.0),
            ThaiFuelPriceItem("ไฮดีเซล S", FuelType.DIESEL_B7, 32.94, 32.94, 0.0),
            ThaiFuelPriceItem("ไฮพรีเมียม ดีเซล S", FuelType.DIESEL_PREMIUM, 46.14, 46.14, 0.0)
        )
    )
}
