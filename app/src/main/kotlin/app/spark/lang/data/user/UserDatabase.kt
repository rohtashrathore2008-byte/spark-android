package app.spark.lang.data.user

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import app.spark.lang.core.domain.FsrsCard
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "fsrs_cards")
data class FsrsEntity(
    @PrimaryKey val itemKey: String,
    val lang: String,
    val level: String,
    val category: String,
    val stability: Double,
    val difficulty: Double,
    val reps: Int,
    val lapses: Int,
    val dueEpochMs: Long,
    val lastReviewEpochMs: Long,
) {
    fun toDomain(): FsrsCard = FsrsCard(
        itemKey = itemKey,
        lang = lang,
        level = level,
        category = category,
        stability = stability,
        difficulty = difficulty,
        reps = reps,
        lapses = lapses,
        dueEpochMs = dueEpochMs,
        lastReviewEpochMs = lastReviewEpochMs,
    )

    companion object {
        fun fromDomain(c: FsrsCard): FsrsEntity = FsrsEntity(
            itemKey = c.itemKey,
            lang = c.lang,
            level = c.level,
            category = c.category,
            stability = c.stability,
            difficulty = c.difficulty,
            reps = c.reps,
            lapses = c.lapses,
            dueEpochMs = c.dueEpochMs,
            lastReviewEpochMs = c.lastReviewEpochMs,
        )
    }
}

@Entity(tableName = "daily_activity")
data class DailyActivityEntity(
    @PrimaryKey val dateIso: String,
    val itemsCompleted: Int,
    val secondsSpent: Int,
    val frItems: Int,
    val jpItems: Int,
)

@Entity(tableName = "completed_steps")
data class StepCompletionEntity(
    @PrimaryKey val stepId: String,
    val lang: String,
    val completedEpochMs: Long,
)

@Dao
interface FsrsDao {
    @Query("SELECT * FROM fsrs_cards WHERE itemKey = :key LIMIT 1")
    suspend fun get(key: String): FsrsEntity?

    @Query("SELECT * FROM fsrs_cards WHERE lang = :lang AND dueEpochMs <= :nowMs ORDER BY dueEpochMs ASC LIMIT :limit")
    suspend fun getDue(lang: String, nowMs: Long, limit: Int): List<FsrsEntity>

    @Query("SELECT COUNT(*) FROM fsrs_cards WHERE lang = :lang AND dueEpochMs <= :nowMs")
    fun observeDueCount(lang: String, nowMs: Long): Flow<Int>

    @Query("SELECT * FROM fsrs_cards WHERE lang = :lang")
    fun observeAllForLang(lang: String): Flow<List<FsrsEntity>>

    @Query("SELECT * FROM fsrs_cards WHERE lang = :lang")
    suspend fun getAllForLang(lang: String): List<FsrsEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: FsrsEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<FsrsEntity>)
}

@Dao
interface ActivityDao {
    @Query("SELECT * FROM daily_activity ORDER BY dateIso DESC LIMIT 30")
    fun observeRecent(): Flow<List<DailyActivityEntity>>

    @Query("SELECT COALESCE(SUM(secondsSpent), 0) FROM daily_activity")
    fun observeTotalSeconds(): Flow<Int>

    @Query("SELECT * FROM daily_activity WHERE dateIso = :dateIso LIMIT 1")
    suspend fun getByDate(dateIso: String): DailyActivityEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: DailyActivityEntity)
}

@Dao
interface StepDao {
    @Query("SELECT stepId FROM completed_steps WHERE lang = :lang")
    fun observeCompletedIds(lang: String): Flow<List<String>>

    @Query("SELECT stepId FROM completed_steps WHERE lang = :lang")
    suspend fun getCompletedIds(lang: String): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun markDone(entity: StepCompletionEntity)
}

@Database(
    entities = [FsrsEntity::class, DailyActivityEntity::class, StepCompletionEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class UserDatabase : RoomDatabase() {
    abstract fun fsrsDao(): FsrsDao
    abstract fun activityDao(): ActivityDao
    abstract fun stepDao(): StepDao
}
