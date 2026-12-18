package app.spark.lang.data.user

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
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

@Entity(tableName = "lt_track_progress")
data class LtTrackProgressEntity(
    @PrimaryKey val trackNum: Int,
    val positionMs: Long,
    val durationMs: Long,
    val completed: Boolean,
    val cachedBytes: Long,
    val updatedEpochMs: Long,
)

@Entity(tableName = "cached_news")
data class CachedNewsEntity(
    @PrimaryKey val id: String,
    val lang: String,
    val source: String,
    val level: String,
    val pubDate: String,
    val title: String,
    val linesJson: String,
    val link: String,
    val audioUrl: String?,
    val fetchedEpochMs: Long,
)

@Entity(tableName = "checkpoint_results")
data class CheckpointResultEntity(
    @PrimaryKey val id: String,
    val lang: String,
    val level: String,
    val score: Int,
    val total: Int,
    val durationSec: Int,
    val passed: Boolean,
    val completedEpochMs: Long,
)

@Entity(tableName = "speech_logs")
data class SpeechLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val lang: String,
    val score: Int,
    val weakPhonemesCsv: String,
    val createdEpochMs: Long,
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

    @Query("SELECT * FROM fsrs_cards")
    suspend fun getAll(): List<FsrsEntity>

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

    @Query("SELECT * FROM daily_activity ORDER BY dateIso DESC")
    suspend fun getAll(): List<DailyActivityEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: DailyActivityEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<DailyActivityEntity>)
}

@Dao
interface StepDao {
    @Query("SELECT stepId FROM completed_steps WHERE lang = :lang")
    fun observeCompletedIds(lang: String): Flow<List<String>>

    @Query("SELECT stepId FROM completed_steps WHERE lang = :lang")
    suspend fun getCompletedIds(lang: String): List<String>

    @Query("SELECT * FROM completed_steps")
    suspend fun getAll(): List<StepCompletionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun markDone(entity: StepCompletionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<StepCompletionEntity>)
}

@Dao
interface LtProgressDao {
    @Query("SELECT * FROM lt_track_progress ORDER BY trackNum ASC")
    fun observeAll(): Flow<List<LtTrackProgressEntity>>

    @Query("SELECT * FROM lt_track_progress WHERE trackNum = :trackNum LIMIT 1")
    suspend fun get(trackNum: Int): LtTrackProgressEntity?

    @Query("SELECT * FROM lt_track_progress ORDER BY trackNum ASC")
    suspend fun getAll(): List<LtTrackProgressEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: LtTrackProgressEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<LtTrackProgressEntity>)
}

@Dao
interface NewsDao {
    @Query("SELECT * FROM cached_news WHERE lang = :lang ORDER BY fetchedEpochMs DESC LIMIT 30")
    fun observeForLang(lang: String): Flow<List<CachedNewsEntity>>

    @Query("SELECT * FROM cached_news WHERE lang = :lang ORDER BY fetchedEpochMs DESC LIMIT 30")
    suspend fun getForLang(lang: String): List<CachedNewsEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<CachedNewsEntity>)

    @Query("DELETE FROM cached_news WHERE lang = :lang AND id NOT IN (SELECT id FROM cached_news WHERE lang = :lang ORDER BY fetchedEpochMs DESC LIMIT 30)")
    suspend fun pruneOld(lang: String)
}

@Dao
interface CheckpointDao {
    @Query("SELECT * FROM checkpoint_results WHERE lang = :lang ORDER BY completedEpochMs DESC")
    fun observeForLang(lang: String): Flow<List<CheckpointResultEntity>>

    @Query("SELECT * FROM checkpoint_results ORDER BY completedEpochMs DESC")
    suspend fun getAll(): List<CheckpointResultEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: CheckpointResultEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<CheckpointResultEntity>)
}

@Dao
interface SpeechLogDao {
    @Query("SELECT * FROM speech_logs WHERE lang = :lang ORDER BY createdEpochMs DESC LIMIT 50")
    fun observeRecent(lang: String): Flow<List<SpeechLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: SpeechLogEntity)
}

@Database(
    entities = [
        FsrsEntity::class,
        DailyActivityEntity::class,
        StepCompletionEntity::class,
        LtTrackProgressEntity::class,
        CachedNewsEntity::class,
        CheckpointResultEntity::class,
        SpeechLogEntity::class,
    ],
    version = 3,
    exportSchema = true,
)
abstract class UserDatabase : RoomDatabase() {
    abstract fun fsrsDao(): FsrsDao
    abstract fun activityDao(): ActivityDao
    abstract fun stepDao(): StepDao
    abstract fun ltProgressDao(): LtProgressDao
    abstract fun newsDao(): NewsDao
    abstract fun checkpointDao(): CheckpointDao
    abstract fun speechLogDao(): SpeechLogDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS lt_track_progress (
                        trackNum INTEGER NOT NULL PRIMARY KEY,
                        positionMs INTEGER NOT NULL,
                        durationMs INTEGER NOT NULL,
                        completed INTEGER NOT NULL,
                        cachedBytes INTEGER NOT NULL,
                        updatedEpochMs INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS cached_news (
                        id TEXT NOT NULL PRIMARY KEY,
                        lang TEXT NOT NULL,
                        source TEXT NOT NULL,
                        level TEXT NOT NULL,
                        pubDate TEXT NOT NULL,
                        title TEXT NOT NULL,
                        linesJson TEXT NOT NULL,
                        link TEXT NOT NULL,
                        audioUrl TEXT,
                        fetchedEpochMs INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS checkpoint_results (
                        id TEXT NOT NULL PRIMARY KEY,
                        lang TEXT NOT NULL,
                        level TEXT NOT NULL,
                        score INTEGER NOT NULL,
                        total INTEGER NOT NULL,
                        durationSec INTEGER NOT NULL,
                        passed INTEGER NOT NULL,
                        completedEpochMs INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS speech_logs (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        lang TEXT NOT NULL,
                        score INTEGER NOT NULL,
                        weakPhonemesCsv TEXT NOT NULL,
                        createdEpochMs INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }
    }
}
