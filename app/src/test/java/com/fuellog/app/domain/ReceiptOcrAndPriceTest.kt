package com.fuellog.app.domain

import com.fuellog.app.data.model.FuelType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class ReceiptOcrAndPriceTest {

    @Test
    fun `ReceiptOcrParser extracts PTT station, liters, unit price, and total from Thai receipt`() {
        val sampleReceipt = """
            PTT STATION RATCHADA
            TAX INVOICE (ABB)
            GASOHOL 95
            QTY: 34.50 L
            UNIT PRICE: 35.85
            TOTAL AMOUNT: 1,236.83 THB
        """.trimIndent()

        val parsed = ReceiptOcrParser.parse(sampleReceipt)
        assertEquals("PTT Station", parsed.stationName)
        assertEquals(34.50, parsed.liters!!, 0.01)
        assertEquals(35.85, parsed.pricePerLiter!!, 0.01)
        assertEquals(1236.83, parsed.totalCost!!, 0.01)
    }

    @Test
    fun `ReceiptOcrParser computes missing pricePerLiter when total and liters are present`() {
        val slip = """
            BANGCHAK CORPORATION
            Volume 30.00 Litres
            Grand Total 1,050.00 Baht
        """.trimIndent()

        val parsed = ReceiptOcrParser.parse(slip)
        assertEquals("Bangchak", parsed.stationName)
        assertEquals(30.0, parsed.liters!!, 0.01)
        assertEquals(1050.0, parsed.totalCost!!, 0.01)
        assertEquals(35.0, parsed.pricePerLiter!!, 0.01)
    }

    @Test
    fun `ThaiFuelPriceService parses Bangchak JSON payload accurately`() {
        val json = """
            [{
              "OilDateNow": "19/12/2569",
              "OilPriceDate": "19/12/2569",
              "OilList": "[{\"OilName\":\"แก๊สโซฮอล์ 95 S EVO\",\"PriceToday\":35.85,\"PriceTomorrow\":35.55,\"PriceDifTomorrow\":-0.30},{\"OilName\":\"ไฮดีเซล S\",\"PriceToday\":32.94,\"PriceTomorrow\":32.94,\"PriceDifTomorrow\":0.0}]"
            }]
        """.trimIndent()

        val board = ThaiFuelPriceService.parseBangchakJson(json)
        assertNotNull(board)
        assertEquals(2, board!!.items.size)
        assertEquals(35.85, ThaiFuelPriceService.priceForFuelType(board, FuelType.GASOHOL_95)!!, 0.001)
        assertEquals(32.94, ThaiFuelPriceService.priceForFuelType(board, FuelType.DIESEL_B7)!!, 0.001)
        assertEquals(-0.30, board.items[0].diffTomorrow, 0.001)
    }

    @Test
    fun `ReceiptOcrParser solves Thai-only receipt with no English keywords via math triplet`() {
        // Simulates Latin OCR output on a Thai-only receipt where Thai words were dropped
        val rawNumbersOnly = """
            19/12/2569 14:25
            34.500
            35.85
            1,236.83
        """.trimIndent()

        val parsed = ReceiptOcrParser.parse(rawNumbersOnly)
        assertEquals(35.85, parsed.pricePerLiter!!, 0.01)
        assertEquals(34.50, parsed.liters!!, 0.01)
        assertEquals(1236.83, parsed.totalCost!!, 0.01)
    }

    @Test
    fun `ReceiptOcrParser extracts transfer amount from Thai bank slip ignoring 0_00 fee and ref id`() {
        val bankSlip = """
            K+
            19/12/2569 08:42
            014251143200912345
            1,000.00
            0.00
        """.trimIndent()

        val parsed = ReceiptOcrParser.parse(bankSlip)
        assertEquals(1000.0, parsed.totalCost!!, 0.01)
    }

    @Test
    fun `CarCatalog resolves popular Thai EV models cleanly`() {
        val deepal = com.fuellog.app.data.model.CarCatalog.detectModelFromText("Deepal S07")
        val ora = com.fuellog.app.data.model.CarCatalog.detectModelFromText("ORA Good Cat")
        val aion = com.fuellog.app.data.model.CarCatalog.detectModelFromText("AION Y Plus")
        val volvo = com.fuellog.app.data.model.CarCatalog.detectModelFromText("Volvo EX30")
        assertNotNull(deepal)
        assertNotNull(ora)
        assertNotNull(aion)
        assertNotNull(volvo)
        assertEquals(FuelType.EV, deepal!!.defaultFuelType)
        assertEquals(FuelType.EV, ora!!.defaultFuelType)
    }
}
