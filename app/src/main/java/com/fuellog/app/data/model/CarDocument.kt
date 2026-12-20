package com.fuellog.app.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class CarDocumentType(val thLabel: String, val enLabel: String, val colorHex: Long) {
    INSURANCE("กรมธรรม์ประกันภัย", "Car Insurance", 0xFF007AFF),
    TAX_PRB("พ.ร.บ. / ป้ายภาษี", "PRB & Tax Disc", 0xFF34C759),
    REGISTRATION("สำเนาเล่มทะเบียน", "Vehicle Registration", 0xFF5856D6),
    EASY_PASS("บัตร Easy Pass / M-Flow", "Easy Pass / M-Flow", 0xFFFF9500),
    ROADSIDE("เบอร์ฉุกเฉิน / รถยก", "Roadside Assistance", 0xFFFF3B30),
    OTHER("เอกสารอื่นๆ", "Other Document", 0xFF64748B)
}

@Entity(
    tableName = "car_documents",
    foreignKeys = [
        ForeignKey(
            entity = Vehicle::class,
            parentColumns = ["id"],
            childColumns = ["vehicleId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["vehicleId"])]
)
data class CarDocument(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val vehicleId: Long,
    val docType: String = CarDocumentType.INSURANCE.name,
    val title: String,
    val policyNumber: String = "",
    val emergencyPhone: String = "",
    val expiryDateMillis: Long? = null,
    val photoPath: String? = null,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
) {
    fun resolvedType(): CarDocumentType =
        CarDocumentType.entries.firstOrNull { it.name == docType } ?: CarDocumentType.OTHER
}
