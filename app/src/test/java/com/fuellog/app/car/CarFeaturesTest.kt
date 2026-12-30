package com.fuellog.app.car

import com.fuellog.app.data.model.FuelType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CarFeaturesTest {

    @Test
    fun voiceParser_parsesThaiSpokenNumbersAndGasohol95() {
        val parsed = VoiceFuelCommandParser.parse("เติมแก๊สโซฮอล์ 95 หนึ่งพันบาท ปตท")
        assertEquals(FuelType.GASOHOL_95, parsed.fuelType)
        assertEquals(1000.0, parsed.totalCostThb ?: 0.0, 0.01)
        assertEquals("PTT Station", parsed.stationName)
        assertTrue(parsed.hasActionableAmount)
    }

    @Test
    fun voiceParser_parsesDieselCostAndOdometer() {
        val parsed = VoiceFuelCommandParser.parse("เติมดีเซล 800 บาท 45200 กม บางจาก")
        assertEquals(FuelType.DIESEL_B7, parsed.fuelType)
        assertEquals(800.0, parsed.totalCostThb ?: 0.0, 0.01)
        assertEquals(45200.0, parsed.odometerKm ?: 0.0, 0.01)
        assertEquals("Bangchak", parsed.stationName)
    }

    @Test
    fun voiceParser_parsesEvChargingKwhAndCost() {
        val parsed = VoiceFuelCommandParser.parse("ชาร์จไฟ 350 บาท 42 หน่วย")
        assertEquals(FuelType.EV, parsed.fuelType)
        assertEquals(350.0, parsed.totalCostThb ?: 0.0, 0.01)
        assertEquals(42.0, parsed.litersOrKwh ?: 0.0, 0.01)
    }

    @Test
    fun obd2Parser_parsesStandardMode01Pids() {
        assertEquals(1726, Obd2Parser.parseRpm("41 0C 1A F8 >"))
        assertEquals(60, Obd2Parser.parseSpeedKmh("41 0D 3C >"))
        assertEquals(83, Obd2Parser.parseCoolantTempC("41 05 7B >"))
        assertEquals(50, Obd2Parser.parseFuelLevelPercent("41 2F 80 >"))
        assertEquals(14.2, Obd2Parser.parseBatteryVoltage("14.2V\r>") ?: 0.0, 0.01)
        // 0x0006D600 = 448000 -> 44800.0 km
        assertEquals(44800.0, Obd2Parser.parseOdometerKm("41 A6 00 06 D6 00 >") ?: 0.0, 0.01)
    }

    @Test
    fun obd2Parser_decodesMode03DtcCodesAndThaiDescriptions() {
        val codes = Obd2Parser.parseDtcCodes("43 01 33 03 01 00 00 >")
        assertEquals(listOf("P0133", "P0301"), codes)
        val info = Obd2Parser.describeDtc("P0133")
        assertNotNull(info)
        assertTrue(info.titleTh.contains("O2"))
        assertEquals(DtcSeverity.WARNING, info.severity)

        val evDtc = Obd2Parser.describeDtc("P0A80")
        assertEquals(DtcSeverity.CRITICAL, evDtc.severity)
        assertTrue(evDtc.titleTh.contains("Hybrid/EV"))
    }
}
