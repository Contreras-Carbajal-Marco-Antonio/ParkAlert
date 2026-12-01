package mx.edu.utez.parkalert.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow
import mx.edu.utez.parkalert.data.local.entity.Parking

@Dao
interface ParkingDao {

    @Query("SELECT * FROM parkings ORDER BY CASE WHEN distanceMeters IS NULL THEN 1 ELSE 0 END, distanceMeters, updatedAt DESC")
    fun observeAll(): Flow<List<Parking>>

    @Query("SELECT * FROM parkings WHERE ownerId = :ownerId ORDER BY updatedAt DESC")
    fun observeByOwner(ownerId: Long): Flow<List<Parking>>

    @Query("SELECT * FROM parkings WHERE id = :id")
    fun observeById(id: Long): Flow<Parking?>

    @Query("SELECT * FROM parkings WHERE id = :id")
    suspend fun getById(id: Long): Parking?

    @Upsert
    suspend fun upsert(parking: Parking)

    @Upsert
    suspend fun upsertAll(parkings: List<Parking>)

    @Query("DELETE FROM parkings WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM parkings")
    suspend fun deleteAll()

    /** Reemplaza toda la caché con la respuesta más reciente del servidor. */
    @Transaction
    suspend fun replaceAll(parkings: List<Parking>) {
        deleteAll()
        upsertAll(parkings)
    }
}
