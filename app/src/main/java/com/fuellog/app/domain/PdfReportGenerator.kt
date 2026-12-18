package com.fuellog.app.domain

import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.fuellog.app.data.model.ExpenseEntry
import com.fuellog.app.data.model.Vehicle
import java.io.OutputStream
import java.text.DecimalFormat
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Generates a clean A4 PDF summary report (Vehicle info, period metrics, category breakdown,
 * and recent fuel + expense tables) using Android's native PdfDocument API.
 */
object PdfReportGenerator {

    private const val PAGE_WIDTH = 595   // A4 at 72 dpi
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 36f

    private val numFmt = DecimalFormat("#,##0.00")
    private val intFmt = DecimalFormat("#,##0")
    private val dateFmt = DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.US)

    fun writeReportPdf(
        outputStream: OutputStream,
        vehicle: Vehicle,
        periodLabel: String,
        summary: VehicleSummary,
        fuelLogs: List<ComputedFuelLog>,
        expenses: List<ExpenseEntry>,
        isTh: Boolean
    ) {
        val doc = PdfDocument()
        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
        var canvas = page.canvas
        var y = MARGIN + 16f

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F766E")
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#111827")
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1F2937")
            textSize = 10.5f
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#6B7280")
            textSize = 9.5f
        }
        val linePaint = Paint().apply {
            color = Color.parseColor("#E5E7EB")
            strokeWidth = 1f
        }
        val cardBgPaint = Paint().apply {
            color = Color.parseColor("#F3F4F6")
        }

        fun ensureSpace(neededHeight: Float) {
            if (y + neededHeight > PAGE_HEIGHT - MARGIN) {
                doc.finishPage(page)
                pageNum++
                page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
                canvas = page.canvas
                y = MARGIN + 16f
            }
        }

        val isEv = vehicle.fuelType.isElectric
        val volUnit = if (isEv) "kWh" else (if (isTh) "ลิตร" else "L")
        val effUnit = if (isEv) (if (isTh) "กม./kWh" else "km/kWh") else (if (isTh) "กม./ลิตร" else "km/L")

        // Header
        canvas.drawText(
            if (isTh) "FuelLog — รายงานสรุปค่าใช้จ่ายรถยนต์" else "FuelLog — Vehicle Expense Report",
            MARGIN,
            y,
            titlePaint
        )
        y += 18f
        canvas.drawText(
            "${vehicle.name} ${if (vehicle.licensePlate.isNotBlank()) "(${vehicle.licensePlate})" else ""}  •  ${if (isTh) "ช่วงเวลา" else "Period"}: $periodLabel",
            MARGIN,
            y,
            mutedPaint
        )
        y += 14f
        canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, linePaint)
        y += 18f

        // Summary Box
        canvas.drawRoundRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 76f, 8f, 8f, cardBgPaint)
        val col1 = MARGIN + 14f
        val col2 = MARGIN + 190f
        val col3 = MARGIN + 370f
        val row1Y = y + 20f
        val row2Y = y + 36f
        val row3Y = y + 54f
        val row4Y = y + 68f

        canvas.drawText(if (isTh) "ค่าใช้จ่ายรวม" else "Grand Total", col1, row1Y, mutedPaint)
        canvas.drawText("฿${numFmt.format(summary.grandTotalCost)}", col1, row2Y, sectionPaint)

        canvas.drawText(if (isTh) "ค่าน้ำมัน / ไฟฟ้า" else "Fuel / Energy", col2, row1Y, mutedPaint)
        canvas.drawText("฿${numFmt.format(summary.totalFuelCost)}", col2, row2Y, sectionPaint)

        canvas.drawText(if (isTh) "ค่าใช้จ่ายอื่นๆ" else "Other Expenses", col3, row1Y, mutedPaint)
        canvas.drawText("฿${numFmt.format(summary.totalOtherExpenses)}", col3, row2Y, sectionPaint)

        canvas.drawText(if (isTh) "อัตราสิ้นเปลืองเฉลี่ย" else "Avg Efficiency", col1, row3Y, mutedPaint)
        canvas.drawText(
            summary.avgKmPerLiter?.let { "${numFmt.format(it)} $effUnit" } ?: "—",
            col1,
            row4Y,
            bodyPaint
        )

        canvas.drawText(if (isTh) "ระยะทางรวม" else "Total Distance", col2, row3Y, mutedPaint)
        canvas.drawText("${intFmt.format(summary.totalDistanceKm)} km", col2, row4Y, bodyPaint)

        canvas.drawText(if (isTh) "ปริมาณรวม" else "Total Volume", col3, row3Y, mutedPaint)
        canvas.drawText("${numFmt.format(summary.totalLiters)} $volUnit (${summary.fuelFillCount})", col3, row4Y, bodyPaint)

        y += 96f

        // Fuel Logs Section
        if (fuelLogs.isNotEmpty()) {
            ensureSpace(40f)
            canvas.drawText(
                if (isTh) "ประวัติการเติมน้ำมัน / ชาร์จไฟ (${fuelLogs.size} รายการ)" else "Fuel / Energy Logs (${fuelLogs.size})",
                MARGIN,
                y,
                sectionPaint
            )
            y += 14f
            canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, linePaint)
            y += 14f

            fuelLogs.take(40).forEach { log ->
                ensureSpace(18f)
                val e = log.entry
                val dt = formatDate(e.timestamp)
                val eff = log.kmPerLiter?.let { "${numFmt.format(it)} $effUnit" } ?: "—"
                val station = e.stationName.take(22)
                canvas.drawText(dt, MARGIN, y, bodyPaint)
                canvas.drawText("${intFmt.format(e.odometerKm)} km", MARGIN + 72f, y, bodyPaint)
                canvas.drawText("${numFmt.format(e.liters)} $volUnit", MARGIN + 150f, y, bodyPaint)
                canvas.drawText("฿${numFmt.format(e.totalCost)}", MARGIN + 235f, y, bodyPaint)
                canvas.drawText(eff, MARGIN + 315f, y, bodyPaint)
                canvas.drawText(station, MARGIN + 410f, y, mutedPaint)
                y += 16f
            }
            y += 10f
        }

        // Expenses Section
        if (expenses.isNotEmpty()) {
            ensureSpace(40f)
            canvas.drawText(
                if (isTh) "รายการค่าใช้จ่ายอื่นๆ (${expenses.size} รายการ)" else "Other Expenses (${expenses.size})",
                MARGIN,
                y,
                sectionPaint
            )
            y += 14f
            canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, linePaint)
            y += 14f

            expenses.take(40).forEach { exp ->
                ensureSpace(18f)
                val dt = formatDate(exp.timestamp)
                val catLabel = if (isTh) exp.category.thLabel else exp.category.enLabel
                canvas.drawText(dt, MARGIN, y, bodyPaint)
                canvas.drawText(exp.title.take(26), MARGIN + 72f, y, bodyPaint)
                canvas.drawText(catLabel.take(20), MARGIN + 250f, y, mutedPaint)
                canvas.drawText("฿${numFmt.format(exp.amount)}", MARGIN + 430f, y, bodyPaint)
                y += 16f
            }
        }

        doc.finishPage(page)
        doc.writeTo(outputStream)
        doc.close()
    }

    private fun formatDate(millis: Long): String {
        return Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate().format(dateFmt)
    }
}
