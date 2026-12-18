package app.spark.lang.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.spark.lang.core.domain.AnswerNormalizer
import app.spark.lang.core.domain.Lang
import app.spark.lang.core.domain.MemoryBand
import app.spark.lang.core.domain.PathStepInfo
import app.spark.lang.core.domain.PracticeKind
import app.spark.lang.core.domain.ThemeMode
import app.spark.lang.ui.theme.AtkinsonFontFamily
import app.spark.lang.ui.theme.LiterataFontFamily
import app.spark.lang.ui.theme.LocalSparkColors
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SparkRoot(viewModel: SparkViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val c = LocalSparkColors.current
    var showLevelSheet by remember { mutableStateOf(false) }

    // Full-screen routes take priority over the 4-tab scaffold
    if (state.sprint.active) {
        SessionScreen(
            sprint = state.sprint,
            onClose = viewModel::closeSprint,
            onSelectChoice = viewModel::submitChoice,
            onTypedChange = viewModel::updateTypedText,
            onSubmitText = viewModel::submitText,
            onPlayAudio = { viewModel.playCurrentAudio() },
            onToggleSlow = viewModel::toggleSlowAudio,
            onToggleHint = viewModel::toggleHint,
            onToggleRevealText = viewModel::toggleRevealListeningText,
            onNext = viewModel::nextCard,
            onTenMore = viewModel::doTenMore,
        )
        return
    }

    val openPassage = state.reader.passage
    if (openPassage != null) {
        PassageReaderScreen(
            passage = openPassage,
            readerState = state.reader,
            knownWords = state.knownWordsSet,
            fsrsCards = state.fsrsCards,
            onBack = viewModel::closePassage,
            onPlayPassage = viewModel::playPassage,
            onLookupPhrase = viewModel::lookupPhrase,
            onDismissLookup = viewModel::dismissLookup,
            onAddToReview = viewModel::addLookupToReview,
            onToggleTranslation = viewModel::toggleTranslation,
            onAnswerQuestion = viewModel::answerPassageQuestion,
        )
        return
    }

    Scaffold(
        containerColor = c.ground,
        bottomBar = {
            SparkBottomBar(
                activeTab = state.tab,
                onSelect = viewModel::selectTab,
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .statusBarsPadding()
        ) {
            when (state.tab) {
                SparkTab.TODAY -> TodayScreen(
                    state = state,
                    onSwitchLang = viewModel::switchLang,
                    onOpenLevelPicker = { showLevelSheet = true },
                    onCycleTheme = viewModel::cycleTheme,
                    onStartToday = { viewModel.startSprint(PracticeKind.TODAY_MIX) },
                    onStartListening = { viewModel.startSprint(PracticeKind.LISTENING) },
                    onStartStage0 = { viewModel.startSprint(PracticeKind.STAGE0, levelOverride = "Stage0") },
                    onStartStep = viewModel::startPathStep,
                )
                SparkTab.PRACTICE -> PracticeScreen(
                    state = state,
                    onSwitchLang = viewModel::switchLang,
                    onSelectLevel = viewModel::selectPracticeLevel,
                    onStartPractice = { kind ->
                        val lvl = state.practiceSelectedLevel
                        viewModel.startSprint(kind, levelOverride = lvl)
                    },
                )
                SparkTab.READ -> ReadScreen(
                    state = state,
                    onSwitchLang = viewModel::switchLang,
                    onSelectFilter = viewModel::setReaderFilter,
                    onOpenPassage = viewModel::openPassage,
                )
                SparkTab.PROGRESS -> ProgressScreen(
                    state = state,
                    onSwitchLang = viewModel::switchLang,
                    onSetTheme = viewModel::setTheme,
                    onStartStep = viewModel::startPathStep,
                )
            }
        }
    }

    if (showLevelSheet) {
        ModalBottomSheet(
            onDismissRequest = { showLevelSheet = false },
            containerColor = c.sheet,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 8.dp)
                    .navigationBarsPadding(),
            ) {
                Text(
                    text = "${state.lang.displayName} Target Level",
                    fontFamily = AtkinsonFontFamily,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = c.ink,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "All levels are unlocked. Switching only changes your Today target.",
                    fontFamily = AtkinsonFontFamily,
                    fontSize = 13.sp,
                    color = c.stone,
                )
                Spacer(Modifier.height(14.dp))
                state.lang.levels.forEach { lvl ->
                    val counts = state.content.levelCounts[lvl]
                    val selected = lvl == state.level
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                viewModel.selectLevel(lvl)
                                showLevelSheet = false
                            }
                            .padding(vertical = 13.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(
                                text = if (state.lang == Lang.FR) "DELF $lvl" else "JLPT $lvl",
                                fontFamily = AtkinsonFontFamily,
                                fontSize = 16.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                color = if (selected) c.jade else c.ink,
                            )
                            if (counts != null) {
                                Text(
                                    text = "${formatInt(counts.sentenceCount)} sentences · ${formatInt(counts.vocabCount)} words",
                                    fontFamily = AtkinsonFontFamily,
                                    fontSize = 12.5.sp,
                                    color = c.stone,
                                )
                            }
                        }
                        if (selected) {
                            Text(
                                text = "Active",
                                fontFamily = AtkinsonFontFamily,
                                fontSize = 12.5.sp,
                                color = c.jade,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                    HorizontalDivider(color = c.faint, thickness = 1.dp)
                }
                Spacer(Modifier.height(18.dp))
            }
        }
    }
}

