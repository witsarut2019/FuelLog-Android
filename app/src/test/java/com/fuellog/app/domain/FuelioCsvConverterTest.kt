package com.fuellog.app.domain

import com.fuellog.app.data.model.ExpenseCategory
import com.fuellog.app.data.model.ExpenseEntry
import com.fuellog.app.data.model.FuelEntry
import com.fuellog.app.data.model.FuelType
import com.fuellog.app.data.model.Vehicle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FuelioCsvConverterTest {

    @Test
    fun `export and re-import Fuelio CSV preserves vehicle, fuel logs, and expenses`() {
        val vehicle = Vehicle(
            id = 1,
            name = "Honda Civic RS",
            makeModel = "Honda Civic",
            licensePlate = "กข 4521",
            year = 2023,
            fuelType = FuelType.GASOHOL_95,
            tankCapacityLiters = 47.0,
            notes = "Daily car, Bangkok"
        )
        val fuelEntries = listOf(
            FuelEntry(
                id = 1,
                vehicleId = 1,
                timestamp = 1_760_000_000_000L,
                odometerKm = 24_000.0,
                liters = 38.5,
                pricePerLiter = 36.85,
                totalCost = 1418.73,
                fuelType = FuelType.GASOHOL_95,
                isFullTank = true,
                stationName = "PTT Station",
                notes = "First fill, highway"
            ),
            FuelEntry(
                id = 2,
                vehicleId = 1,
                timestamp = 1_761_000_000_000L,
                odometerKm = 24_580.0,
                liters = 36.0,
                pricePerLiter = 36.50,
                totalCost = 1314.0,
                fuelType = FuelType.E20,
                isFullTank = false,
                isMissedPrevious = true,
                stationName = "Bangchak",
                notes = "Partial fill"
            )
        )
        val expenses = listOf(
            ExpenseEntry(
                id = 1,
                vehicleId = 1,
                timestamp = 1_760_500_000_000L,
                title = "Oil Change 25k",
                category = ExpenseCategory.MAINTENANCE,
                amount = 3450.0,
                odometerKm = 24_300.0,
                vendor = "Honda Service",
                notes = "Synthetic oil"
            )
        )

        val computed = FuelCalculator.computeFuelLogs(fuelEntries)
        val csv = FuelioCsvConverter.exportVehicleToCsv(vehicle, computed, expenses)

        assertTrue(csv.contains("## Vehicle"))
        assertTrue(csv.contains("## Log"))
        assertTrue(csv.contains("## CostCategories"))
        assertTrue(csv.contains("## Costs"))

        val imported = FuelioCsvConverter.importFromCsv(csv)
        assertEquals("Honda Civic RS", imported.vehicle.name)
        assertEquals("กข 4521", imported.vehicle.licensePlate)
        assertEquals(2023, imported.vehicle.year)
        assertEquals(FuelType.GASOHOL_95, imported.vehicle.fuelType)
        assertEquals(47.0, imported.vehicle.tankCapacityLiters!!, 0.01)

        assertEquals(2, imported.fuelEntries.size)
        val firstImported = imported.fuelEntries.first { it.odometerKm == 24_000.0 }
        assertEquals(38.5, firstImported.liters, 0.01)
        assertEquals("PTT Station", firstImported.stationName)
        assertEquals("First fill, highway", firstImported.notes)
        assertTrue(firstImported.isFullTank)

        val secondImported = imported.fuelEntries.first { it.odometerKm == 24_580.0 }
        assertEquals(FuelType.E20, secondImported.fuelType)
        assertFalse(secondImported.isFullTank)
        assertTrue(secondImported.isMissedPrevious)

        assertEquals(1, imported.expenseEntries.size)
        val exp = imported.expenseEntries.first()
        assertEquals("Oil Change 25k", exp.title)
        assertEquals(ExpenseCategory.MAINTENANCE, exp.category)
        assertEquals(3450.0, exp.amount, 0.01)
        assertEquals("Honda Service", exp.vendor)
        assertEquals("Synthetic oil", exp.notes)
    }

    @Test
    fun `imports real Fuelio export format with 22-col vehicle, numeric fuel types, Thai text, and extra sections`() {
        val realFuelioSample = """
            "## Vehicle"
            "Name","Description","DistUnit","FuelUnit","ConsumptionUnit","ImportCSVDateFormat","VIN","Insurance","Plate","Make","Model","Year","TankCount","Tank1Type","Tank2Type","Active","Tank1Capacity","Tank2Capacity","FuelUnitTank2","FuelConsumptionTank2","guid","lastupdated"
            "My Car Mazda2","Description","0","0","3","yyyy-MM-dd","","","","","",,"1","100","0","1","35.0","0.0","0","0","5e3e0285-b950-494e-9f36-01cd7039b066","1797515056026"
            "## Log"
            "Data","Odo (km)","Fuel (litres)","Full","Price (optional)","km/l (optional)","latitude (optional)","longitude (optional)","City (optional)","Notes (optional)","Missed","TankNumber","FuelType","VolumePrice","StationID (optional)","ExcludeDistance","UniqueId","TankCalc","Weather","guid","lastupdated"
            "2026-12-15 08:40","151780.0","24.283","1","720.0","14.83","0.0","0.0",,"","0","1","121","29.65","0","0.0","194","0.0",,"e235a82f","1797298871035"
            "2026-12-01 19:16","151085.0","24.807","1","930.0","13.42","13.8464","100.64725","กรุงเทพมหานคร - Caltex รามอินทรา","","0","1","110","37.49","462055","0.0","192","0.0",,"6ec9f889","1797298871036"
            "2024-02-24 12:09","88140.0","24.409","1","930.0",,"0.0","0.0",,"","0","1","0","38.1","0","0.0","122","0.0","","4ef21b88","1797298871057"
            "## CostCategories"
            "CostTypeID","Name","priority","color","guid","lastupdated"
            "2","Maintenance","0","","60183b98","1797515056047"
            "6","Wash","0","","475b65a1","1797515056047"
            "7","Tolls","0","","4987dab4","1797515056047"
            "31","Insurance","0","","f034f859","1797515056047"
            "## Costs"
            "CostTitle","Date","Odo","CostTypeID","Notes","Cost","flag","idR","read","RemindOdo","RemindDate","isTemplate","RepeatOdo","RepeatMonths","isIncome","UniqueId","guid","lastupdated"
            "เช็ครอบ 160000","2026-12-04 16:14","151085","2","แบตเตอรี่ 2125 บาท","9995.94","0","0","1","0","2011-01-01","0","0","0","0","127","c4585c4a","1796375790846"
            "easypass","2026-11-30 18:27","0","7","","1000.0","0","0","1","0","2011-01-01","0","0","0","0","126","5100f1a6","1796038062604"
            "ประกันรถยนต์","2026-09-21 20:20","0","31","","11328.0","0","0","1","0","2011-01-01","0","0","0","0","128","5d3d7df0","1797513657334"
            "ล้างรถ","2026-04-06 18:24","0","6","","220.0","0","0","1","0","2011-01-01","0","0","0","0","101","65e2d912","1797515056049"
            "## Pictures"
            "Filename","Note","Type","target_id","guid","lastupdated"
            "JPEG_20261204_161546.jpg",,"2","127","28715c82","1796375790854"
            "## Category"
            "IdCategory","Name","guid","lastupdated"
            "1","เอกชน","4ed3f774","1797515056053"
        """.trimIndent()

        val imported = FuelioCsvConverter.importFromCsv(realFuelioSample)

        assertEquals("My Car Mazda2", imported.vehicle.name)
        assertEquals("mazda", imported.vehicle.brand)
        assertEquals("mazda_2", imported.vehicle.modelKey)
        assertEquals(35.0, imported.vehicle.tankCapacityLiters!!, 0.01)
        assertEquals(FuelType.GASOHOL_95, imported.vehicle.fuelType)

        assertEquals(3, imported.fuelEntries.size)
        assertEquals(FuelType.E20, imported.fuelEntries[0].fuelType)
        assertEquals(24.283, imported.fuelEntries[0].liters, 0.001)
        assertEquals("กรุงเทพมหานคร - Caltex รามอินทรา", imported.fuelEntries[1].stationName)
        assertEquals(FuelType.GASOHOL_95, imported.fuelEntries[2].fuelType) // code 0 -> vehicle default

        assertEquals(4, imported.expenseEntries.size)
        val service = imported.expenseEntries[0]
        assertEquals("เช็ครอบ 160000", service.title)
        assertEquals(ExpenseCategory.MAINTENANCE, service.category)
        assertEquals(151_085.0, service.odometerKm!!, 0.01)
        assertEquals("แบตเตอรี่ 2125 บาท", service.notes)

        val easypass = imported.expenseEntries[1]
        assertEquals(ExpenseCategory.TOLL, easypass.category)
        assertNull(easypass.odometerKm) // "0" -> null

        val insurance = imported.expenseEntries[2]
        assertEquals(ExpenseCategory.INSURANCE, insurance.category)
        assertEquals(11_328.0, insurance.amount, 0.01)

        val wash = imported.expenseEntries[3]
        assertEquals(ExpenseCategory.CAR_WASH, wash.category)
    }

    @Test
    fun `sanitizeCsvCell neutralizes spreadsheet formula injection without corrupting numbers or headers`() {
        assertEquals("'=CMD|' /C calc'!A0", FuelioCsvConverter.sanitizeCsvCell("=CMD|' /C calc'!A0"))
        assertEquals("'@SUM(A1:A5)", FuelioCsvConverter.sanitizeCsvCell("@SUM(A1:A5)"))
        assertEquals("'+HYPERLINK(\"http://evil\")", FuelioCsvConverter.sanitizeCsvCell("+HYPERLINK(\"http://evil\")"))
        assertEquals("## Vehicle", FuelioCsvConverter.sanitizeCsvCell("## Vehicle"))
        assertEquals("151780.0", FuelioCsvConverter.sanitizeCsvCell("151780.0"))
        assertEquals("-42.5", FuelioCsvConverter.sanitizeCsvCell("-42.5"))
    }
}
