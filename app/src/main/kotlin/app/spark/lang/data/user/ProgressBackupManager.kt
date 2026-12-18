package app.spark.lang.data.user

import app.spark.lang.core.domain.Lang
import app.spark.lang.core.domain.PoolScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
data class BackupFsrs(
    val itemKey: String,
    val lang: String,
    val level: String,
    val category: String,
    val stability: Double,
    val difficulty: Double,
    val reps: Int,
    val lapses: Int,
    val dueEpochMs: Long,
    val lastReviewEpochMs: Long,
)

@Serializable
data class BackupActivity(
    val dateIso: String,
    val itemsCompleted: Int,
    val secondsSpent: Int,
    val frItems: Int,
    val jpItems: Int,
)

@Serializable
data class BackupStep(
    val stepId: String,
    val lang: String,
    val completedEpochMs: Long,
)

@Serializable
data class BackupLt(
    val trackNum: Int,
    val positionMs: Long,
    val durationMs: Long,
    val completed: Boolean,
    val cachedBytes: Long,
    val updatedEpochMs: Long,
)

@Serializable
data class BackupCheckpoint(
    val id: String,
    val lang: String,
    val level: String,
    val score: Int,
    val total: Int,
    val durationSec: Int,
    val passed: Boolean,
    val completedEpochMs: Long,
)

@Serializable
data class BackupPrefs(
    val activeLang: String,
    val frLevel: String,
    val jpLevel: String,
    val poolScope: String,
)

@Serializable
data class SparkBackupPayload(
    val schemaVersion: Int = 1,
    val exportedEpochMs: Long,
    val prefs: BackupPrefs,
    val fsrsCards: List<BackupFsrs>,
    val dailyActivity: List<BackupActivity>,
    val completedSteps: List<BackupStep>,
    val ltProgress: List<BackupLt>,
    val checkpoints: List<BackupCheckpoint> = emptyList(),
)

@Singleton
class ProgressBackupManager @Inject constructor(
    private val prefsRepo: AppPrefsRepository,
    private val fsrsDao: FsrsDao,
    private val activityDao: ActivityDao,
    private val stepDao: StepDao,
    private val ltProgressDao: LtProgressDao,
    private val checkpointDao: CheckpointDao,
) {
    private val prettyJson = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    suspend fun exportJson(): String = withContext(Dispatchers.IO) {
        val p = prefsRepo.prefs.first()
        val payload = SparkBackupPayload(
            exportedEpochMs = System.currentTimeMillis(),
            prefs = BackupPrefs(
                activeLang = p.activeLang.code,
                frLevel = p.frLevel,
                jpLevel = p.jpLevel,
                poolScope = p.poolScope.name,
            ),
            fsrsCards = fsrsDao.getAll().map {
                BackupFsrs(
                    itemKey = it.itemKey,
                    lang = it.lang,
                    level = it.level,
                    category = it.category,
                    stability = it.stability,
                    difficulty = it.difficulty,
                    reps = it.reps,
                    lapses = it.lapses,
                    dueEpochMs = it.dueEpochMs,
                    lastReviewEpochMs = it.lastReviewEpochMs,
                )
            },
            dailyActivity = activityDao.getAll().map {
                BackupActivity(
                    dateIso = it.dateIso,
                    itemsCompleted = it.itemsCompleted,
                    secondsSpent = it.secondsSpent,
                    frItems = it.frItems,
                    jpItems = it.jpItems,
                )
            },
            completedSteps = stepDao.getAll().map {
                BackupStep(it.stepId, it.lang, it.completedEpochMs)
            },
            ltProgress = ltProgressDao.getAll().map {
                BackupLt(it.trackNum, it.positionMs, it.durationMs, it.completed, it.cachedBytes, it.updatedEpochMs)
            },
            checkpoints = checkpointDao.getAll().map {
                BackupCheckpoint(it.id, it.lang, it.level, it.score, it.total, it.durationSec, it.passed, it.completedEpochMs)
            },
        )
        prettyJson.encodeToString(payload)
    }

    suspend fun importJson(raw: String): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = prettyJson.decodeFromString<SparkBackupPayload>(raw)
            fsrsDao.upsertAll(
                payload.fsrsCards.map {
                    FsrsEntity(it.itemKey, it.lang, it.level, it.category, it.stability, it.difficulty, it.reps, it.lapses, it.dueEpochMs, it.lastReviewEpochMs)
                }
            )
            activityDao.upsertAll(
                payload.dailyActivity.map {
                    DailyActivityEntity(it.dateIso, it.itemsCompleted, it.secondsSpent, it.frItems, it.jpItems)
                }
            )
            stepDao.upsertAll(
                payload.completedSteps.map { StepCompletionEntity(it.stepId, it.lang, it.completedEpochMs) }
            )
            ltProgressDao.upsertAll(
                payload.ltProgress.map {
                    LtTrackProgressEntity(it.trackNum, it.positionMs, it.durationMs, it.completed, it.cachedBytes, it.updatedEpochMs)
                }
            )
            checkpointDao.upsertAll(
                payload.checkpoints.map {
                    CheckpointResultEntity(it.id, it.lang, it.level, it.score, it.total, it.durationSec, it.passed, it.completedEpochMs)
                }
            )
            prefsRepo.setActiveLang(Lang.fromCode(payload.prefs.activeLang))
            prefsRepo.setLevel(Lang.FR, payload.prefs.frLevel)
            prefsRepo.setLevel(Lang.JP, payload.prefs.jpLevel)
            runCatching { PoolScope.valueOf(payload.prefs.poolScope) }.getOrNull()?.let {
                prefsRepo.setPoolScope(it)
            }
            payload.fsrsCards.size + payload.completedSteps.size + payload.dailyActivity.size + payload.checkpoints.size
        }
    }
}
