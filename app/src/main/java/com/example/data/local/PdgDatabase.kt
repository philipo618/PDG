package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "career_profile")
data class CareerProfileEntity(
    @PrimaryKey val id: Int = 1,
    val credits: Int = 1500,
    val selectedVehicleId: String = "mid_engine_supercar",
    val totalDistanceMeters: Float = 0f,
    val totalDriftScore: Int = 0,
    val missionsCompleted: Int = 0
)

@Entity(tableName = "vehicle_unlocks")
data class VehicleUnlockEntity(
    @PrimaryKey val vehicleId: String,
    val unlocked: Boolean,
    val engineLevel: Int = 1,
    val nitroLevel: Int = 1,
    val handlingLevel: Int = 1,
    val brakingLevel: Int = 1,
    val paintColorId: String = "",
    val paintFinishId: String = "GLOSS"
)

@Entity(tableName = "mission_records")
data class MissionRecordEntity(
    @PrimaryKey val missionId: String,
    val bestTimeSec: Float?,
    val bestScore: Int,
    val bestMedalRank: Int, // 0=None, 1=Bronze, 2=Silver, 3=Gold
    val rewardClaimedRank: Int = 0
)

@Dao
interface PdgDao {
    @Query("SELECT * FROM career_profile WHERE id = 1")
    fun observeProfile(): Flow<CareerProfileEntity?>

    @Query("SELECT * FROM career_profile WHERE id = 1")
    suspend fun getProfileOnce(): CareerProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: CareerProfileEntity)

    @Query("SELECT * FROM vehicle_unlocks")
    fun observeVehicles(): Flow<List<VehicleUnlockEntity>>

    @Query("SELECT * FROM vehicle_unlocks WHERE vehicleId = :vehicleId")
    suspend fun getVehicleOnce(vehicleId: String): VehicleUnlockEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVehicle(vehicle: VehicleUnlockEntity)

    @Query("SELECT * FROM mission_records")
    fun observeMissionRecords(): Flow<List<MissionRecordEntity>>

    @Query("SELECT * FROM mission_records WHERE missionId = :missionId")
    suspend fun getMissionRecordOnce(missionId: String): MissionRecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMissionRecord(record: MissionRecordEntity)
}

@Database(
    entities = [CareerProfileEntity::class, VehicleUnlockEntity::class, MissionRecordEntity::class],
    version = 3,
    exportSchema = false
)
abstract class PdgDatabase : RoomDatabase() {
    abstract fun pdgDao(): PdgDao

    companion object {
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE vehicle_unlocks ADD COLUMN paintColorId TEXT NOT NULL DEFAULT ''"
                )
                db.execSQL(
                    "ALTER TABLE vehicle_unlocks ADD COLUMN paintFinishId TEXT NOT NULL DEFAULT 'GLOSS'"
                )
            }
        }

        @Volatile
        private var INSTANCE: PdgDatabase? = null

        fun getInstance(context: Context): PdgDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PdgDatabase::class.java,
                    "pdg_career.db"
                )
                    .addMigrations(MIGRATION_2_3)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
