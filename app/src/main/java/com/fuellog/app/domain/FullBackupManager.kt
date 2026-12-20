package com.fuellog.app.domain

import com.fuellog.app.data.model.ExpenseCategory
import com.fuellog.app.data.model.ExpenseEntry
import com.fuellog.app.data.model.FuelEntry
import com.fuellog.app.data.model.FuelType
import com.fuellog.app.data.model.ReminderEntry
import com.fuellog.app.data.model.ReminderType
import com.fuellog.app.data.model.Vehicle
import org.json.JSONArray
import org.json.JSONObject

data class VehicleBackupBundle(
    val vehicle: Vehicle,
    val fuelEntries: List<FuelEntry>,
    val expenseEntries: List<ExpenseEntry>,
    val reminders: List<ReminderEntry>
)

data class FullAppBackup(
    val schemaVersion: Int = 1,
    val exportedAt: Long = System.currentTimeMillis(),
    val bundles: List<VehicleBackupBundle>
)

/**
 * Pure JSON serializer / deserializer for full multi-vehicle app backup & restore.
 * Uses Android's built-in org.json (zero extra dependencies, R8-safe).
 */
object FullBackupManager {

    fun exportToJson(bundles: List<VehicleBackupBundle>): String {
        val root = JSONObject().apply {
            put("app", "FuelLog")
            put("schemaVersion", 1)
            put("exportedAt", System.currentTimeMillis())
        }

        val vehiclesArr = JSONArray()
        bundles.forEach { bundle ->
            val v = bundle.vehicle
            val vObj = JSONObject().apply {
                put("name", v.name)
                put("brand", v.brand)
                put("modelKey", v.modelKey)
                put("makeModel", v.makeModel)
                put("licensePlate", v.licensePlate)
                if (v.year != null) put("year", v.year)
                put("fuelType", v.fuelType.name)
                if (v.tankCapacityLiters != null) put("tankCapacityLiters", v.tankCapacityLiters)
                put("initialOdometerKm", v.initialOdometerKm)
                put("colorHex", v.colorHex)
                put("notes", v.notes)
                put("createdAt", v.createdAt)
            }

            val fuelArr = JSONArray()
            bundle.fuelEntries.forEach { f ->
                fuelArr.put(JSONObject().apply {
                    put("timestamp", f.timestamp)
                    put("odometerKm", f.odometerKm)
                    put("liters", f.liters)
                    put("pricePerLiter", f.pricePerLiter)
                    put("totalCost", f.totalCost)
                    put("fuelType", f.fuelType.name)
                    put("isFullTank", f.isFullTank)
                    put("isMissedPrevious", f.isMissedPrevious)
                    put("stationName", f.stationName)
                    put("notes", f.notes)
                    if (f.latitude != null) put("latitude", f.latitude)
                    if (f.longitude != null) put("longitude", f.longitude)
                })
            }

            val expArr = JSONArray()
            bundle.expenseEntries.forEach { e ->
                expArr.put(JSONObject().apply {
                    put("timestamp", e.timestamp)
                    put("title", e.title)
                    put("category", e.category.name)
                    put("amount", e.amount)
                    if (e.odometerKm != null) put("odometerKm", e.odometerKm)
                    put("vendor", e.vendor)
                    put("notes", e.notes)
                    if (e.latitude != null) put("latitude", e.latitude)
                    if (e.longitude != null) put("longitude", e.longitude)
                })
            }

            val remArr = JSONArray()
            bundle.reminders.forEach { r ->
                remArr.put(JSONObject().apply {
                    put("title", r.title)
                    put("type", r.type.name)
                    if (r.dueDateMillis != null) put("dueDateMillis", r.dueDateMillis)
                    if (r.dueOdometerKm != null) put("dueOdometerKm", r.dueOdometerKm)
                    if (r.repeatMonths != null) put("repeatMonths", r.repeatMonths)
                    if (r.repeatKm != null) put("repeatKm", r.repeatKm)
                    put("isCompleted", r.isCompleted)
                    put("notes", r.notes)
                    put("createdAt", r.createdAt)
                })
            }

            vehiclesArr.put(JSONObject().apply {
                put("vehicle", vObj)
                put("fuelEntries", fuelArr)
                put("expenseEntries", expArr)
                put("reminders", remArr)
            })
        }

        root.put("vehicles", vehiclesArr)
        return root.toString(2)
    }

