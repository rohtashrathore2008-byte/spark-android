package app.spark.lang.ui

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.spark.lang.audio.LanguageTransferPlayer
import app.spark.lang.audio.LtPlayerUiState
import app.spark.lang.audio.SpeechPlayer
import app.spark.lang.audio.VoiceCoach
import app.spark.lang.audio.VoiceCoachUiState
import app.spark.lang.core.domain.AnswerNormalizer
import app.spark.lang.core.domain.CheckpointSummary
import app.spark.lang.core.domain.DrillCard
import app.spark.lang.core.domain.GuidedUnit
import app.spark.lang.core.domain.Lang
import app.spark.lang.core.domain.LiveNewsItem
import app.spark.lang.core.domain.LtTrackItem
import app.spark.lang.core.domain.MemoryBand
import app.spark.lang.core.domain.PassageItem
import app.spark.lang.core.domain.PathStepInfo
import app.spark.lang.core.domain.PoolScope
import app.spark.lang.core.domain.PracticeKind
import app.spark.lang.core.domain.PromptStyle
import app.spark.lang.core.domain.Pt
import app.spark.lang.core.domain.Rating
import app.spark.lang.core.domain.StrokeEvaluator
import app.spark.lang.core.domain.SyllabusLevelInfo
import app.spark.lang.core.domain.ThemeMode
import app.spark.lang.data.content.ContentDatabase
import app.spark.lang.data.content.LevelCounts
import app.spark.lang.data.content.LiveNewsRepository
import app.spark.lang.data.content.StrokeRepository
import app.spark.lang.data.user.ActivityDao
import app.spark.lang.data.user.AppPrefsRepository
import app.spark.lang.data.user.CheckpointDao
import app.spark.lang.data.user.CheckpointResultEntity
import app.spark.lang.data.user.DailyActivityEntity
import app.spark.lang.data.user.FsrsDao
import app.spark.lang.data.user.FsrsEntity
import app.spark.lang.data.user.LtProgressDao
import app.spark.lang.data.user.LtTrackProgressEntity
import app.spark.lang.data.user.ProgressBackupManager
import app.spark.lang.data.user.SpeechLogDao
import app.spark.lang.data.user.StepDao
import app.spark.lang.data.user.UserPrefs
import app.spark.lang.domain.PracticeEngine
import app.spark.lang.widget.SparkWidgetProvider
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

enum class SparkTab { TODAY, PRACTICE, READ, PROGRESS }

data class DayBar(
    val dateIso: String,
    val count: Int,
)

data class SprintUiState(
    val active: Boolean = false,
    val loading: Boolean = false,
    val kind: PracticeKind = PracticeKind.TODAY_MIX,
    val level: String = "A1",
    val linkedStep: PathStepInfo? = null,
    val cards: List<DrillCard> = emptyList(),
    val index: Int = 0,
    val requeuedIds: Set<String> = emptySet(),
    val selectedOption: Int? = null,
    val typedText: String = "",
    val revealed: Boolean = false,
    val wasCorrect: Boolean? = null,
    val hintVisible: Boolean = false,
    val slowAudio: Boolean = false,
    val revealListeningText: Boolean = false,
    val tileBank: List<String> = emptyList(),
    val selectedTileIndices: List<Int> = emptyList(),
    val peekedToken: String? = null,
    val peekGloss: String? = null,
    val peekedCurrentCard: Boolean = false,
    val chosenRating: Rating = Rating.GOOD,
    val correctCount: Int = 0,
    val answeredCount: Int = 0,
    val startedAtMs: Long = 0L,
    val finished: Boolean = false,
) {
    val currentCard: DrillCard? get() = cards.getOrNull(index)
}

data class ReaderLookup(
    val phrase: String,
    val meaning: String,
    val alreadyTracked: Boolean,
)

data class ReaderUiState(
    val passage: PassageItem? = null,
    val displayLines: List<String> = emptyList(),
    val externalAudioUrl: String? = null,
    val filter: String = "All",
    val readSegment: Int = 0, // 0 = Stories & Dialogues, 1 = Live News
    val liveNewsLoading: Boolean = false,
    val liveNewsError: String? = null,
    val lookup: ReaderLookup? = null,
    val showTranslation: Boolean = false,
    val answers: Map<Int, Int> = emptyMap(),
)

data class DashboardContentState(
    val levelCounts: Map<String, LevelCounts> = emptyMap(),
    val passages: List<PassageItem> = emptyList(),
    val syllabus: List<SyllabusLevelInfo> = emptyList(),
    val pathSteps: List<PathStepInfo> = emptyList(),
    val guidedUnits: List<GuidedUnit> = emptyList(),
    val ltTracks: List<LtTrackItem> = emptyList(),
)