@Composable
private fun TopLanguageHeader(
    lang: Lang,
    onSwitchLang: (Lang) -> Unit,
    rightSlot: @Composable () -> Unit,
) {
    val c = LocalSparkColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            Lang.entries.forEach { entry ->
                val on = entry == lang
                Column(
                    modifier = Modifier.clickable { onSwitchLang(entry) },
                    horizontalAlignment = Alignment.Start,
                ) {
                    Text(
                        text = entry.nativeName,
                        fontFamily = AtkinsonFontFamily,
                        fontSize = if (on) 18.sp else 15.5.sp,
                        fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (on) c.ink else c.dim,
                    )
                    Spacer(Modifier.height(3.dp))
                    Box(
                        modifier = Modifier
                            .width(if (on) 28.dp else 0.dp)
                            .height(2.dp)
                            .background(if (on) c.ink else Color.Transparent)
                    )
                }
            }
        }
        rightSlot()
    }
}

@Composable
private fun TodayScreen(
    state: MainUiState,
    onSwitchLang: (Lang) -> Unit,
    onOpenLevelPicker: () -> Unit,
    onCycleTheme: () -> Unit,
    onStartToday: () -> Unit,
    onStartListening: () -> Unit,
    onStartStage0: () -> Unit,
    onStartStep: (PathStepInfo) -> Unit,
) {
    val c = LocalSparkColors.current
    val lvlCounts = state.content.levelCounts[state.level]
    val totalVocab = lvlCounts?.vocabCount ?: if (state.lang == Lang.FR) 800 else 718
    val knownInLevel = state.fsrsCards.count {
        it.level == state.level && MemoryBand.fromStability(it.stability) != MemoryBand.NEW
    }
    val pct = if (totalVocab > 0) ((knownInLevel * 100.0) / totalVocab).toInt().coerceIn(0, 100) else 0
    val activeDays = state.dayBars.count { it.count > 0 }
    val nextStep = state.content.pathSteps.firstOrNull { !it.done }
    val themeLabel = when (state.prefs.themeMode) {
        ThemeMode.DARK -> "OLED"
        ThemeMode.LIGHT -> "Paper"
        ThemeMode.PHONE -> "Auto"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 14.dp),
    ) {
        TopLanguageHeader(lang = state.lang, onSwitchLang = onSwitchLang) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(99.dp))
                        .border(1.dp, c.line, RoundedCornerShape(99.dp))
                        .clickable { onCycleTheme() }
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = themeLabel,
                        fontFamily = AtkinsonFontFamily,
                        fontSize = 12.sp,
                        color = c.stone,
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(99.dp))
                        .border(1.dp, c.line, RoundedCornerShape(99.dp))
                        .clickable { onOpenLevelPicker() }
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = if (state.lang == Lang.FR) "DELF ${state.level} ▾" else "JLPT ${state.level} ▾",
                        fontFamily = AtkinsonFontFamily,
                        fontSize = 12.5.sp,
                        color = c.ink,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }

        Spacer(Modifier.height(24.dp))

        Text(
            text = "${if (state.lang == Lang.FR) "DELF ${state.level}" else "JLPT ${state.level}"} vocabulary encountered",
            fontFamily = AtkinsonFontFamily,
            fontSize = 12.5.sp,
            color = c.stone,
        )
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
        ) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = "$pct",
                    fontFamily = AtkinsonFontFamily,
                    fontSize = 62.sp,
                    lineHeight = 62.sp,
                    color = if (pct > 0) c.jade else c.ink,
                )
                Text(
                    text = "%",
                    fontFamily = AtkinsonFontFamily,
                    fontSize = 20.sp,
                    color = c.stone,
                    modifier = Modifier.padding(start = 4.dp, bottom = 10.dp),
                )
            }
            Column(horizontalAlignment = Alignment.End, modifier = Modifier.padding(bottom = 8.dp)) {
                Text(
                    text = "$knownInLevel of ${formatInt(totalVocab)} words",
                    fontFamily = AtkinsonFontFamily,
                    fontSize = 15.5.sp,
                    color = c.ink,
                )
                Text(
                    text = if (lvlCounts != null) "${formatInt(lvlCounts.sentenceCount)} level sentences offline" else "Offline bank ready",
                    fontFamily = AtkinsonFontFamily,
                    fontSize = 12.5.sp,
                    color = c.stone,
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        // 28-day non-punishing Momentum Bar Strip
        val maxDay = (state.dayBars.maxOfOrNull { it.count } ?: 10).coerceAtLeast(10)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(22.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            state.dayBars.forEachIndexed { idx, bar ->
                val isToday = idx == state.dayBars.lastIndex
                val frac = if (bar.count <= 0) 0.18f else (0.35f + 0.65f * (bar.count.toFloat() / maxDay.toFloat())).coerceIn(0.35f, 1f)
                val barColor = when {
                    bar.count <= 0 -> c.faint
                    isToday -> c.amber
                    else -> c.jade.copy(alpha = 0.78f)
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(frac)
                        .clip(RoundedCornerShape(2.dp))
                        .background(barColor)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                text = "$activeDays of last 28 days active",
                fontFamily = AtkinsonFontFamily,
                fontSize = 12.sp,
                color = c.stone,
            )
            Text(
                text = "No streak penalty",
                fontFamily = AtkinsonFontFamily,
                fontSize = 12.sp,
                color = c.dim,
            )
        }

        Spacer(Modifier.height(18.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MetricCol(
                modifier = Modifier.weight(1f),
                label = "FSRS due",
                value = "${state.dueCount}",
                sub = if (state.dueCount > 0) "ready now" else "all caught up",
                valueColor = if (state.dueCount > 0) c.amber else c.jade,
            )
            MetricCol(
                modifier = Modifier.weight(1f),
                label = "Practiced",
                value = if (state.totalMinutes >= 60) "${state.totalMinutes / 60}h ${state.totalMinutes % 60}m" else "${state.totalMinutes} min",
                sub = "total",
                valueColor = c.ink,
            )
            MetricCol(
                modifier = Modifier.weight(1f),
                label = "Long-term",
                value = "${state.knownLongTermCount}",
                sub = "known (21d+)",
                valueColor = c.jade,
            )
        }

        HorizontalDivider(color = c.line, thickness = 1.dp, modifier = Modifier.padding(vertical = 20.dp))

        if (nextStep != null) {
            Text(
                text = "NEXT IN SYLLABUS · ${nextStep.chapter.uppercase(Locale.US)}",
                fontFamily = AtkinsonFontFamily,
                fontSize = 11.5.sp,
                letterSpacing = 0.5.sp,
                color = c.stone,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = nextStep.title,
                fontFamily = LiterataFontFamily,
                fontSize = 20.sp,
                color = c.ink,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = nextStep.why,
                fontFamily = AtkinsonFontFamily,
                fontSize = 13.sp,
                color = c.stone,
                lineHeight = 18.sp,
            )
        } else {
            Text(
                text = "DAILY SPRINT · ${state.level}",
                fontFamily = AtkinsonFontFamily,
                fontSize = 11.5.sp,
                color = c.stone,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "FSRS Review + i+1 Sentences",
                fontFamily = LiterataFontFamily,
                fontSize = 20.sp,
                color = c.ink,
            )
        }

        Spacer(Modifier.height(18.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(c.btnBg)
                .clickable { onStartToday() }
                .padding(horizontal = 18.dp, vertical = 15.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Start 10-item session",
                fontFamily = AtkinsonFontFamily,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = c.btnFg,
            )
            Text(
                text = "~4 min →",
                fontFamily = AtkinsonFontFamily,
                fontSize = 14.sp,
                color = c.btnFg.copy(alpha = 0.78f),
            )
        }

        Spacer(Modifier.height(14.dp))

        GhostRow(
            title = "Listen-only set",
            subtitle = "Real native audio + 0.75× slow replay · eyes rested",
            trailing = "→",
            onClick = onStartListening,
        )
        GhostRow(
            title = if (state.lang == Lang.JP) "Stage 0 · 92 Kana Bootcamp" else "Stage 0 · French Sound Decoder",
            subtitle = if (state.lang == Lang.JP) "Hiragana & Katakana mnemonics + word reading" else "10 high-leverage pronunciation & silent-ending rules",
            trailing = "→",
            onClick = onStartStage0,
        )
        if (nextStep != null && (nextStep.kind == "read" || nextStep.kind == "listen")) {
            GhostRow(
                title = "Open next passage directly",
                subtitle = nextStep.title,
                trailing = "${nextStep.estMin}m →",
                onClick = { onStartStep(nextStep) },
            )
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun PracticeScreen(
    state: MainUiState,
    onSwitchLang: (Lang) -> Unit,
    onSelectLevel: (String) -> Unit,
    onStartPractice: (PracticeKind) -> Unit,
) {
    val c = LocalSparkColors.current
    val lvl = state.practiceSelectedLevel
    val effectiveLvl = if (lvl == "Stage0") state.lang.levels.first() else lvl
    val counts = state.content.levelCounts[effectiveLvl]
    val chips = listOf("Stage0") + state.lang.levels

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 14.dp),
    ) {
        TopLanguageHeader(lang = state.lang, onSwitchLang = onSwitchLang) {
            Text(
                text = if (state.lang == Lang.FR) "279,557 sentences" else "166,463 sentences",
                fontFamily = AtkinsonFontFamily,
                fontSize = 12.5.sp,
                color = c.stone,
            )
        }

        Spacer(Modifier.height(22.dp))

        Text(
            text = "LEVEL (ALL UNLOCKED)",
            fontFamily = AtkinsonFontFamily,
            fontSize = 11.5.sp,
            color = c.stone,
            letterSpacing = 0.5.sp,
        )
        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            chips.forEach { chip ->
                val on = chip == lvl
                val label = when {
                    chip == "Stage0" && state.lang == Lang.JP -> "Kana"
                    chip == "Stage0" && state.lang == Lang.FR -> "Phonics"
                    else -> chip
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(99.dp))
                        .background(if (on) c.btnBg else Color.Transparent)
                        .border(1.dp, if (on) c.btnBg else c.line, RoundedCornerShape(99.dp))
                        .clickable { onSelectLevel(chip) }
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                ) {
                    Text(
                        text = label,
                        fontFamily = AtkinsonFontFamily,
                        fontSize = 13.sp,
                        fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (on) c.btnFg else c.stone,
                    )
                }
            }
        }

        Spacer(Modifier.height(22.dp))

        Text(
            text = "CHOOSE A 10-ITEM SET (REPEAT UNLIMITED)",
            fontFamily = AtkinsonFontFamily,
            fontSize = 11.5.sp,
            color = c.stone,
            letterSpacing = 0.5.sp,
        )
        Spacer(Modifier.height(6.dp))

        if (lvl == "Stage0") {
            GhostRow(
                title = if (state.lang == Lang.JP) "Kana Script Drill (92 chars)" else "French Phonics Decoder (10 rules)",
                subtitle = if (state.lang == Lang.JP) "Hiragana & Katakana mnemonics, audio & starter words" else "Vowel combos, silent endings & nasal sounds",
                trailing = "Start →",
                onClick = { onStartPractice(PracticeKind.STAGE0) },
            )
        } else {
            val sCount = counts?.sentenceCount ?: 0
            val aCount = counts?.audioCount ?: 0
            val vCount = counts?.vocabCount ?: 0
            val kCount = counts?.kanjiCount ?: 0

            GhostRow(
                title = "i+1 Sentence Production",
                subtitle = "Real sentences matched to words you already know",
                trailing = "${formatInt(sCount)} →",
                onClick = { onStartPractice(PracticeKind.I_PLUS_ONE) },
            )
            GhostRow(
                title = if (state.lang == Lang.FR) "Articles, Prepositions & Connectors" else "Particles & Sentence Cloze",
                subtitle = if (state.lang == Lang.FR) "Active contextual blanks tuned to $effectiveLvl" else "は · が · を · に · で · の in real $effectiveLvl sentences",
                trailing = "Unlimited →",
                onClick = { onStartPractice(PracticeKind.GRAMMAR_CLOZE) },
            )
            GhostRow(
                title = if (state.lang == Lang.FR) "Verb Conjugation Trainer" else "Kanji Meanings & Compounds",
                subtitle = if (state.lang == Lang.FR) "15 core verbs across Présent, Imparfait, Futur, Cond & Subj" else "$kCount $effectiveLvl kanji with KUN/ON readings & compounds",
                trailing = if (state.lang == Lang.FR) "All tenses →" else "$kCount kanji →",
                onClick = { onStartPractice(PracticeKind.VERBS_OR_KANJI) },
            )
            GhostRow(
                title = "Vocabulary in Context",
                subtitle = "Words from the $effectiveLvl exam frequency band",
                trailing = "${formatInt(vCount)} words →",
                onClick = { onStartPractice(PracticeKind.VOCAB) },
            )
            GhostRow(
                title = "Listening Comprehension",
                subtitle = "Native speaker recordings + 0.75× slow replay",
                trailing = "${formatInt(aCount)} audio →",
                onClick = { onStartPractice(PracticeKind.LISTENING) },
            )
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun ReadScreen(
    state: MainUiState,
    onSwitchLang: (Lang) -> Unit,
    onSelectFilter: (String) -> Unit,
    onOpenPassage: (app.spark.lang.core.domain.PassageItem) -> Unit,
) {
    val c = LocalSparkColors.current
    val filters = if (state.lang == Lang.FR) listOf("All", "A1", "A2", "B1", "2-Speaker") else listOf("All", "N5", "N4", "N3", "2-Speaker")
    val passages = state.content.passages.filter { p ->
        when (state.reader.filter) {
            "All" -> true
            "2-Speaker" -> p.mode == "listen"
            else -> p.level == state.reader.filter
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 14.dp),
    ) {
        TopLanguageHeader(lang = state.lang, onSwitchLang = onSwitchLang) {
            Text(
                text = "${state.content.passages.size} texts & dialogues",
                fontFamily = AtkinsonFontFamily,
                fontSize = 12.5.sp,
                color = c.stone,
            )
        }

        Spacer(Modifier.height(18.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            filters.forEach { f ->
                val on = f == state.reader.filter
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(99.dp))
                        .background(if (on) c.btnBg else Color.Transparent)
                        .border(1.dp, if (on) c.btnBg else c.line, RoundedCornerShape(99.dp))
                        .clickable { onSelectFilter(f) }
                        .padding(horizontal = 13.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = f,
                        fontFamily = AtkinsonFontFamily,
                        fontSize = 12.5.sp,
                        color = if (on) c.btnFg else c.stone,
                        fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        passages.forEach { p ->
            val knownPct = remember(p.id, state.knownWordsSet) {
                AnswerNormalizer.computeComprehensionPct(p.lang, p.lines, state.knownWordsSet)
            }
            val done = p.id in state.completedStepIds
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenPassage(p) }
                    .padding(vertical = 14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${p.level} · ${p.kind}",
                        fontFamily = AtkinsonFontFamily,
                        fontSize = 12.sp,
                        color = if (done) c.jade else c.peri,
                    )
                    Text(
                        text = "$knownPct% known" + if (done) " · Done ✓" else "",
                        fontFamily = AtkinsonFontFamily,
                        fontSize = 12.sp,
                        color = if (knownPct >= 75 || done) c.jade else c.stone,
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = p.title,
                    fontFamily = LiterataFontFamily,
                    fontSize = 17.sp,
                    color = c.ink,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = p.lines.firstOrNull { it.isNotBlank() }.orEmpty().take(90),
                    fontFamily = AtkinsonFontFamily,
                    fontSize = 12.5.sp,
                    color = c.stone,
                    maxLines = 1,
                )
            }
            HorizontalDivider(color = c.faint, thickness = 1.dp)
        }
        Spacer(Modifier.height(18.dp))
    }
}

@Composable
private fun ProgressScreen(
    state: MainUiState,
    onSwitchLang: (Lang) -> Unit,
    onSetTheme: (ThemeMode) -> Unit,
    onStartStep: (PathStepInfo) -> Unit,
) {
    val c = LocalSparkColors.current
    var expandedLevel by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 14.dp),
    ) {
        TopLanguageHeader(lang = state.lang, onSwitchLang = onSwitchLang) {
            Text(
                text = "FSRS Memory Graph",
                fontFamily = AtkinsonFontFamily,
                fontSize = 12.5.sp,
                color = c.stone,
            )
        }

        Spacer(Modifier.height(20.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MetricCol(Modifier.weight(1f), "Known (21d+)", "${state.knownLongTermCount}", "long-term", c.jade)
            MetricCol(Modifier.weight(1f), "Learning", "${state.learningCount}", "active FSRS", c.amber)
            MetricCol(Modifier.weight(1f), "Tracked total", "${state.fsrsCards.size}", "words & rules", c.peri)
        }

        HorizontalDivider(color = c.line, thickness = 1.dp, modifier = Modifier.padding(vertical = 18.dp))

        Text(
            text = "APPEARANCE",
            fontFamily = AtkinsonFontFamily,
            fontSize = 11.5.sp,
            color = c.stone,
            letterSpacing = 0.5.sp,
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                ThemeMode.DARK to "OLED Dark",
                ThemeMode.LIGHT to "Book Paper",
                ThemeMode.PHONE to "Follow Phone",
            ).forEach { (mode, label) ->
                val on = state.prefs.themeMode == mode
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(99.dp))
                        .background(if (on) c.btnBg else Color.Transparent)
                        .border(1.dp, if (on) c.btnBg else c.line, RoundedCornerShape(99.dp))
                        .clickable { onSetTheme(mode) }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = label,
                        fontFamily = AtkinsonFontFamily,
                        fontSize = 12.5.sp,
                        color = if (on) c.btnFg else c.stone,
                        fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                    )
                }
            }
        }

        HorizontalDivider(color = c.line, thickness = 1.dp, modifier = Modifier.padding(vertical = 18.dp))

        Text(
            text = "EXAM SYLLABUS (${if (state.lang == Lang.FR) "DELF" else "JLPT"})",
            fontFamily = AtkinsonFontFamily,
            fontSize = 11.5.sp,
            color = c.stone,
            letterSpacing = 0.5.sp,
        )
        Spacer(Modifier.height(6.dp))

        state.content.syllabus.forEach { s ->
            val counts = state.content.levelCounts[s.level]
            val encountered = state.fsrsCards.count { it.level == s.level }
            val total = counts?.vocabCount ?: 0
            val open = expandedLevel == s.level

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expandedLevel = if (open) null else s.level }
                    .padding(vertical = 12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = s.exam,
                            fontFamily = AtkinsonFontFamily,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = c.ink,
                        )
                        Text(
                            text = "$encountered / ${formatInt(total)} words · ${s.guidedHours}h guided",
                            fontFamily = AtkinsonFontFamily,
                            fontSize = 12.5.sp,
                            color = c.stone,
                        )
                    }
                    Text(
                        text = if (open) "Hide" else "Can-Do ▾",
                        fontFamily = AtkinsonFontFamily,
                        fontSize = 12.5.sp,
                        color = c.peri,
                    )
                }
                if (open) {
                    Spacer(Modifier.height(10.dp))
                    Text("Can-Do Checklist:", fontFamily = AtkinsonFontFamily, fontSize = 12.sp, color = c.amber)
                    s.canDo.forEach { item ->
                        Text("• $item", fontFamily = AtkinsonFontFamily, fontSize = 12.5.sp, color = c.ink)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("Core Grammar:", fontFamily = AtkinsonFontFamily, fontSize = 12.sp, color = c.jade)
                    Text(s.grammar.joinToString(" · "), fontFamily = AtkinsonFontFamily, fontSize = 12.5.sp, color = c.stone)
                }
            }
            HorizontalDivider(color = c.faint, thickness = 1.dp)
        }

        Spacer(Modifier.height(18.dp))
        Text(
            text = "ORDERED LEARNING PATH (${state.content.pathSteps.count { it.done }} / ${state.content.pathSteps.size})",
            fontFamily = AtkinsonFontFamily,
            fontSize = 11.5.sp,
            color = c.stone,
            letterSpacing = 0.5.sp,
        )
        Spacer(Modifier.height(6.dp))

        state.content.pathSteps.forEach { step ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onStartStep(step) }
                    .padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                    Text(
                        text = "${step.stepNum}. ${step.title}",
                        fontFamily = AtkinsonFontFamily,
                        fontSize = 14.sp,
                        color = if (step.done) c.jade else c.ink,
                    )
                    Text(
                        text = "${step.chapter} · ${step.tag}",
                        fontFamily = AtkinsonFontFamily,
                        fontSize = 12.sp,
                        color = c.stone,
                    )
                }
                Text(
                    text = if (step.done) "✓" else "Go →",
                    fontFamily = AtkinsonFontFamily,
                    fontSize = 13.sp,
                    color = if (step.done) c.jade else c.stone,
                )
            }
            HorizontalDivider(color = c.faint, thickness = 1.dp)
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun MetricCol(
    modifier: Modifier,
    label: String,
    value: String,
    sub: String,
    valueColor: Color,
) {
    val c = LocalSparkColors.current
    Column(modifier = modifier) {
        Text(text = label, fontFamily = AtkinsonFontFamily, fontSize = 12.sp, color = c.stone)
        Spacer(Modifier.height(2.dp))
        Text(text = value, fontFamily = AtkinsonFontFamily, fontSize = 20.sp, color = valueColor, fontWeight = FontWeight.Medium)
        Text(text = sub, fontFamily = AtkinsonFontFamily, fontSize = 11.5.sp, color = c.stone)
    }
}

