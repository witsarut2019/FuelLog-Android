package com.fuellog.app.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.fuellog.app.data.model.ExpenseEntry
import kotlinx.coroutines.flow.Flow

@Dao
interface ExpenseEntryDao {
    @Query("SELECT * FROM expense_entries WHERE vehicleId = :vehicleId ORDER BY timestamp DESC, id DESC")
    fun observeByVehicle(vehicleId: Long): Flow<List<ExpenseEntry>>

    @Query("SELECT * FROM expense_entries WHERE id = :id")
    suspend fun getById(id: Long): ExpenseEntry?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: ExpenseEntry): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entries: List<ExpenseEntry>)

    @Update
    suspend fun update(entry: ExpenseEntry)

    @Delete
    suspend fun delete(entry: ExpenseEntry)
}