data class MainUiState(
    val prefs: UserPrefs = UserPrefs(),
    val tab: SparkTab = SparkTab.TODAY,
    val fsrsCards: List<FsrsEntity> = emptyList(),
    val dayBars: List<DayBar> = emptyList(),
    val totalMinutes: Int = 0,
    val completedStepIds: Set<String> = emptySet(),
    val content: DashboardContentState = DashboardContentState(),
    val practiceSelectedLevel: String = "A1",
    val sprint: SprintUiState = SprintUiState(),
    val reader: ReaderUiState = ReaderUiState(),
    val lesson: LessonUiState = LessonUiState(),
    val ltProgress: Map<Int, LtTrackProgressEntity> = emptyMap(),
    val ltPlayerState: LtPlayerUiState = LtPlayerUiState(),
    val ltScreenOpen: Boolean = false,
    val baselineNotice: String? = null,
    val strokeStudio: StrokeStudioUiState = StrokeStudioUiState(),
    val voiceState: VoiceCoachUiState = VoiceCoachUiState(),
    val liveNews: List<LiveNewsItem> = emptyList(),
    val checkpoints: Map<String, CheckpointSummary> = emptyMap(),
    val speechAvgScore: Int? = null,
    val backupNotice: String? = null,
) {
    val lang: Lang get() = prefs.activeLang
    val level: String get() = prefs.levelFor(lang)
    val knownWordsSet: Set<String>
        get() = fsrsCards.map { it.itemKey.substringAfter(":").lowercase() }.toSet()
    val knownLongTermCount: Int
        get() = fsrsCards.count { it.category != "assumed" && MemoryBand.fromStability(it.stability) == MemoryBand.KNOWN }
    val assumedBaselineCount: Int
        get() = fsrsCards.count { it.category == "assumed" }
    val learningCount: Int
        get() = fsrsCards.count { it.category != "assumed" && MemoryBand.fromStability(it.stability) == MemoryBand.LEARNING }
    val dueCount: Int
        get() {
            val now = System.currentTimeMillis()
            return fsrsCards.count { it.category != "assumed" && it.dueEpochMs <= now }
        }
    val unitsForActiveLevel: List<GuidedUnit>
        get() {
            val target = if (lang == Lang.JP && level == "N1") "N2" else level
            return if (target == "A1" || target == "N5") {
                content.guidedUnits.filter { it.level == "Stage0" || it.level == target }
            } else {
                content.guidedUnits.filter { it.level == target }
            }
        }
    val nextUnitForLevel: GuidedUnit?
        get() {
            val scoped = unitsForActiveLevel
            return scoped.firstOrNull { it.id !in completedStepIds } ?: scoped.firstOrNull()
        }
}

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
@HiltViewModel
class SparkViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val prefsRepo: AppPrefsRepository,
    private val contentDb: ContentDatabase,
    private val fsrsDao: FsrsDao,
    private val activityDao: ActivityDao,
    private val stepDao: StepDao,
    private val ltProgressDao: LtProgressDao,
    private val checkpointDao: CheckpointDao,
    private val speechLogDao: SpeechLogDao,
    private val strokeRepo: StrokeRepository,
    private val liveNewsRepo: LiveNewsRepository,
    private val backupManager: ProgressBackupManager,
    private val practiceEngine: PracticeEngine,
    private val speechPlayer: SpeechPlayer,
    private val ltPlayer: LanguageTransferPlayer,
    private val voiceCoach: VoiceCoach,
) : ViewModel() {

    private val selectedTab = MutableStateFlow(SparkTab.TODAY)
    private val practiceLevelOverride = MutableStateFlow<String?>(null)
    private val contentFlow = MutableStateFlow(DashboardContentState())
    private val sprintFlow = MutableStateFlow(SprintUiState())
    private val readerFlow = MutableStateFlow(ReaderUiState())
    private val lessonFlow = MutableStateFlow(LessonUiState())
    private val ltScreenFlow = MutableStateFlow(false)
    private val baselineNoticeFlow = MutableStateFlow<String?>(null)
    private val strokeStudioFlow = MutableStateFlow(StrokeStudioUiState())
    private val backupNoticeFlow = MutableStateFlow<String?>(null)

    private val fsrsFlow = prefsRepo.prefs.flatMapLatest { p ->
        fsrsDao.observeAllForLang(p.activeLang.code)
    }
    private val stepsFlow = prefsRepo.prefs.flatMapLatest { p ->
        stepDao.observeCompletedIds(p.activeLang.code)
    }
    private val liveNewsFlow = prefsRepo.prefs.flatMapLatest { p ->
        liveNewsRepo.observeCached(p.activeLang)
    }
    private val checkpointsFlow = prefsRepo.prefs.flatMapLatest { p ->
        checkpointDao.observeForLang(p.activeLang.code)
    }
    private val speechLogsFlow = prefsRepo.prefs.flatMapLatest { p ->
        speechLogDao.observeRecent(p.activeLang.code)
    }
    private val ltProgressFlow = ltProgressDao.observeAll()

    private val baseLeftFlow = combine(
        prefsRepo.prefs,
        selectedTab,
        fsrsFlow,
        activityDao.observeRecent(),
        activityDao.observeTotalSeconds(),
    ) { prefs, tab, fsrs, act, totalSec ->
        Tuple5(prefs, tab, fsrs, buildDayBars(act), totalSec / 60)
    }

    private val baseMidFlow = combine(
        stepsFlow,
        contentFlow,
        practiceLevelOverride,
        sprintFlow,
        readerFlow,
    ) { steps, content, pLvl, sprint, reader ->
        Tuple5(steps.toSet(), content, pLvl, sprint, reader)
    }

    private val baseRightFlow = combine(
        lessonFlow,
        ltProgressFlow,
        ltPlayer.state,
        ltScreenFlow,
        baselineNoticeFlow,
    ) { lesson, ltList, playerSt, ltOpen, notice ->
        Tuple5(lesson, ltList.associateBy { it.trackNum }, playerSt, ltOpen, notice)
    }

    private val baseExtraFlow = combine(
        strokeStudioFlow,
        voiceCoach.state,
        liveNewsFlow,
        checkpointsFlow,
        combine(speechLogsFlow, backupNoticeFlow) { logs, note -> logs to note },
    ) { studio, voice, news, cpList, logsAndNote ->
        val cpMap = cpList.groupBy { it.level }.mapValues { (lvl, rows) ->
            val bestPct = rows.maxOf { r ->
                if (r.total > 0) (r.score * 100 / r.total) else 0
            }
            CheckpointSummary(
                level = lvl,
                bestScorePct = bestPct,
                passed = rows.any { it.passed },
                attempts = rows.size,
                lastEpochMs = rows.maxOf { it.completedEpochMs },
            )
        }
        val (logs, bNote) = logsAndNote
        val avgSpeech = if (logs.isEmpty()) null else (logs.map { it.score }.average()).toInt()
        Tuple5(studio, voice, news, cpMap, avgSpeech to bNote)
    }

    val uiState: StateFlow<MainUiState> = combine(
        baseLeftFlow,
        baseMidFlow,
        baseRightFlow,
        baseExtraFlow,
    ) { left, mid, right, extra ->
        val (prefs, tab, fsrs, bars, mins) = left
        val (doneSteps, content, pLvl, sprint, reader) = mid
        val (lesson, ltMap, playerSt, ltOpen, notice) = right
        val (studio, voice, news, cpMap, speechAndBackup) = extra
        val curLvl = prefs.levelFor(prefs.activeLang)
        val effectivePracticeLvl = pLvl?.takeIf {
            it == "Stage0" || it in prefs.activeLang.levels
        } ?: curLvl
        MainUiState(
            prefs = prefs,
            tab = tab,
            fsrsCards = fsrs,
            dayBars = bars,
            totalMinutes = mins,
            completedStepIds = doneSteps,
            content = content.copy(
                pathSteps = content.pathSteps.map { it.copy(done = it.stepId in doneSteps) }
            ),
            practiceSelectedLevel = effectivePracticeLvl,
            sprint = sprint,
            reader = reader,
            lesson = lesson,
            ltProgress = ltMap,
            ltPlayerState = playerSt,
            ltScreenOpen = ltOpen,
            baselineNotice = notice,
            strokeStudio = studio,
            voiceState = voice,
            liveNews = news,
            checkpoints = cpMap,
            speechAvgScore = speechAndBackup.first,
            backupNotice = speechAndBackup.second,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MainUiState())

    init {
        viewModelScope.launch {
            prefsRepo.prefs.collect { p ->
                loadContentForLang(p.activeLang)
            }
        }
    }

    private suspend fun loadContentForLang(lang: Lang) {
        val countsMap = mutableMapOf<String, LevelCounts>()
        for (lvl in lang.levels) {
            countsMap[lvl] = contentDb.getLevelCounts(lang, lvl)
        }
        val passages = contentDb.getPassages(lang)
        val syllabus = contentDb.getSyllabusLevels(lang)
        val steps = contentDb.getPathSteps(lang)
        val units = contentDb.getGuidedUnits(lang)
        val tracks = if (lang == Lang.FR) contentDb.getLtTracks() else emptyList()
        contentFlow.value = DashboardContentState(
            levelCounts = countsMap,
            passages = passages,
            syllabus = syllabus,
            pathSteps = steps,
            guidedUnits = units,
            ltTracks = tracks,
        )
    }

    private fun buildDayBars(rows: List<DailyActivityEntity>): List<DayBar> {
        val byDate = rows.associateBy { it.dateIso }
        val today = LocalDate.now()
        return (27 downTo 0).map { offset ->
            val d = today.minusDays(offset.toLong()).toString()
            DayBar(d, byDate[d]?.itemsCompleted ?: 0)
        }
    }

    fun selectTab(tab: SparkTab) {
        selectedTab.value = tab
    }

    fun switchLang(lang: Lang) {
        viewModelScope.launch {
            prefsRepo.setActiveLang(lang)
            practiceLevelOverride.value = null
            readerFlow.value = ReaderUiState()
            SparkWidgetProvider.requestRefresh(appContext)
        }
    }

    fun selectLevel(level: String) {
        viewModelScope.launch {
            val lang = prefsRepo.prefs.first().activeLang
            if (level in lang.levels) {
                prefsRepo.setLevel(lang, level)
            }
            practiceLevelOverride.value = level
        }
    }

    fun selectPracticeLevel(level: String) {
        practiceLevelOverride.value = level
    }

    fun cycleTheme() {
        viewModelScope.launch {
            val cur = prefsRepo.prefs.first().themeMode
            val next = when (cur) {
                ThemeMode.DARK -> ThemeMode.LIGHT
                ThemeMode.LIGHT -> ThemeMode.PHONE
                ThemeMode.PHONE -> ThemeMode.DARK
            }
            prefsRepo.setThemeMode(next)
        }
    }

    fun setTheme(mode: ThemeMode) {
        viewModelScope.launch { prefsRepo.setThemeMode(mode) }
    }

    fun setPoolScope(scope: PoolScope) {
        viewModelScope.launch { prefsRepo.setPoolScope(scope) }
    }

    fun unlockBaselineFor(targetLevel: String) {
        val lang = uiState.value.lang
        viewModelScope.launch {
            val count = practiceEngine.unlockBaselineForLevel(lang, targetLevel)
            baselineNoticeFlow.value = if (count > 0) {
                "Unlocked $count baseline words for $targetLevel (no due flood; tap any word anytime to peek)."
            } else {
                "Baseline vocabulary for $targetLevel is already unlocked."
            }
            SparkWidgetProvider.requestRefresh(appContext)
        }
    }

    // --- GUIDED LESSON FLOW ---

    fun openGuidedUnit(unit: GuidedUnit) {
        speechPlayer.stop()
        ltPlayer.stop()
        val firstBuild = unit.builds.firstOrNull()
        val firstBank = firstBuild?.let { (it.tokens + it.distractors).shuffled() } ?: emptyList()
        val coBank = (unit.checkout.tokens + unit.checkout.distractors).shuffled()
        lessonFlow.value = LessonUiState(
            unit = unit,
            stage = LessonStage.BRICKS,
            buildIndex = 0,
            buildBank = firstBank,
            checkoutBank = coBank,
            startedAtMs = System.currentTimeMillis(),
        )
    }

    fun openGuidedUnitById(id: String) {
        val local = uiState.value.content.guidedUnits.firstOrNull { it.id == id }
        if (local != null) {
            ltScreenFlow.value = false
            openGuidedUnit(local)
            return
        }
        viewModelScope.launch {
            val loaded = contentDb.getGuidedUnit(id) ?: return@launch
            ltScreenFlow.value = false
            openGuidedUnit(loaded)
        }
    }

    fun closeLesson() {
        speechPlayer.stop()
        voiceCoach.clear()
        lessonFlow.value = LessonUiState()
    }

    fun goLessonStage(stage: LessonStage) {
        speechPlayer.stop()
        voiceCoach.clear()
        val u = lessonFlow.value.unit ?: return
        lessonFlow.update {
            it.copy(
                stage = stage,
                buildGlossBanner = null,
                dialogueQIndex = if (stage == LessonStage.DIALOGUE) 0 else it.dialogueQIndex,
            )
        }
        if (stage == LessonStage.SUMMARY) {
            val sec = ((System.currentTimeMillis() - lessonFlow.value.startedAtMs) / 1000L).toInt().coerceIn(60, 1200)
            viewModelScope.launch {
                practiceEngine.completeGuidedUnit(u, secondsSpent = sec)
                SparkWidgetProvider.requestRefresh(appContext)
            }
        }
    }

    fun nextBrickPage() {
        lessonFlow.update { st ->
            val u = st.unit ?: return@update st
            val totalPages = ((u.bricks.size + 2) / 3).coerceAtLeast(1)
            if (st.brickPage + 1 < totalPages) st.copy(brickPage = st.brickPage + 1) else st
        }
    }

    fun prevBrickPage() {
        lessonFlow.update { st ->
            if (st.brickPage > 0) st.copy(brickPage = st.brickPage - 1) else st
        }
    }

    fun nextDialogueQ() {
        lessonFlow.update { st ->
            val qCount = st.unit?.dialogue?.questions?.size ?: 0
            if (st.dialogueQIndex + 1 < qCount) st.copy(dialogueQIndex = st.dialogueQIndex + 1) else st
        }
    }

    fun playLessonAudio(text: String, slow: Boolean = false) {
        val lang = lessonFlow.value.unit?.lang ?: uiState.value.lang
        speechPlayer.play(lang, text, null, slow = slow)
    }

    fun selectBuildTile(idx: Int) {
        lessonFlow.update { st ->
            if (st.buildRevealed || idx in st.buildSelectedIndices) st
            else st.copy(buildSelectedIndices = st.buildSelectedIndices + idx)
        }
    }

    fun deselectBuildTile(trayPos: Int) {
        lessonFlow.update { st ->
            if (st.buildRevealed) st
            else st.copy(buildSelectedIndices = st.buildSelectedIndices.filterIndexed { i, _ -> i != trayPos })
        }
    }

    fun clearBuildTiles() {
        lessonFlow.update { it.copy(buildSelectedIndices = emptyList()) }
    }

    fun updateBuildTyped(v: String) {
        lessonFlow.update { it.copy(buildTypedText = v) }
    }

    fun toggleBuildMode() {
        lessonFlow.update { it.copy(buildUseTyping = !it.buildUseTyping) }
    }

    fun toggleBuildHint() {
        lessonFlow.update { it.copy(buildHintVisible = !it.buildHintVisible) }
    }

    fun peekLessonGloss(banner: String) {
        lessonFlow.update { it.copy(buildGlossBanner = banner) }
    }

    fun checkBuild() {
        val st = lessonFlow.value
        val u = st.unit ?: return
        val item = u.builds.getOrNull(st.buildIndex) ?: return
        val ok = if (st.buildUseTyping || item.kind == "text") {
            AnswerNormalizer.matchesTextAnswer(u.lang, st.buildTypedText, item.accepted)
        } else {
            val selected = st.buildSelectedIndices.mapNotNull { st.buildBank.getOrNull(it) }
            AnswerNormalizer.matchesTileTokens(u.lang, selected, item.tokens, item.accepted)
        }
        lessonFlow.update { it.copy(buildRevealed = true, buildCorrect = ok) }
        playLessonAudio(item.target, false)
    }

    fun nextBuild() {
        speechPlayer.stop()
        voiceCoach.clear()
        val st = lessonFlow.value
        val u = st.unit ?: return
        val nextIdx = st.buildIndex + 1
        if (nextIdx >= u.builds.size) {
            goLessonStage(LessonStage.DIALOGUE)
        } else {
            val nxt = u.builds[nextIdx]
            lessonFlow.update {
                it.copy(
                    buildIndex = nextIdx,
                    buildBank = (nxt.tokens + nxt.distractors).shuffled(),
                    buildSelectedIndices = emptyList(),
                    buildTypedText = "",
                    buildUseTyping = nxt.kind == "text",
                    buildRevealed = false,
                    buildCorrect = null,
                    buildHintVisible = false,
                    buildGlossBanner = null,
                )
            }
        }
    }

    fun playLessonDialogue(slow: Boolean) {
        val u = lessonFlow.value.unit ?: return
        speechPlayer.playDialogue(u.lang, u.dialogue.turns, slow = slow)
        lessonFlow.update { it.copy(playsUsed = it.playsUsed + 1) }
    }

    fun toggleLessonTranscript() {
        lessonFlow.update { it.copy(showDialogueTranscript = !it.showDialogueTranscript) }
    }

    fun answerDialogueQ(qIdx: Int, optIdx: Int) {
        lessonFlow.update { it.copy(dialogueAnswers = it.dialogueAnswers + (qIdx to optIdx)) }
    }

    fun selectCheckoutTile(idx: Int) {
        lessonFlow.update { st ->
            if (st.checkoutRevealed || idx in st.checkoutSelectedIndices) st
            else st.copy(checkoutSelectedIndices = st.checkoutSelectedIndices + idx)
        }
    }

    fun deselectCheckoutTile(trayPos: Int) {
        lessonFlow.update { st ->
            if (st.checkoutRevealed) st
            else st.copy(checkoutSelectedIndices = st.checkoutSelectedIndices.filterIndexed { i, _ -> i != trayPos })
        }
    }

    fun clearCheckoutTiles() {
        lessonFlow.update { it.copy(checkoutSelectedIndices = emptyList()) }
    }

    fun updateCheckoutTyped(v: String) {
        lessonFlow.update { it.copy(checkoutTypedText = v) }
    }

    fun toggleCheckoutMode() {
        lessonFlow.update { it.copy(checkoutUseTyping = !it.checkoutUseTyping) }
    }

    fun checkCheckout() {
        val st = lessonFlow.value
        val u = st.unit ?: return
        val co = u.checkout
        val ok = if (st.checkoutUseTyping) {
            AnswerNormalizer.matchesTextAnswer(u.lang, st.checkoutTypedText, co.accepted)
        } else {
            val selected = st.checkoutSelectedIndices.mapNotNull { st.checkoutBank.getOrNull(it) }
            AnswerNormalizer.matchesTileTokens(u.lang, selected, co.tokens, co.accepted)
        }
        lessonFlow.update { it.copy(checkoutRevealed = true, checkoutCorrect = ok) }
        playLessonAudio(co.sample, false)
    }

    fun nextUnitInLesson() {
        val cur = lessonFlow.value.unit ?: return
        val units = uiState.value.content.guidedUnits
        val nxt = units.firstOrNull { it.ord == cur.ord + 1 }
        if (nxt != null) openGuidedUnit(nxt) else closeLesson()
    }

    // --- LANGUAGE TRANSFER PLAYER FLOW ---

    fun openLtScreen(trackNum: Int? = null) {
        ltScreenFlow.value = true
        if (trackNum != null) {
            val t = uiState.value.content.ltTracks.firstOrNull { it.trackNum == trackNum }
            if (t != null && ltPlayer.state.value.activeTrack?.trackNum != trackNum) {
                ltPlayer.loadAndPlay(t)
            }
        }
    }

    fun closeLtScreen() {
        ltScreenFlow.value = false
    }

    fun dismissLtMiniPlayer() {
        ltPlayer.dismiss()
    }

    fun isLtCached(track: LtTrackItem): Boolean = ltPlayer.isCached(track)

    fun selectAndToggleLtTrack(track: LtTrackItem) = ltPlayer.selectAndToggle(track)

    fun seekLtBy(deltaMs: Long) = ltPlayer.seekBy(deltaMs)

    fun seekLtTo(posMs: Long) = ltPlayer.seekTo(posMs)

    fun cycleLtSpeed() = ltPlayer.cycleSpeed()

    fun practiceLtTrack(track: LtTrackItem) {
        ltPlayer.stop()
        ltScreenFlow.value = false
        sprintFlow.value = SprintUiState(
            active = true,
            loading = true,
            kind = PracticeKind.I_PLUS_ONE,
            level = "A1",
            startedAtMs = System.currentTimeMillis(),
        )
        viewModelScope.launch {
            val cards = practiceEngine.buildLtTrackSprint(track)
            val firstBank = bankForCard(cards.firstOrNull())
            sprintFlow.update {
                it.copy(loading = false, cards = cards, index = 0, tileBank = firstBank, finished = cards.isEmpty())
            }
        }
    }

    // --- SPRINT FLOW ---

    private fun bankForCard(card: DrillCard?): List<String> {
        val wt = card?.style as? PromptStyle.WordTiles ?: return emptyList()
        return (wt.correctTokens + wt.distractorTokens).shuffled()
    }

    fun startSprint(
        kind: PracticeKind,
        levelOverride: String? = null,
        linkedStep: PathStepInfo? = null,
    ) {
        if (kind == PracticeKind.HANDWRITING) {
            val deck = when (levelOverride) {
                "Stage0", "Kana", null -> "Hiragana"
                else -> levelOverride
            }
            openStrokeStudio(deck)
            return
        }
        val snap = uiState.value
        val lang = snap.lang
        val lvl = when {
            levelOverride == "Stage0" -> lang.levels.first()
            levelOverride != null -> levelOverride
            else -> snap.level
        }
        val actualKind = if (levelOverride == "Stage0") PracticeKind.STAGE0 else kind
        val itemCount = if (actualKind == PracticeKind.CHECKPOINT) 20 else 10
        voiceCoach.clear()

        sprintFlow.value = SprintUiState(
            active = true,
            loading = true,
            kind = actualKind,
            level = lvl,
            linkedStep = linkedStep,
            startedAtMs = System.currentTimeMillis(),
        )

        viewModelScope.launch {
            val scopeToUse = if (actualKind == PracticeKind.CHECKPOINT) PoolScope.OPEN_SANDBOX else snap.prefs.poolScope
            val cards = practiceEngine.buildSprint(lang, lvl, actualKind, count = itemCount, scope = scopeToUse)
            val firstBank = bankForCard(cards.firstOrNull())
            sprintFlow.update {
                it.copy(
                    loading = false,
                    cards = cards,
                    index = 0,
                    tileBank = firstBank,
                    finished = cards.isEmpty(),
                )
            }
            cards.firstOrNull()?.let { firstCard ->
                if (firstCard.tag.contains("Listening")) {
                    playCurrentAudio()
                }
            }
        }
    }

    fun startCheckpoint(level: String) {
        startSprint(PracticeKind.CHECKPOINT, levelOverride = level)
    }

    fun startPathStep(step: PathStepInfo) {
        when (step.kind) {
            "unit" -> openGuidedUnitById(step.stepId)
            "read", "listen" -> {
                val p = uiState.value.content.passages.firstOrNull { it.id == step.stepId }
                if (p != null) {
                    openPassage(p)
                } else {
                    startSprint(PracticeKind.TODAY_MIX, linkedStep = step)
                }
            }
            "kana", "phonics" -> startSprint(PracticeKind.STAGE0, levelOverride = "Stage0", linkedStep = step)
            else -> startSprint(PracticeKind.TODAY_MIX, linkedStep = step)
        }
    }

    fun doTenMore() {
        val s = sprintFlow.value
        startSprint(s.kind, if (s.kind == PracticeKind.STAGE0) "Stage0" else s.level)
    }

    fun closeSprint() {
        speechPlayer.stop()
        voiceCoach.clear()
        sprintFlow.value = SprintUiState()
    }

    fun toggleHint() {
        sprintFlow.update { it.copy(hintVisible = !it.hintVisible) }
    }

    fun toggleRevealListeningText() {
        sprintFlow.update { it.copy(revealListeningText = !it.revealListeningText) }
    }

    fun toggleSlowAudio() {
        sprintFlow.update { it.copy(slowAudio = !it.slowAudio) }
        playCurrentAudio()
    }

    fun playCurrentAudio(forceSlow: Boolean? = null) {
        val s = sprintFlow.value
        val card = s.currentCard ?: return
        val txt = card.audioText ?: card.targetLanguagePrompt ?: return
        speechPlayer.play(card.lang, txt, card.tatoebaAudioId, slow = forceSlow ?: s.slowAudio)
    }

    fun updateTypedText(v: String) {
        sprintFlow.update { it.copy(typedText = v) }
    }

    fun submitChoice(optIdx: Int) {
        val s = sprintFlow.value
        if (s.revealed) return
        val card = s.currentCard ?: return
        val choice = card.style as? PromptStyle.Choice ?: return
        val correct = optIdx == choice.correctIndex
        finalizeAnswer(card, correct, selectedOption = optIdx)
    }

    fun submitText() {
        val s = sprintFlow.value
        if (s.revealed) return
        val card = s.currentCard ?: return
        val ti = card.style as? PromptStyle.TextInput ?: return
        val correct = AnswerNormalizer.matchesTextAnswer(card.lang, s.typedText, ti.acceptedAnswers)
        finalizeAnswer(card, correct, selectedOption = null)
    }

    fun selectSprintTile(idx: Int) {
        sprintFlow.update { s ->
            if (s.revealed || idx in s.selectedTileIndices) s
            else s.copy(selectedTileIndices = s.selectedTileIndices + idx)
        }
    }

    fun deselectSprintTile(trayPos: Int) {
        sprintFlow.update { s ->
            if (s.revealed) s
            else s.copy(selectedTileIndices = s.selectedTileIndices.filterIndexed { i, _ -> i != trayPos })
        }
    }

    fun clearSprintTiles() {
        sprintFlow.update { it.copy(selectedTileIndices = emptyList()) }
    }

    fun submitSprintTiles() {
        val s = sprintFlow.value
        if (s.revealed) return
        val card = s.currentCard ?: return
        val wt = card.style as? PromptStyle.WordTiles ?: return
        val selected = s.selectedTileIndices.mapNotNull { s.tileBank.getOrNull(it) }
        val correct = AnswerNormalizer.matchesTileTokens(card.lang, selected, wt.correctTokens, wt.acceptedJoined)
        finalizeAnswer(card, correct, selectedOption = null)
    }

    fun peekSprintWord(seg: String) {
        val card = sprintFlow.value.currentCard ?: return
        val cachedGloss = card.glossMap[seg]
        if (cachedGloss != null) {
            sprintFlow.update { it.copy(peekedToken = seg, peekGloss = cachedGloss, peekedCurrentCard = true) }
            speechPlayer.play(card.lang, seg, null, slow = false)
            return
        }
        viewModelScope.launch {
            val found = contentDb.lookupWordGloss(card.lang, seg) ?: "$seg — tap Hear for audio"
            sprintFlow.update { it.copy(peekedToken = seg, peekGloss = found, peekedCurrentCard = true) }
            speechPlayer.play(card.lang, seg, null, slow = false)
        }
    }

    fun rateCurrentCard(rating: Rating) {
        val card = sprintFlow.value.currentCard ?: return
        sprintFlow.update { it.copy(chosenRating = rating) }
        viewModelScope.launch {
            practiceEngine.recordCardOutcome(card, rating = rating, secondsSpent = 5)
            SparkWidgetProvider.requestRefresh(appContext)
        }
    }

    private fun finalizeAnswer(card: DrillCard, correct: Boolean, selectedOption: Int?) {
        val s = sprintFlow.value
        val shouldRequeue = !correct && card.id !in s.requeuedIds && s.cards.size < 16
        val nextCards = if (shouldRequeue) s.cards + card.copy(id = "${card.id}_retry") else s.cards
        val nextRequeued = if (shouldRequeue) s.requeuedIds + card.id + "${card.id}_retry" else s.requeuedIds
        val defaultRating = when {
            !correct -> Rating.AGAIN
            s.peekedCurrentCard -> Rating.HARD
            else -> Rating.GOOD
        }

        sprintFlow.update {
            it.copy(
                cards = nextCards,
                requeuedIds = nextRequeued,
                selectedOption = selectedOption,
                revealed = true,
                wasCorrect = correct,
                chosenRating = defaultRating,
                correctCount = it.correctCount + if (correct) 1 else 0,
                answeredCount = it.answeredCount + 1,
            )
        }
        playCurrentAudio()
        viewModelScope.launch {
            practiceEngine.recordCardOutcome(card, rating = defaultRating, secondsSpent = 18)
            SparkWidgetProvider.requestRefresh(appContext)
        }
    }

    fun nextCard() {
        speechPlayer.stop()
        voiceCoach.clear()
        val s = sprintFlow.value
        val nextIdx = s.index + 1
        if (nextIdx >= s.cards.size) {
            sprintFlow.update { it.copy(finished = true, revealed = false) }
            if (s.kind == PracticeKind.CHECKPOINT && s.answeredCount > 0) {
                val pct = (s.correctCount * 100 / s.answeredCount).coerceIn(0, 100)
                val durSec = ((System.currentTimeMillis() - s.startedAtMs).coerceAtLeast(1000L) / 1000L).toInt()
                val langCode = s.cards.firstOrNull()?.lang?.code ?: uiState.value.lang.code
                viewModelScope.launch {
                    checkpointDao.upsert(
                        CheckpointResultEntity(
                            id = "${langCode}_${s.level}_${System.currentTimeMillis()}",
                            lang = langCode,
                            level = s.level,
                            score = s.correctCount,
                            total = s.answeredCount,
                            durationSec = durSec,
                            passed = pct >= 75,
                            completedEpochMs = System.currentTimeMillis(),
                        )
                    )
                }
            }
            s.linkedStep?.let { step ->
                viewModelScope.launch {
                    practiceEngine.markStepDone(step.lang, step.stepId)
                }
            }
        } else {
            val nextCard = s.cards[nextIdx]
            sprintFlow.update {
                it.copy(
                    index = nextIdx,
                    selectedOption = null,
                    typedText = "",
                    tileBank = bankForCard(nextCard),
                    selectedTileIndices = emptyList(),
                    peekedToken = null,
                    peekGloss = null,
                    peekedCurrentCard = false,
                    chosenRating = Rating.GOOD,
                    revealed = false,
                    wasCorrect = null,
                    hintVisible = false,
                    revealListeningText = false,
                )
            }
            if (nextCard.tag.contains("Listening")) {
                playCurrentAudio()
            }
        }
    }

    // --- VOICE COACH FLOW ---

    fun stopSpeaking() = voiceCoach.stopListening()

    fun speakForSprintCard() {
        val snap = uiState.value
        val card = snap.sprint.currentCard ?: return
        val accepted = when (val st = card.style) {
            is PromptStyle.TextInput -> st.acceptedAnswers
            is PromptStyle.WordTiles -> st.acceptedJoined
            else -> emptyList()
        }
        val target = card.audioText ?: accepted.firstOrNull() ?: return
        voiceCoach.startListening(
            lang = card.lang,
            targetText = target,
            accepted = accepted,
            azureKey = snap.prefs.azureSpeechKey,
            azureRegion = snap.prefs.azureSpeechRegion,
            onAutoMatched = { eval ->
                if (!sprintFlow.value.revealed) {
                    sprintFlow.update { it.copy(typedText = eval.transcript) }
                    finalizeAnswer(card, true, null)
                }
            },
        )
    }

    fun speakForLessonBuild() {
        val snap = uiState.value
        val unit = snap.lesson.unit ?: return
        val item = unit.builds.getOrNull(snap.lesson.buildIndex) ?: return
        voiceCoach.startListening(
            lang = unit.lang,
            targetText = item.target,
            accepted = item.accepted + item.target,
            azureKey = snap.prefs.azureSpeechKey,
            azureRegion = snap.prefs.azureSpeechRegion,
            onAutoMatched = { eval ->
                if (!lessonFlow.value.buildRevealed) {
                    lessonFlow.update {
                        it.copy(
                            buildUseTyping = true,
                            buildTypedText = eval.transcript,
                            buildRevealed = true,
                            buildCorrect = true,
                        )
                    }
                    playLessonAudio(item.target, false)
                }
            },
        )
    }

    fun speakForLessonCheckout() {
        val snap = uiState.value
        val unit = snap.lesson.unit ?: return
        val co = unit.checkout
        voiceCoach.startListening(
            lang = unit.lang,
            targetText = co.sample,
            accepted = co.accepted + co.sample,
            azureKey = snap.prefs.azureSpeechKey,
            azureRegion = snap.prefs.azureSpeechRegion,
            onAutoMatched = { eval ->
                if (!lessonFlow.value.checkoutRevealed) {
                    lessonFlow.update {
                        it.copy(
                            checkoutUseTyping = true,
                            checkoutTypedText = eval.transcript,
                            checkoutRevealed = true,
                            checkoutCorrect = true,
                        )
                    }
                    playLessonAudio(co.sample, false)
                }
            },
        )
    }

    fun compareVoiceWithNative(nativeText: String, audioId: Int?) {
        val wavPath = voiceCoach.state.value.mirrorWavPath
        val lang = uiState.value.lang
        if (!wavPath.isNullOrBlank()) {
            speechPlayer.playLocalFileOrUrl(wavPath, false)
            viewModelScope.launch {
                kotlinx.coroutines.delay(2200L)
                if (nativeText.isNotBlank()) {
                    speechPlayer.play(lang, nativeText, audioId, slow = false)
                }
            }
        } else if (nativeText.isNotBlank()) {
            speechPlayer.play(lang, nativeText, audioId, slow = false)
        }
    }

    // --- STROKE STUDIO FLOW ---

    fun openStrokeStudio(deck: String = "Hiragana") {
        speechPlayer.stop()
        strokeStudioFlow.value = StrokeStudioUiState(active = true, loading = true, selectedDeck = deck)
        viewModelScope.launch {
            val cards = strokeRepo.getDeck(deck, limit = 30)
            strokeStudioFlow.value = StrokeStudioUiState(
                active = true,
                loading = false,
                selectedDeck = deck,
                cards = cards,
                index = 0,
                strokeIndex = 0,
            )
            cards.firstOrNull()?.let { speechPlayer.play(Lang.JP, it.char, null, slow = false) }
        }
    }

    fun selectStrokeDeck(deck: String) = openStrokeStudio(deck)

    fun closeStrokeStudio() {
        speechPlayer.stop()
        strokeStudioFlow.value = StrokeStudioUiState()
    }

    fun toggleStrokeGuide() {
        strokeStudioFlow.update { it.copy(guideOn = !it.guideOn) }
    }

    fun resetCurrentCharacterStrokes() {
        strokeStudioFlow.update {
            it.copy(strokeIndex = 0, missCountOnStroke = 0, hintText = null, completedCurrent = false)
        }
    }

    fun playStrokeCharAudio() {
        val cur = strokeStudioFlow.value.current ?: return
        speechPlayer.play(Lang.JP, cur.char, null, slow = false)
    }

    fun submitUserStroke(ptsIn109: List<Pt>) {
        val st = strokeStudioFlow.value
        val cur = st.current ?: return
        if (st.completedCurrent) return
        val targetSvg = cur.strokesSvg.getOrNull(st.strokeIndex) ?: return
        val check = StrokeEvaluator.evaluateStroke(ptsIn109, targetSvg)
        if (!check.accepted) {
            strokeStudioFlow.update {
                it.copy(missCountOnStroke = it.missCountOnStroke + 1, hintText = check.hint)
            }
            return
        }
        val nextStroke = st.strokeIndex + 1
        val done = nextStroke >= cur.strokesSvg.size
        strokeStudioFlow.update {
            it.copy(
                strokeIndex = nextStroke,
                missCountOnStroke = 0,
                hintText = if (done) null else "Stroke $nextStroke ✓",
                completedCurrent = done,
            )
        }
        if (done) {
            speechPlayer.play(Lang.JP, cur.char, null, slow = false)
            viewModelScope.launch {
                practiceEngine.recordStrokeMastery(cur.char, st.selectedDeck, Rating.GOOD)
                SparkWidgetProvider.requestRefresh(appContext)
            }
        }
    }

    fun nextStrokeCharacter() {
        val st = strokeStudioFlow.value
        if (st.cards.isEmpty()) return
        val nxtIdx = (st.index + 1) % st.cards.size
        strokeStudioFlow.update {
            it.copy(index = nxtIdx, strokeIndex = 0, missCountOnStroke = 0, hintText = null, completedCurrent = false)
        }
        st.cards.getOrNull(nxtIdx)?.let { speechPlayer.play(Lang.JP, it.char, null, slow = false) }
    }

    // --- BACKUP & AZURE SETTINGS ---

    fun setAzureConfig(key: String, region: String) {
        viewModelScope.launch {
            prefsRepo.setAzureSpeechConfig(key, region)
            backupNoticeFlow.value = if (key.isBlank()) {
                "Cleared Azure key — using device SpeechRecognizer."
            } else {
                "Saved Azure Speech key ($region)."
            }
        }
    }

    fun exportBackupToUri(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val payload = backupManager.exportJson()
                appContext.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(payload.toByteArray(Charsets.UTF_8))
                } ?: error("Unable to open destination file")
            }.onSuccess {
                backupNoticeFlow.value = "Exported SPARK progress backup (.json)."
            }.onFailure { err ->
                backupNoticeFlow.value = "Export failed: ${err.message}"
            }
        }
    }

    fun importBackupFromUri(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val raw = appContext.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                    it.readText()
                } ?: error("Unable to read backup file")
                backupManager.importJson(raw).getOrThrow()
            }.onSuccess { count ->
                backupNoticeFlow.value = "Restored $count records from backup."
                SparkWidgetProvider.requestRefresh(appContext)
            }.onFailure { err ->
                backupNoticeFlow.value = "Import failed: ${err.message}"
            }
        }
    }

    // --- READER & LIVE NEWS FLOW ---

    fun setReaderFilter(f: String) {
        readerFlow.update { it.copy(filter = f) }
    }

    fun setReadSegment(seg: Int) {
        readerFlow.update { it.copy(readSegment = seg, liveNewsError = null) }
        if (seg == 1 && uiState.value.liveNews.isEmpty()) {
            refreshLiveNews()
        }
    }

    fun refreshLiveNews() {
        val lang = uiState.value.lang
        readerFlow.update { it.copy(liveNewsLoading = true, liveNewsError = null) }
        viewModelScope.launch {
            val res = liveNewsRepo.refresh(lang)
            readerFlow.update {
                it.copy(
                    liveNewsLoading = false,
                    liveNewsError = res.exceptionOrNull()?.let { e -> "Offline or feed error (${e.message ?: "check Wi-Fi"})" },
                )
            }
        }
    }

    fun openLiveNewsItem(item: LiveNewsItem) {
        viewModelScope.launch {
            val passage = liveNewsRepo.toPassageItem(item)
            openPassageInternal(passage, externalAudioUrl = item.audioUrl)
        }
    }

    fun openPassage(passage: PassageItem) {
        openPassageInternal(passage, externalAudioUrl = null)
    }

    private fun openPassageInternal(passage: PassageItem, externalAudioUrl: String?) {
        readerFlow.update {
            it.copy(
                passage = passage,
                displayLines = passage.lines,
                externalAudioUrl = externalAudioUrl,
                lookup = null,
                showTranslation = false,
                answers = emptyMap(),
            )
        }
        val showFuri = uiState.value.prefs.showJpFurigana
        if (passage.lang == Lang.JP && showFuri) {
            viewModelScope.launch {
                val annotated = contentDb.annotateJapaneseFurigana(passage.lines)
                readerFlow.update { st ->
                    if (st.passage?.id == passage.id) st.copy(displayLines = annotated) else st
                }
            }
        }
    }

    fun toggleJpFurigana() {
        val p = readerFlow.value.passage ?: return
        val nextShow = !uiState.value.prefs.showJpFurigana
        viewModelScope.launch {
            prefsRepo.setShowJpFurigana(nextShow)
            val lines = if (nextShow && p.lang == Lang.JP) {
                contentDb.annotateJapaneseFurigana(p.lines)
            } else {
                p.lines
            }
            readerFlow.update { st ->
                if (st.passage?.id == p.id) st.copy(displayLines = lines) else st
            }
        }
    }

    fun playPassageBroadcastAudio(slow: Boolean = false) {
        val url = readerFlow.value.externalAudioUrl ?: return
        speechPlayer.playLocalFileOrUrl(url, slow = slow)
    }

    fun closePassage() {
        speechPlayer.stop()
        readerFlow.update {
            it.copy(
                passage = null,
                displayLines = emptyList(),
                externalAudioUrl = null,
                lookup = null,
                showTranslation = false,
                answers = emptyMap(),
            )
        }
    }

    fun toggleTranslation() {
        readerFlow.update { it.copy(showTranslation = !it.showTranslation) }
    }

    fun playPassage(slow: Boolean = false) {
        val p = readerFlow.value.passage ?: return
        val full = p.lines.joinToString(" ")
        speechPlayer.play(p.lang, full, null, slow = slow)
    }

    fun lookupPhrase(phrase: String, glossaryMeaning: String?) {
        val snap = uiState.value
        val key = "${snap.lang.code}:${phrase.lowercase()}"
        val tracked = snap.fsrsCards.any { it.itemKey == key }
        readerFlow.update {
            it.copy(
                lookup = ReaderLookup(
                    phrase = phrase,
                    meaning = glossaryMeaning ?: "Looking up…",
                    alreadyTracked = tracked,
                )
            )
        }
        speechPlayer.play(snap.lang, phrase, null, slow = false)
        if (glossaryMeaning == null) {
            viewModelScope.launch {
                val found = contentDb.lookupWordGloss(snap.lang, phrase)
                readerFlow.update { st ->
                    val lk = st.lookup
                    if (lk != null && lk.phrase == phrase) {
                        st.copy(lookup = lk.copy(meaning = found ?: "Tap + Review to track in your FSRS deck."))
                    } else st
                }
            }
        }
    }

    fun dismissLookup() {
        readerFlow.update { it.copy(lookup = null) }
    }

    fun addLookupToReview() {
        val p = readerFlow.value.passage ?: return
        val lk = readerFlow.value.lookup ?: return
        viewModelScope.launch {
            practiceEngine.trackReaderWordForReview(p.lang, p.level, lk.phrase)
            readerFlow.update { st ->
                st.copy(lookup = st.lookup?.copy(alreadyTracked = true))
            }
            SparkWidgetProvider.requestRefresh(appContext)
        }
    }

    fun answerPassageQuestion(qIdx: Int, optIdx: Int) {
        val p = readerFlow.value.passage ?: return
        readerFlow.update {
            it.copy(answers = it.answers + (qIdx to optIdx))
        }
        // Mark passage completed once all questions have been answered
        if (readerFlow.value.answers.size >= p.questions.size) {
            viewModelScope.launch {
                practiceEngine.markStepDone(p.lang, p.id)
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        speechPlayer.stop()
        ltPlayer.stop()
    }
}

private data class Tuple5<A, B, C, D, E>(val a: A, val b: B, val c: C, val d: D, val e: E)
