package mx.edu.utez.parkalert.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow
import mx.edu.utez.parkalert.data.local.entity.Reservation

@Dao
interface ReservationDao {

    @Query("SELECT * FROM reservations WHERE clientId = :clientId ORDER BY createdAt DESC")
    fun observeByClient(clientId: Long): Flow<List<Reservation>>

    @Query("SELECT * FROM reservations WHERE ownerId = :ownerId ORDER BY createdAt DESC")
    fun observeByOwner(ownerId: Long): Flow<List<Reservation>>

    @Query("SELECT * FROM reservations WHERE id = :id")
    suspend fun getById(id: Long): Reservation?

    @Upsert
    suspend fun upsert(reservation: Reservation)

    @Upsert
    suspend fun upsertAll(reservations: List<Reservation>)

    @Query("DELETE FROM reservations WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM reservations WHERE parkingId = :parkingId")
    suspend fun deleteByParking(parkingId: Long)

    @Query("DELETE FROM reservations")
    suspend fun deleteAll()

    @Transaction
    suspend fun replaceAll(reservations: List<Reservation>) {
        deleteAll()
        upsertAll(reservations)
    }
}
