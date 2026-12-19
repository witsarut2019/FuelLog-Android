package com.fuellog.app.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "fuel_entries",
    foreignKeys = [
        ForeignKey(
            entity = Vehicle::class,
            parentColumns = ["id"],
            childColumns = ["vehicleId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["vehicleId", "odometerKm"])]
)
data class FuelEntry(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val vehicleId: Long,
    val timestamp: Long = System.currentTimeMillis(),
    val odometerKm: Double,
    val liters: Double,
    val pricePerLiter: Double,
    val totalCost: Double,
    val fuelType: FuelType = FuelType.GASOHOL_95,
    val isFullTank: Boolean = true,
    val isMissedPrevious: Boolean = false,
    val stationName: String = "",
    val notes: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val receiptPhotoPath: String? = null,
    val chargeType: String? = null,
    val socStartPercent: Int? = null,
    val socEndPercent: Int? = null
)
