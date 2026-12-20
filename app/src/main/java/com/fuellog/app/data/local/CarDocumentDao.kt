package com.fuellog.app.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.fuellog.app.data.model.CarDocument
import kotlinx.coroutines.flow.Flow

@Dao
interface CarDocumentDao {
    @Query("SELECT * FROM car_documents WHERE vehicleId = :vehicleId ORDER BY createdAt DESC, id DESC")
    fun observeByVehicle(vehicleId: Long): Flow<List<CarDocument>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(doc: CarDocument): Long

    @Update
    suspend fun update(doc: CarDocument)

    @Delete
    suspend fun delete(doc: CarDocument)
}
