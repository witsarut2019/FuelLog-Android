package com.fuellog.app.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "expense_entries",
    foreignKeys = [
        ForeignKey(
            entity = Vehicle::class,
            parentColumns = ["id"],
            childColumns = ["vehicleId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["vehicleId", "timestamp"])]
)
data class ExpenseEntry(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val vehicleId: Long,
    val timestamp: Long = System.currentTimeMillis(),
    val title: String,
    val category: ExpenseCategory = ExpenseCategory.MAINTENANCE,
    val amount: Double,
    val odometerKm: Double? = null,
    val vendor: String = "",
    val notes: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val receiptPhotoPath: String? = null
)
