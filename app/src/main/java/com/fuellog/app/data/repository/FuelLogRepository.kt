package com.fuellog.app.data.repository

import androidx.room.withTransaction
import com.fuellog.app.data.local.CarDocumentDao
import com.fuellog.app.data.local.ExpenseEntryDao
import com.fuellog.app.data.local.FuelEntryDao
import com.fuellog.app.data.local.FuelLogDatabase
import com.fuellog.app.data.local.ReminderDao
import com.fuellog.app.data.local.VehicleDao
import com.fuellog.app.data.model.CarDocument
import com.fuellog.app.data.model.ExpenseCategory
import com.fuellog.app.data.model.ExpenseEntry
import com.fuellog.app.data.model.FuelEntry
import com.fuellog.app.data.model.FuelType
import com.fuellog.app.data.model.ReminderEntry
import com.fuellog.app.data.model.ReminderType
import com.fuellog.app.data.model.Vehicle
import com.fuellog.app.domain.ImportedVehicleData
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class FuelLogRepository(
    private val database: FuelLogDatabase,
    private val vehicleDao: VehicleDao,
    private val fuelEntryDao: FuelEntryDao,
    private val expenseEntryDao: ExpenseEntryDao,
    private val reminderDao: ReminderDao,
    private val carDocumentDao: CarDocumentDao
) {
    fun observeVehicles(): Flow<List<Vehicle>> = vehicleDao.observeAll()

    fun observeFuelEntries(vehicleId: Long): Flow<List<FuelEntry>> =
        fuelEntryDao.observeByVehicle(vehicleId)

    fun observeExpenseEntries(vehicleId: Long): Flow<List<ExpenseEntry>> =
        expenseEntryDao.observeByVehicle(vehicleId)

    fun observeReminders(vehicleId: Long): Flow<List<ReminderEntry>> =
        reminderDao.observeByVehicle(vehicleId)

    fun observeCarDocuments(vehicleId: Long): Flow<List<CarDocument>> =
        carDocumentDao.observeByVehicle(vehicleId)

    suspend fun saveVehicle(vehicle: Vehicle): Long {
        return if (vehicle.id == 0L) {
            vehicleDao.insert(vehicle)
        } else {
            vehicleDao.update(vehicle)
            vehicle.id
        }
    }

    suspend fun deleteVehicle(vehicle: Vehicle) = vehicleDao.delete(vehicle)

    suspend fun saveFuelEntry(entry: FuelEntry): Long {
        return if (entry.id == 0L) {
            fuelEntryDao.insert(entry)
        } else {
            fuelEntryDao.update(entry)
            entry.id
        }
    }

    suspend fun deleteFuelEntry(entry: FuelEntry) = fuelEntryDao.delete(entry)

    suspend fun saveExpenseEntry(entry: ExpenseEntry): Long {
        return if (entry.id == 0L) {
            expenseEntryDao.insert(entry)
        } else {
            expenseEntryDao.update(entry)
            entry.id
        }
    }

    suspend fun deleteExpenseEntry(entry: ExpenseEntry) = expenseEntryDao.delete(entry)

    suspend fun saveReminder(reminder: ReminderEntry): Long {
        return if (reminder.id == 0L) {
            reminderDao.insert(reminder)
        } else {
            reminderDao.update(reminder)
            reminder.id
        }
    }

    suspend fun deleteReminder(reminder: ReminderEntry) = reminderDao.delete(reminder)

    suspend fun saveCarDocument(doc: CarDocument): Long {
        return if (doc.id == 0L) {
            carDocumentDao.insert(doc)
        } else {
            carDocumentDao.update(doc)
            doc.id
        }
    }

    suspend fun deleteCarDocument(doc: CarDocument) = carDocumentDao.delete(doc)

    suspend fun importVehicleData(data: ImportedVehicleData): Long = database.withTransaction {
        val vehicleId = vehicleDao.insert(data.vehicle.copy(id = 0L))
        if (data.fuelEntries.isNotEmpty()) {
            fuelEntryDao.insertAll(data.fuelEntries.map { it.copy(id = 0L, vehicleId = vehicleId) })
        }
        if (data.expenseEntries.isNotEmpty()) {
            expenseEntryDao.insertAll(data.expenseEntries.map { it.copy(id = 0L, vehicleId = vehicleId) })
        }
        vehicleId
    }

    suspend fun exportAllBundles(): List<com.fuellog.app.domain.VehicleBackupBundle> {
        val vehicles = vehicleDao.observeAll().first()
        return vehicles.map { v ->
            com.fuellog.app.domain.VehicleBackupBundle(
                vehicle = v,
                fuelEntries = fuelEntryDao.observeByVehicle(v.id).first(),
                expenseEntries = expenseEntryDao.observeByVehicle(v.id).first(),
                reminders = reminderDao.observeByVehicle(v.id).first()
            )
        }
    }

    suspend fun restoreAllBundles(bundles: List<com.fuellog.app.domain.VehicleBackupBundle>): Long? =
        database.withTransaction {
            var firstId: Long? = null
            bundles.forEach { bundle ->
                val vId = vehicleDao.insert(bundle.vehicle.copy(id = 0L))
                if (firstId == null) firstId = vId
                if (bundle.fuelEntries.isNotEmpty()) {
                    fuelEntryDao.insertAll(bundle.fuelEntries.map { it.copy(id = 0L, vehicleId = vId) })
                }
                if (bundle.expenseEntries.isNotEmpty()) {
                    expenseEntryDao.insertAll(bundle.expenseEntries.map { it.copy(id = 0L, vehicleId = vId) })
                }
                bundle.reminders.forEach { r ->
                    reminderDao.insert(r.copy(id = 0L, vehicleId = vId))
                }
            }
            firstId
        }

    suspend fun clearAllData() = vehicleDao.deleteAll()

    suspend fun seedDemoData(): Long = database.withTransaction {
        val now = System.currentTimeMillis()
        val dayMs = 86_400_000L

        val civicId = vehicleDao.insert(
            Vehicle(
                name = "Honda Civic RS",
                brand = "honda",
                modelKey = "honda_civic",
                makeModel = "Honda Civic 1.5 Turbo",
                licensePlate = "กข 4521 กรุงเทพฯ",
                year = 2023,
                fuelType = FuelType.GASOHOL_95,
                tankCapacityLiters = 47.0,
                initialOdometerKm = 21_800.0,
                colorHex = 0xFF0D6E5B,
                notes = "รถใช้งานประจำวัน / Daily commute",
                createdAt = now - 150 * dayMs
            )
        )

        val fortunerId = vehicleDao.insert(
            Vehicle(
                name = "Toyota Fortuner",
                brand = "toyota",
                modelKey = "toyota_fortuner",
                makeModel = "Toyota Fortuner Legender 2.4",
                licensePlate = "ขค 8890 กรุงเทพฯ",
                year = 2022,
                fuelType = FuelType.DIESEL_B7,
                tankCapacityLiters = 80.0,
                initialOdometerKm = 52_000.0,
                colorHex = 0xFF1565C0,
                notes = "รถครอบครัว เดินทางต่างจังหวัด / Family SUV",
                createdAt = now - 149 * dayMs
            )
        )

        // Honda Civic Fuel Logs spanning 5 months so the monthly trend line chart looks rich
        val civicFuels = listOf(
            FuelEntry(
                vehicleId = civicId,
                timestamp = now - 135 * dayMs,
                odometerKm = 21_900.0,
                liters = 39.0,
                pricePerLiter = 37.45,
                totalCost = 1460.55,
                fuelType = FuelType.GASOHOL_95,
                isFullTank = true,
                stationName = "PTT Station",
                notes = "เติมเต็มถังเริ่มต้น"
            ),
            FuelEntry(
                vehicleId = civicId,
                timestamp = now - 115 * dayMs,
                odometerKm = 22_440.0,
                liters = 37.8,
                pricePerLiter = 37.25,
                totalCost = 1408.05,
                fuelType = FuelType.GASOHOL_95,
                isFullTank = true,
                stationName = "Bangchak"
            ),
            FuelEntry(
                vehicleId = civicId,
                timestamp = now - 88 * dayMs,
                odometerKm = 23_010.0,
                liters = 38.2,
                pricePerLiter = 36.95,
                totalCost = 1411.49,
                fuelType = FuelType.GASOHOL_95,
                isFullTank = true,
                stationName = "PTT Station",
                notes = "เดินทางต่างจังหวัด"
            ),
            FuelEntry(
                vehicleId = civicId,
                timestamp = now - 62 * dayMs,
                odometerKm = 23_590.0,
                liters = 36.5,
                pricePerLiter = 36.85,
                totalCost = 1345.03,
                fuelType = FuelType.GASOHOL_95,
                isFullTank = true,
                stationName = "Shell"
            ),
            FuelEntry(
                vehicleId = civicId,
                timestamp = now - 35 * dayMs,
                odometerKm = 24_150.0,
                liters = 37.0,
                pricePerLiter = 36.85,
                totalCost = 1363.45,
                fuelType = FuelType.GASOHOL_95,
                isFullTank = true,
                stationName = "PTT Station"
            ),
            FuelEntry(
                vehicleId = civicId,
                timestamp = now - 26 * dayMs,
                odometerKm = 24_710.0,
                liters = 36.2,
                pricePerLiter = 36.55,
                totalCost = 1323.11,
                fuelType = FuelType.GASOHOL_95,
                isFullTank = true,
                stationName = "Bangchak",
                notes = "ขับในเมือง + ทางด่วน"
            ),
            FuelEntry(
                vehicleId = civicId,
                timestamp = now - 18 * dayMs,
                odometerKm = 25_030.0,
                liters = 18.0,
                pricePerLiter = 37.15,
                totalCost = 668.70,
                fuelType = FuelType.GASOHOL_95,
                isFullTank = false,
                stationName = "Shell",
                notes = "เติมบางส่วน"
            ),
            FuelEntry(
                vehicleId = civicId,
                timestamp = now - 11 * dayMs,
                odometerKm = 25_540.0,
                liters = 34.4,
                pricePerLiter = 36.95,
                totalCost = 1271.08,
                fuelType = FuelType.GASOHOL_95,
                isFullTank = true,
                stationName = "PTT Station",
                notes = "เดินทางไปหัวหิน"
            ),
            FuelEntry(
                vehicleId = civicId,
                timestamp = now - 3 * dayMs,
                odometerKm = 26_120.0,
                liters = 35.8,
                pricePerLiter = 36.45,
                totalCost = 1304.91,
                fuelType = FuelType.GASOHOL_95,
                isFullTank = true,
                stationName = "Bangchak"
            )
        )
        civicFuels.forEach { fuelEntryDao.insert(it) }

        // Honda Civic Other Expenses
        val civicExpenses = listOf(
            ExpenseEntry(
                vehicleId = civicId,
                timestamp = now - 28 * dayMs,
                title = "เช็กระยะ 25,000 กม. / เปลี่ยนน้ำมันเครื่อง",
                category = ExpenseCategory.MAINTENANCE,
                amount = 3_450.0,
                odometerKm = 24_680.0,
                vendor = "ศูนย์บริการ Honda",
                notes = "เปลี่ยนน้ำมันเครื่องสังเคราะห์แท้ + ไส้กรอง"
            ),
            ExpenseEntry(
                vehicleId = civicId,
                timestamp = now - 20 * dayMs,
                title = "เติมเงิน Easy Pass ทางด่วน",
                category = ExpenseCategory.TOLL,
                amount = 1_000.0,
                odometerKm = 24_950.0,
                vendor = "EXAT Easy Pass"
            ),
            ExpenseEntry(
                vehicleId = civicId,
                timestamp = now - 9 * dayMs,
                title = "ล้างสีดูดฝุ่น + เคลือบแว็กซ์",
                category = ExpenseCategory.CAR_WASH,
                amount = 450.0,
                vendor = "Auto Spa Wash"
            ),
            ExpenseEntry(
                vehicleId = civicId,
                timestamp = now - 45 * dayMs,
                title = "ต่อประกันภัยชั้น 1 + พ.ร.บ.",
                category = ExpenseCategory.INSURANCE,
                amount = 18_500.0,
                vendor = "วิริยะประกันภัย"
            )
        )
        civicExpenses.forEach { expenseEntryDao.insert(it) }

        // Honda Civic Reminders
        val civicReminders = listOf(
            ReminderEntry(
                vehicleId = civicId,
                title = "ต่อภาษีรถยนต์ + พ.ร.บ. ประจำปี",
                type = ReminderType.TAX_PRB,
                dueDateMillis = now + 10 * dayMs,
                repeatMonths = 12,
                notes = "เตรียมเล่มทะเบียนและใบตรวจสภาพรถ (ถ้าเกิน 7 ปี)"
            ),
            ReminderEntry(
                vehicleId = civicId,
                title = "เช็กระยะ 30,000 กม. / เปลี่ยนน้ำมันเครื่อง",
                type = ReminderType.OIL_CHANGE,
                dueDateMillis = now + 90 * dayMs,
                dueOdometerKm = 30_000.0,
                repeatMonths = 6,
                repeatKm = 10_000.0,
                notes = "นัดหมายศูนย์ Honda ล่วงหน้า"
            ),
            ReminderEntry(
                vehicleId = civicId,
                title = "สลับยางและถ่วงล้อ",
                type = ReminderType.TIRES,
                dueOdometerKm = 26_500.0,
                repeatKm = 10_000.0,
                notes = "ใกล้ถึงรอบสลับยาง"
            )
        )
        civicReminders.forEach { reminderDao.insert(it) }

        // Toyota Fortuner Fuel Logs
        val fortunerFuels = listOf(
            FuelEntry(
                vehicleId = fortunerId,
                timestamp = now - 70 * dayMs,
                odometerKm = 52_100.0,
                liters = 62.0,
                pricePerLiter = 32.94,
                totalCost = 2042.28,
                fuelType = FuelType.DIESEL_B7,
                isFullTank = true,
                stationName = "PTT Station"
            ),
            FuelEntry(
                vehicleId = fortunerId,
                timestamp = now - 42 * dayMs,
                odometerKm = 52_840.0,
                liters = 60.5,
                pricePerLiter = 32.94,
                totalCost = 1992.87,
                fuelType = FuelType.DIESEL_B7,
                isFullTank = true,
                stationName = "PT Station",
                notes = "ทริปเขาใหญ่"
            ),
            FuelEntry(
                vehicleId = fortunerId,
                timestamp = now - 12 * dayMs,
                odometerKm = 53_560.0,
                liters = 58.2,
                pricePerLiter = 32.94,
                totalCost = 1917.11,
                fuelType = FuelType.DIESEL_B7,
                isFullTank = true,
                stationName = "Bangchak"
            )
        )
        fortunerFuels.forEach { fuelEntryDao.insert(it) }

        // Toyota Fortuner Expenses & Reminders
        expenseEntryDao.insert(
            ExpenseEntry(
                vehicleId = fortunerId,
                timestamp = now - 22 * dayMs,
                title = "ต่อภาษีรถยนต์ประจำปี",
                category = ExpenseCategory.TAX_REGISTRATION,
                amount = 4_820.0,
                vendor = "กรมการขนส่งทางบก"
            )
        )
        expenseEntryDao.insert(
            ExpenseEntry(
                vehicleId = fortunerId,
                timestamp = now - 10 * dayMs,
                title = "สลับยาง + ถ่วงล้อ",
                category = ExpenseCategory.TIRES_BATTERY,
                amount = 800.0,
                odometerKm = 53_100.0,
                vendor = "B-Quik"
            )
        )
        reminderDao.insert(
            ReminderEntry(
                vehicleId = fortunerId,
                title = "ต่อประกันภัยชั้น 1",
                type = ReminderType.INSURANCE,
                dueDateMillis = now + 25 * dayMs,
                repeatMonths = 12,
                notes = "เช็กเบี้ยต่ออายุล่วงหน้า"
            )
        )

        return@withTransaction civicId
    }
}
