package com.lifttrack.app

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "lift_entries")
data class LiftEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val exercise: String,
    val weightKg: Double,
    val reps: Int,
    val dateMillis: Long = System.currentTimeMillis(),
    val notes: String = ""
) {
    val estimatedOneRepMax: Double
        get() = if (reps > 0) weightKg * (1.0 + reps / 30.0) else weightKg
}

@Dao
interface LiftDao {
    @Query("SELECT * FROM lift_entries ORDER BY dateMillis DESC")
    fun observeAll(): Flow<List<LiftEntry>>

    @Insert
    suspend fun insert(entry: LiftEntry)

    @Query("DELETE FROM lift_entries WHERE id = :id")
    suspend fun delete(id: Long)
}

@Database(entities = [LiftEntry::class], version = 1, exportSchema = false)
abstract class WorkoutDatabase : RoomDatabase() {
    abstract fun liftDao(): LiftDao

    companion object {
        @Volatile private var INSTANCE: WorkoutDatabase? = null
        fun get(context: Context): WorkoutDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    WorkoutDatabase::class.java,
                    "lifttrack.db"
                ).build().also { INSTANCE = it }
            }
    }
}
