package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Dao
interface VoxTuneDao {
    @Query("SELECT * FROM recordings ORDER BY createdAt DESC")
    fun observeRecordings(): Flow<List<RecordingEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecording(recording: RecordingEntity): Long

    @Query("UPDATE recordings SET title = :newTitle WHERE id = :id")
    suspend fun renameRecording(id: Long, newTitle: String)

    @Query("DELETE FROM recordings WHERE id = :id")
    suspend fun deleteRecording(id: Long)

    @Query("SELECT * FROM custom_presets ORDER BY createdAt DESC")
    fun observeCustomPresets(): Flow<List<CustomPresetEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomPreset(preset: CustomPresetEntity): Long

    @Query("DELETE FROM custom_presets WHERE id = :id")
    suspend fun deleteCustomPreset(id: Long)
}

@Database(
    entities = [RecordingEntity::class, CustomPresetEntity::class],
    version = 2,
    exportSchema = false
)
abstract class VoxTuneDatabase : RoomDatabase() {
    abstract fun voxTuneDao(): VoxTuneDao

    companion object {
        @Volatile
        private var INSTANCE: VoxTuneDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE custom_presets ADD COLUMN vibratoRateHz REAL NOT NULL DEFAULT 5.4")
                db.execSQL("ALTER TABLE custom_presets ADD COLUMN deEsserStrength REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE custom_presets ADD COLUMN warmthDrive REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE custom_presets ADD COLUMN outputGainDb REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE custom_presets ADD COLUMN highPassHz REAL NOT NULL DEFAULT 80.0")
                db.execSQL("ALTER TABLE custom_presets ADD COLUMN lowPassHz REAL NOT NULL DEFAULT 20000.0")
                db.execSQL("ALTER TABLE custom_presets ADD COLUMN autoTrimSilence INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE custom_presets ADD COLUMN chorusMix REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE custom_presets ADD COLUMN reverbRoomSize REAL NOT NULL DEFAULT 0.55")
                db.execSQL("ALTER TABLE custom_presets ADD COLUMN echoFeedback REAL NOT NULL DEFAULT 0.42")
                db.execSQL("ALTER TABLE custom_presets ADD COLUMN bitcrushAmount REAL NOT NULL DEFAULT 0.0")
            }
        }

        fun getInstance(context: Context): VoxTuneDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    VoxTuneDatabase::class.java,
                    "voxtune_studio.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
