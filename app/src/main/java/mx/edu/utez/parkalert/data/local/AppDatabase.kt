package mx.edu.utez.parkalert.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import mx.edu.utez.parkalert.data.local.dao.ParkingDao
import mx.edu.utez.parkalert.data.local.dao.ReservationDao
import mx.edu.utez.parkalert.data.local.entity.Parking
import mx.edu.utez.parkalert.data.local.entity.Reservation

@Database(
    entities = [Parking::class, Reservation::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun parkingDao(): ParkingDao
    abstract fun reservationDao(): ReservationDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "parkalert.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
