package app.spark.lang.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.spark.lang.audio.SpeechPlayer
import app.spark.lang.core.domain.AnswerNormalizer
import app.spark.lang.core.domain.DrillCard
import app.spark.lang.core.domain.Lang
import app.spark.lang.core.domain.MemoryBand
import app.spark.lang.core.domain.PassageItem
import app.spark.lang.core.domain.PathStepInfo
import app.spark.lang.core.domain.PracticeKind
import app.spark.lang.core.domain.PromptStyle
import app.spark.lang.core.domain.SyllabusLevelInfo
import app.spark.lang.core.domain.ThemeMode
import app.spark.lang.data.content.ContentDatabase
import app.spark.lang.data.content.LevelCounts
import app.spark.lang.data.user.ActivityDao
import app.spark.lang.data.user.AppPrefsRepository
import app.spark.lang.data.user.DailyActivityEntity
import app.spark.lang.data.user.FsrsDao
import app.spark.lang.data.user.FsrsEntity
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
    val filter: String = "All",
    val lookup: ReaderLookup? = null,
    val showTranslation: Boolean = false,
    val answers: Map<Int, Int> = emptyMap(),
)

data class DashboardContentState(
    val levelCounts: Map<String, LevelCounts> = emptyMap(),
    val passages: List<PassageItem> = emptyList(),
    val syllabus: List<SyllabusLevelInfo> = emptyList(),
    val pathSteps: List<PathStepInfo> = emptyList(),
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
) {
    val lang: Lang get() = prefs.activeLang
    val level: String get() = prefs.levelFor(lang)
    val knownWordsSet: Set<String>
        get() = fsrsCards.map { it.itemKey.substringAfter(":").lowercase() }.toSet()
    val knownLongTermCount: Int
        get() = fsrsCards.count { MemoryBand.fromStability(it.stability) == MemoryBand.KNOWN }
    val learningCount: Int
        get() = fsrsCards.count { MemoryBand.fromStability(it.stability) == MemoryBand.LEARNING }
    val dueCount: Int
        get() {
            val now = System.currentTimeMillis()
            return fsrsCards.count { it.dueEpochMs <= now }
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
    private val practiceEngine: PracticeEngine,
    private val speechPlayer: SpeechPlayer,
) : ViewModel() {

    private val selectedTab = MutableStateFlow(SparkTab.TODAY)
    private val practiceLevelOverride = MutableStateFlow<String?>(null)
    private val contentFlow = MutableStateFlow(DashboardContentState())
    private val sprintFlow = MutableStateFlow(SprintUiState())
    private val readerFlow = MutableStateFlow(ReaderUiState())

    private val fsrsFlow = prefsRepo.prefs.flatMapLatest { p ->
        fsrsDao.observeAllForLang(p.activeLang.code)
    }
    private val stepsFlow = prefsRepo.prefs.flatMapLatest { p ->
        stepDao.observeCompletedIds(p.activeLang.code)
    }

    val uiState: StateFlow<MainUiState> = combine(
        combine(prefsRepo.prefs, selectedTab, fsrsFlow, activityDao.observeRecent(), activityDao.observeTotalSeconds()) { prefs, tab, fsrs, act, totalSec ->
            Tuple5(prefs, tab, fsrs, buildDayBars(act), totalSec / 60)
        },
        combine(stepsFlow, contentFlow, practiceLevelOverride, sprintFlow, readerFlow) { steps, content, pLvl, sprint, reader ->
            Tuple5(steps.toSet(), content, pLvl, sprint, reader)
        }
    ) { left, right ->
        val (prefs, tab, fsrs, bars, mins) = left
        val (doneSteps, content, pLvl, sprint, reader) = right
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
        contentFlow.value = DashboardContentState(
            levelCounts = countsMap,
            passages = passages,
            syllabus = syllabus,
            pathSteps = steps,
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

    // --- SPRINT FLOW ---

    fun startSprint(
        kind: PracticeKind,
        levelOverride: String? = null,
        linkedStep: PathStepInfo? = null,
    ) {
        val snap = uiState.value
        val lang = snap.lang
        val lvl = when {
            levelOverride == "Stage0" -> lang.levels.first()
            levelOverride != null -> levelOverride
            else -> snap.level
        }
        val actualKind = if (levelOverride == "Stage0") PracticeKind.STAGE0 else kind

        sprintFlow.value = SprintUiState(
            active = true,
            loading = true,
            kind = actualKind,
            level = lvl,
            linkedStep = linkedStep,
            startedAtMs = System.currentTimeMillis(),
        )

        viewModelScope.launch {
            val cards = practiceEngine.buildSprint(lang, lvl, actualKind, count = 10)
            sprintFlow.update {
                it.copy(
                    loading = false,
                    cards = cards,
                    index = 0,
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

    fun startPathStep(step: PathStepInfo) {
        when (step.kind) {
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

    private fun finalizeAnswer(card: DrillCard, correct: Boolean, selectedOption: Int?) {
        val s = sprintFlow.value
        val shouldRequeue = !correct && card.id !in s.requeuedIds && s.cards.size < 16
        val nextCards = if (shouldRequeue) s.cards + card.copy(id = "${card.id}_retry") else s.cards
        val nextRequeued = if (shouldRequeue) s.requeuedIds + card.id + "${card.id}_retry" else s.requeuedIds

        sprintFlow.update {
            it.copy(
                cards = nextCards,
                requeuedIds = nextRequeued,
                selectedOption = selectedOption,
                revealed = true,
                wasCorrect = correct,
                correctCount = it.correctCount + if (correct) 1 else 0,
                answeredCount = it.answeredCount + 1,
            )
        }
        playCurrentAudio()
        viewModelScope.launch {
            practiceEngine.recordCardOutcome(card, correct, secondsSpent = 18)
            SparkWidgetProvider.requestRefresh(appContext)
        }
    }

    fun nextCard() {
        speechPlayer.stop()
        val s = sprintFlow.value
        val nextIdx = s.index + 1
        if (nextIdx >= s.cards.size) {
            sprintFlow.update { it.copy(finished = true, revealed = false) }
            s.linkedStep?.let { step ->
                viewModelScope.launch {
                    practiceEngine.markStepDone(step.lang, step.stepId)
                }
            }
        } else {
            sprintFlow.update {
                it.copy(
                    index = nextIdx,
                    selectedOption = null,
                    typedText = "",
                    revealed = false,
                    wasCorrect = null,
                    hintVisible = false,
                    revealListeningText = false,
                )
            }
            val nextCard = s.cards[nextIdx]
            if (nextCard.tag.contains("Listening")) {
                playCurrentAudio()
            }
        }
    }

    // --- READER FLOW ---

    fun setReaderFilter(f: String) {
        readerFlow.update { it.copy(filter = f) }
    }

    fun openPassage(passage: PassageItem) {
        readerFlow.value = ReaderUiState(
            passage = passage,
            filter = readerFlow.value.filter,
        )
    }

    fun closePassage() {
        speechPlayer.stop()
        readerFlow.update { it.copy(passage = null, lookup = null, showTranslation = false, answers = emptyMap()) }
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
                    meaning = glossaryMeaning ?: "Tap + Review to track in your personal FSRS deck.",
                    alreadyTracked = tracked,
                )
            )
        }
        speechPlayer.play(snap.lang, phrase, null, slow = false)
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
    }
}

private data class Tuple5<A, B, C, D, E>(val a: A, val b: B, val c: C, val d: D, val e: E)