@Composable
private fun GhostRow(
    title: String,
    subtitle: String,
    trailing: String,
    onClick: () -> Unit,
) {
    val c = LocalSparkColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, fontFamily = AtkinsonFontFamily, fontSize = 15.sp, color = c.ink)
            Spacer(Modifier.height(2.dp))
            Text(text = subtitle, fontFamily = AtkinsonFontFamily, fontSize = 12.5.sp, color = c.stone)
        }
        Text(text = trailing, fontFamily = AtkinsonFontFamily, fontSize = 13.5.sp, color = c.stone)
    }
    HorizontalDivider(color = c.faint, thickness = 1.dp)
}

@Composable
private fun SparkBottomBar(
    activeTab: SparkTab,
    onSelect: (SparkTab) -> Unit,
) {
    val c = LocalSparkColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(c.tabBar)
            .navigationBarsPadding(),
    ) {
        HorizontalDivider(color = c.faint, thickness = 1.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            listOf(
                SparkTab.TODAY to "Today",
                SparkTab.PRACTICE to "Practice",
                SparkTab.READ to "Read",
                SparkTab.PROGRESS to "Progress",
            ).forEach { (tab, label) ->
                val on = tab == activeTab
                val tint = if (on) c.ink else c.dim
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable { onSelect(tab) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    NavStrokeIcon(tab = tab, tint = tint)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = label,
                        fontFamily = AtkinsonFontFamily,
                        fontSize = 11.5.sp,
                        fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                        color = tint,
                    )
                }
            }
        }
    }
}