    private const val MAX_VEHICLES = 50
    private const val MAX_ENTRIES_PER_VEHICLE = 10_000
    private const val MAX_TEXT_LEN = 500

    fun importFromJson(jsonText: String): FullAppBackup? {
        if (jsonText.length > 10 * 1024 * 1024) return null
        return runCatching {
            val root = JSONObject(jsonText)
            val arr = root.optJSONArray("vehicles") ?: return null
            val vehicleCount = arr.length().coerceAtMost(MAX_VEHICLES)
            val bundles = buildList {
                for (i in 0 until vehicleCount) {
                    val item = arr.getJSONObject(i)
                    val vObj = item.getJSONObject("vehicle")
                    val vehicle = Vehicle(
                        id = 0L,
                        name = vObj.optString("name").trim().take(120).ifBlank { "My Car" },
                        brand = vObj.optString("brand").trim().take(80),
                        modelKey = vObj.optString("modelKey").trim().take(80),
                        makeModel = vObj.optString("makeModel").trim().take(120),
                        licensePlate = vObj.optString("licensePlate").trim().take(40),
                        year = if (vObj.has("year") && !vObj.isNull("year")) {
                            vObj.optInt("year").takeIf { it in 1900..2100 }
                        } else null,
                        fuelType = parseEnum(vObj.optString("fuelType"), FuelType.GASOHOL_95),
                        tankCapacityLiters = optNullableDouble(vObj, "tankCapacityLiters", 0.0, 2000.0),
                        initialOdometerKm = safeDouble(vObj, "initialOdometerKm", 0.0, 0.0, 10_000_000.0),
                        colorHex = vObj.optLong("colorHex", 0xFF0F766E),
                        notes = vObj.optString("notes").trim().take(MAX_TEXT_LEN),
                        createdAt = vObj.optLong("createdAt", System.currentTimeMillis()).coerceAtLeast(0L)
                    )

                    val fuels = buildList {
                        val fArr = item.optJSONArray("fuelEntries")
                        if (fArr != null) {
                            val count = fArr.length().coerceAtMost(MAX_ENTRIES_PER_VEHICLE)
                            for (j in 0 until count) {
                                val f = fArr.getJSONObject(j)
                                add(
                                    FuelEntry(
                                        id = 0L,
                                        vehicleId = 0L,
                                        timestamp = f.optLong("timestamp", System.currentTimeMillis()).coerceAtLeast(0L),
                                        odometerKm = safeDouble(f, "odometerKm", 0.0, 0.0, 10_000_000.0),
                                        liters = safeDouble(f, "liters", 0.0, 0.0, 5_000.0),
                                        pricePerLiter = safeDouble(f, "pricePerLiter", 0.0, 0.0, 10_000.0),
                                        totalCost = safeDouble(f, "totalCost", 0.0, 0.0, 10_000_000.0),
                                        fuelType = parseEnum(f.optString("fuelType"), vehicle.fuelType),
                                        isFullTank = f.optBoolean("isFullTank", true),
                                        isMissedPrevious = f.optBoolean("isMissedPrevious", false),
                                        stationName = f.optString("stationName").trim().take(160),
                                        notes = f.optString("notes").trim().take(MAX_TEXT_LEN),
                                        latitude = optNullableDouble(f, "latitude", -90.0, 90.0),
                                        longitude = optNullableDouble(f, "longitude", -180.0, 180.0)
                                    )
                                )
                            }
                        }
                    }

                    val expenses = buildList {
                        val eArr = item.optJSONArray("expenseEntries")
                        if (eArr != null) {
                            val count = eArr.length().coerceAtMost(MAX_ENTRIES_PER_VEHICLE)
                            for (j in 0 until count) {
                                val e = eArr.getJSONObject(j)
                                add(
                                    ExpenseEntry(
                                        id = 0L,
                                        vehicleId = 0L,
                                        timestamp = e.optLong("timestamp", System.currentTimeMillis()).coerceAtLeast(0L),
                                        title = e.optString("title").trim().take(160).ifBlank { "Expense" },
                                        category = parseEnum(e.optString("category"), ExpenseCategory.OTHER),
                                        amount = safeDouble(e, "amount", 0.0, 0.0, 100_000_000.0),
                                        odometerKm = optNullableDouble(e, "odometerKm", 0.0, 10_000_000.0),
                                        vendor = e.optString("vendor").trim().take(160),
                                        notes = e.optString("notes").trim().take(MAX_TEXT_LEN),
                                        latitude = optNullableDouble(e, "latitude", -90.0, 90.0),
                                        longitude = optNullableDouble(e, "longitude", -180.0, 180.0)
                                    )
                                )
                            }
                        }
                    }

                    val reminders = buildList {
                        val rArr = item.optJSONArray("reminders")
                        if (rArr != null) {
                            val count = rArr.length().coerceAtMost(MAX_ENTRIES_PER_VEHICLE)
                            for (j in 0 until count) {
                                val r = rArr.getJSONObject(j)
                                add(
                                    ReminderEntry(
                                        id = 0L,
                                        vehicleId = 0L,
                                        title = r.optString("title").trim().take(160).ifBlank { "Reminder" },
                                        type = parseEnum(r.optString("type"), ReminderType.OTHER),
                                        dueDateMillis = if (r.has("dueDateMillis") && !r.isNull("dueDateMillis")) {
                                            r.optLong("dueDateMillis").takeIf { it > 0L }
                                        } else null,
                                        dueOdometerKm = optNullableDouble(r, "dueOdometerKm", 0.0, 10_000_000.0),
                                        repeatMonths = if (r.has("repeatMonths") && !r.isNull("repeatMonths")) {
                                            r.optInt("repeatMonths").takeIf { it in 1..120 }
                                        } else null,
                                        repeatKm = optNullableDouble(r, "repeatKm", 0.0, 1_000_000.0),
                                        isCompleted = r.optBoolean("isCompleted", false),
                                        notes = r.optString("notes").trim().take(MAX_TEXT_LEN),
                                        createdAt = r.optLong("createdAt", System.currentTimeMillis()).coerceAtLeast(0L)
                                    )
                                )
                            }
                        }
                    }

                    add(VehicleBackupBundle(vehicle, fuels, expenses, reminders))
                }
            }
            if (bundles.isEmpty()) return null
            FullAppBackup(
                schemaVersion = root.optInt("schemaVersion", 1),
                exportedAt = root.optLong("exportedAt", System.currentTimeMillis()).coerceAtLeast(0L),
                bundles = bundles
            )
        }.getOrNull()
    }

    private fun safeDouble(
        obj: JSONObject,
        key: String,
        fallback: Double,
        minVal: Double,
        maxVal: Double
    ): Double {
        val v = obj.optDouble(key, fallback)
        return if (v.isFinite()) v.coerceIn(minVal, maxVal) else fallback
    }

    private fun optNullableDouble(
        obj: JSONObject,
        key: String,
        minVal: Double = -Double.MAX_VALUE,
        maxVal: Double = Double.MAX_VALUE
    ): Double? {
        if (!obj.has(key) || obj.isNull(key)) return null
        val v = obj.optDouble(key, Double.NaN)
        return if (v.isFinite() && v in minVal..maxVal) v else null
    }

    private inline fun <reified T : Enum<T>> parseEnum(name: String, fallback: T): T {
        return enumValues<T>().firstOrNull { it.name.equals(name, ignoreCase = true) } ?: fallback
    }
}
