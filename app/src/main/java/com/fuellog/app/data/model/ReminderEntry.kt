package com.fuellog.app.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "reminders",
    foreignKeys = [
        ForeignKey(
            entity = Vehicle::class,
            parentColumns = ["id"],
            childColumns = ["vehicleId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["vehicleId", "isCompleted"])]
)
data class ReminderEntry(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val vehicleId: Long,
    val title: String,
    val type: ReminderType = ReminderType.SERVICE_CHECK,
    val dueDateMillis: Long? = null,
    val dueOdometerKm: Double? = null,
    val repeatMonths: Int? = null,
    val repeatKm: Double? = null,
    val isCompleted: Boolean = false,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
