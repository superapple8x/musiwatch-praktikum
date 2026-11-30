// TAMBAHAN: database Room (modul memakai AppDb.get(context) tanpa definisi).
package id.unsri.musiwatch.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import java.util.UUID

@Database(entities = [MeasurementEntity::class], version = 1, exportSchema = false)
abstract class AppDb : RoomDatabase() {
    abstract fun measurementDao(): MeasurementDao
    companion object {
        private val instances = mutableMapOf<String, AppDb>()

        @Synchronized
        fun get(context: Context, userId: String): AppDb = instances.getOrPut(userId) {
            val key = UUID.nameUUIDFromBytes(userId.encodeToByteArray())
            Room.databaseBuilder(context.applicationContext, AppDb::class.java, "musiwatch-$key.db").build()
        }
    }
}
