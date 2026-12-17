package com.fuellog.app.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "vehicles")
data class Vehicle(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val brand: String = "",
    val modelKey: String = "",
    val makeModel: String = "",
    val licensePlate: String = "",
    val year: Int? = null,
    val fuelType: FuelType = FuelType.GASOHOL_95,
    val tankCapacityLiters: Double? = null,
    val initialOdometerKm: Double = 0.0,
    val colorHex: Long = 0xFF0D6E5B,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
