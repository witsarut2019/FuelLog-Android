package com.fuellog.app.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.fuellog.app.data.model.ReminderEntry
import kotlinx.coroutines.flow.Flow

@Dao
interface ReminderDao {
    @Query("SELECT * FROM reminders WHERE vehicleId = :vehicleId ORDER BY isCompleted ASC, dueDateMillis ASC, dueOdometerKm ASC")
    fun observeByVehicle(vehicleId: Long): Flow<List<ReminderEntry>>

    @Query("SELECT * FROM reminders WHERE isCompleted = 0")
    suspend fun getAllActive(): List<ReminderEntry>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(reminder: ReminderEntry): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(reminders: List<ReminderEntry>)

    @Update
    suspend fun update(reminder: ReminderEntry)

    @Delete
    suspend fun delete(reminder: ReminderEntry)
}
