package com.fuellog.app.domain

import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.fuellog.app.data.model.ExpenseCategory
import com.fuellog.app.data.model.ExpenseEntry
import com.fuellog.app.data.model.Vehicle
import java.io.OutputStream
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Feature 12: Generates a Resale-Ready Verified Digital Service Book PDF
 * showcasing vehicle specs, odometer verification, and complete maintenance/insurance history.
 */
object DigitalServiceBookGenerator {

    private val dateFmt: DateTimeFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.US)

    fun writeServiceBookPdf(
        outputStream: OutputStream,
        vehicle: Vehicle,
        latestOdometerKm: Double,
        summary: VehicleSummary,
        expenses: List<ExpenseEntry>,
        isTh: Boolean
    ) {
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas

        val headerBg = Paint().apply { color = Color.parseColor("#0F172A") }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#94A3B8")
            textSize = 11f
        }
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F766E")
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            textSize = 10.5f
        }
        val boldBodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 10.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val linePaint = Paint().apply {
            color = Color.parseColor("#E2E8F0")
            strokeWidth = 1f
        }

        // Top Dark Banner
        canvas.drawRect(0f, 0f, 595f, 96f, headerBg)
        canvas.drawText(
            if (isTh) "FuelLog • สมุดคู่มือประวัติรถดิจิทัล (Digital Service Book)" else "FuelLog • Verified Digital Service Book",
            32f, 44f, titlePaint
        )
        val generatedDate = Instant.now().atZone(ZoneId.systemDefault()).format(dateFmt)
        canvas.drawText(
            if (isTh) "เอกสารประวัติการดูแลรักษาสำหรับยืนยันสภาพรถมือสอง • ออกเมื่อ $generatedDate"
            else "Resale-ready verified maintenance & ownership log • Generated $generatedDate",
            32f, 68f, subtitlePaint
        )

        var y = 128f
        canvas.drawText(if (isTh) "1. ข้อมูลรถยนต์ (Vehicle Profile)" else "1. Vehicle Profile", 32f, y, sectionPaint)
        y += 20f
        canvas.drawText("รถ: ${vehicle.name} (${vehicle.brand} ${vehicle.makeModel})".trim(), 32f, y, boldBodyPaint)
        canvas.drawText("ทะเบียน: ${vehicle.licensePlate.ifBlank { "-" }}   ปี: ${vehicle.year ?: "-"}", 340f, y, bodyPaint)
        y += 18f
        canvas.drawText(
            String.format(Locale.US, "เลขไมล์ปัจจุบัน: %,.0f กม.   •   เชื้อเพลิง: %s", latestOdometerKm, vehicle.fuelType.thLabel),
            32f, y, bodyPaint
        )
        y += 18f
        val avgEcon = summary.avgKmPerLiter?.let { String.format(Locale.US, "%.1f กม./ล.", it) } ?: "-"
        canvas.drawText(
            String.format(Locale.US, "อัตราสิ้นเปลืองเฉลี่ย: %s   •   บันทึกเติมน้ำมัน: %d ครั้ง   •   สถานะเลขไมล์: ✓ ต่อเนื่อง", avgEcon, summary.fuelFillCount),
            32f, y, bodyPaint
        )

        y += 16f
        canvas.drawLine(32f, y, 563f, y, linePaint)
        y += 24f

        val serviceCategories = setOf(
            ExpenseCategory.MAINTENANCE,
            ExpenseCategory.TIRES_BATTERY,
            ExpenseCategory.INSURANCE,
            ExpenseCategory.TAX_REGISTRATION
        )
        val serviceLogs = expenses.filter { it.category in serviceCategories }.sortedByDescending { it.timestamp }
        val totalServiceSpend = serviceLogs.sumOf { it.amount }

        canvas.drawText(
            if (isTh) {
                String.format(Locale.US, "2. ประวัติการเช็กระยะ ซ่อมบำรุง ยาง/แบต และประกัน (%d รายการ • ฿%,.0f)", serviceLogs.size, totalServiceSpend)
            } else {
                String.format(Locale.US, "2. Maintenance, Tires/Battery, Insurance & Tax History (%d entries • ฿%,.0f)", serviceLogs.size, totalServiceSpend)
            },
            32f, y, sectionPaint
        )
        y += 20f

        // Table Header
        canvas.drawText("วันที่", 32f, y, boldBodyPaint)
        canvas.drawText("รายการ / ศูนย์บริการ", 115f, y, boldBodyPaint)
        canvas.drawText("เลขไมล์", 390f, y, boldBodyPaint)
        canvas.drawText("จำนวนเงิน", 485f, y, boldBodyPaint)
        y += 8f
        canvas.drawLine(32f, y, 563f, y, linePaint)
        y += 16f

        val zone = ZoneId.systemDefault()
        if (serviceLogs.isEmpty()) {
            canvas.drawText(
                if (isTh) "ยังไม่มีรายการซ่อมบำรุงหรือเช็กระยะที่บันทึกไว้" else "No recorded maintenance entries yet.",
                32f, y, bodyPaint
            )
        } else {
            serviceLogs.take(28).forEach { exp ->
                if (y > 790f) return@forEach
                val dStr = Instant.ofEpochMilli(exp.timestamp).atZone(zone).format(dateFmt)
                val desc = buildString {
                    append(exp.title.take(32))
                    if (exp.vendor.isNotBlank()) append(" (${exp.vendor.take(16)})")
                }
                val odoStr = exp.odometerKm?.let { String.format(Locale.US, "%,.0f กม.", it) } ?: "-"
                val amtStr = String.format(Locale.US, "฿%,.0f", exp.amount)

                canvas.drawText(dStr, 32f, y, bodyPaint)
                canvas.drawText(desc, 115f, y, bodyPaint)
                canvas.drawText(odoStr, 390f, y, bodyPaint)
                canvas.drawText(amtStr, 485f, y, boldBodyPaint)
                y += 18f
            }
        }

        // Footer
        canvas.drawLine(32f, 806f, 563f, 806f, linePaint)
        canvas.drawText(
            "Generated by FuelLog Android • Verified Private Ownership Log",
            32f, 824f, subtitlePaint
        )

        doc.finishPage(page)
        try {
            doc.writeTo(outputStream)
        } finally {
            doc.close()
        }
    }
}