@Composable
private fun NavStrokeIcon(tab: SparkTab, tint: Color) {
    Canvas(modifier = Modifier.size(20.dp)) {
        val sw = 1.7.dp.toPx()
        val w = size.width
        val h = size.height
        when (tab) {
            SparkTab.TODAY -> {
                drawCircle(color = tint, radius = w * 0.36f, style = Stroke(width = sw))
                drawCircle(color = tint, radius = w * 0.11f)
            }
            SparkTab.PRACTICE -> {
                drawLine(tint, Offset(w * 0.15f, h * 0.28f), Offset(w * 0.85f, h * 0.28f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.15f, h * 0.52f), Offset(w * 0.60f, h * 0.52f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.15f, h * 0.76f), Offset(w * 0.85f, h * 0.76f), sw, StrokeCap.Round)
            }
            SparkTab.READ -> {
                drawRect(
                    color = tint,
                    topLeft = Offset(w * 0.20f, h * 0.15f),
                    size = Size(w * 0.62f, h * 0.70f),
                    style = Stroke(width = sw),
                )
                drawLine(tint, Offset(w * 0.34f, h * 0.36f), Offset(w * 0.68f, h * 0.36f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.34f, h * 0.54f), Offset(w * 0.68f, h * 0.54f), sw, StrokeCap.Round)
            }
            SparkTab.PROGRESS -> {
                drawLine(tint, Offset(w * 0.20f, h * 0.82f), Offset(w * 0.20f, h * 0.50f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.45f, h * 0.82f), Offset(w * 0.45f, h * 0.22f), sw, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.70f, h * 0.82f), Offset(w * 0.70f, h * 0.42f), sw, StrokeCap.Round)
            }
        }
    }
}

private fun formatInt(n: Int): String = NumberFormat.getIntegerInstance(Locale.US).format(n)
