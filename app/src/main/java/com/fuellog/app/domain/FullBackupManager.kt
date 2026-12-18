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

    fun importFromJson(jsonText: String): FullAppBackup? {
        return runCatching {
            val root = JSONObject(jsonText)
            val arr = root.optJSONArray("vehicles") ?: return null
            val bundles = buildList {
                for (i in 0 until arr.length()) {
                    val item = arr.getJSONObject(i)
                    val vObj = item.getJSONObject("vehicle")
                    val vehicle = Vehicle(
                        id = 0L,
                        name = vObj.optString("name").ifBlank { "My Car" },
                        brand = vObj.optString("brand"),
                        modelKey = vObj.optString("modelKey"),
                        makeModel = vObj.optString("makeModel"),
                        licensePlate = vObj.optString("licensePlate"),
                        year = if (vObj.has("year") && !vObj.isNull("year")) vObj.optInt("year") else null,
                        fuelType = parseEnum(vObj.optString("fuelType"), FuelType.GASOHOL_95),
                        tankCapacityLiters = optNullableDouble(vObj, "tankCapacityLiters"),
                        initialOdometerKm = vObj.optDouble("initialOdometerKm", 0.0),
                        colorHex = vObj.optLong("colorHex", 0xFF0F766E),
                        notes = vObj.optString("notes"),
                        createdAt = vObj.optLong("createdAt", System.currentTimeMillis())
                    )

                    val fuels = buildList {
                        val fArr = item.optJSONArray("fuelEntries")
                        if (fArr != null) {
                            for (j in 0 until fArr.length()) {
                                val f = fArr.getJSONObject(j)
                                add(
                                    FuelEntry(
                                        id = 0L,
                                        vehicleId = 0L,
                                        timestamp = f.optLong("timestamp", System.currentTimeMillis()),
                                        odometerKm = f.optDouble("odometerKm", 0.0),
                                        liters = f.optDouble("liters", 0.0),
                                        pricePerLiter = f.optDouble("pricePerLiter", 0.0),
                                        totalCost = f.optDouble("totalCost", 0.0),
                                        fuelType = parseEnum(f.optString("fuelType"), vehicle.fuelType),
                                        isFullTank = f.optBoolean("isFullTank", true),
                                        isMissedPrevious = f.optBoolean("isMissedPrevious", false),
                                        stationName = f.optString("stationName"),
                                        notes = f.optString("notes"),
                                        latitude = optNullableDouble(f, "latitude"),
                                        longitude = optNullableDouble(f, "longitude")
                                    )
                                )
                            }
                        }
                    }

                    val expenses = buildList {
                        val eArr = item.optJSONArray("expenseEntries")
                        if (eArr != null) {
                            for (j in 0 until eArr.length()) {
                                val e = eArr.getJSONObject(j)
                                add(
                                    ExpenseEntry(
                                        id = 0L,
                                        vehicleId = 0L,
                                        timestamp = e.optLong("timestamp", System.currentTimeMillis()),
                                        title = e.optString("title").ifBlank { "Expense" },
                                        category = parseEnum(e.optString("category"), ExpenseCategory.OTHER),
                                        amount = e.optDouble("amount", 0.0),
                                        odometerKm = optNullableDouble(e, "odometerKm"),
                                        vendor = e.optString("vendor"),
                                        notes = e.optString("notes"),
                                        latitude = optNullableDouble(e, "latitude"),
                                        longitude = optNullableDouble(e, "longitude")
                                    )
                                )
                            }
                        }
                    }

                    val reminders = buildList {
                        val rArr = item.optJSONArray("reminders")
                        if (rArr != null) {
                            for (j in 0 until rArr.length()) {
                                val r = rArr.getJSONObject(j)
                                add(
                                    ReminderEntry(
                                        id = 0L,
                                        vehicleId = 0L,
                                        title = r.optString("title").ifBlank { "Reminder" },
                                        type = parseEnum(r.optString("type"), ReminderType.OTHER),
                                        dueDateMillis = if (r.has("dueDateMillis") && !r.isNull("dueDateMillis")) r.optLong("dueDateMillis") else null,
                                        dueOdometerKm = optNullableDouble(r, "dueOdometerKm"),
                                        repeatMonths = if (r.has("repeatMonths") && !r.isNull("repeatMonths")) r.optInt("repeatMonths") else null,
                                        repeatKm = optNullableDouble(r, "repeatKm"),
                                        isCompleted = r.optBoolean("isCompleted", false),
                                        notes = r.optString("notes"),
                                        createdAt = r.optLong("createdAt", System.currentTimeMillis())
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
                exportedAt = root.optLong("exportedAt", System.currentTimeMillis()),
                bundles = bundles
            )
        }.getOrNull()
    }

    private fun optNullableDouble(obj: JSONObject, key: String): Double? {
        if (!obj.has(key) || obj.isNull(key)) return null
        val v = obj.optDouble(key, Double.NaN)
        return if (v.isNaN()) null else v
    }

    private inline fun <reified T : Enum<T>> parseEnum(name: String, fallback: T): T {
        return enumValues<T>().firstOrNull { it.name.equals(name, ignoreCase = true) } ?: fallback
    }
}
