package com.fuellog.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class PeriodFilterTest {

    @Test
    fun `monthly filter matches only timestamps inside selected month and steps across year boundary`() {
        val jan2026 = PeriodFilter(mode = PeriodMode.MONTHLY, year = 2026, month = Calendar.JANUARY)
        val dec2025 = jan2026.stepPrevious()
        assertEquals(2025, dec2025.year)
        assertEquals(Calendar.DECEMBER, dec2025.month)

        val backToJan = dec2025.stepNext()
        assertEquals(2026, backToJan.year)
        assertEquals(Calendar.JANUARY, backToJan.month)

        val insideJan = Calendar.getInstance().apply { set(2026, Calendar.JANUARY, 15, 12, 0, 0) }.timeInMillis
        val outsideFeb = Calendar.getInstance().apply { set(2026, Calendar.FEBRUARY, 1, 0, 1, 0) }.timeInMillis

        assertTrue(jan2026.matches(insideJan))
        assertFalse(jan2026.matches(outsideFeb))
    }

    @Test
    fun `yearly filter matches entire selected calendar year`() {
        val y2026 = PeriodFilter(mode = PeriodMode.YEARLY, year = 2026)
        val inside = Calendar.getInstance().apply { set(2026, Calendar.DECEMBER, 31, 23, 59, 0) }.timeInMillis
        val outside = Calendar.getInstance().apply { set(2025, Calendar.DECEMBER, 31, 23, 59, 0) }.timeInMillis

        assertTrue(y2026.matches(inside))
        assertFalse(y2026.matches(outside))
        assertEquals(2025, y2026.stepPrevious().year)
        assertEquals(2027, y2026.stepNext().year)
    }
}
