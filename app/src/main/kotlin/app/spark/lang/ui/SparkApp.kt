package app.spark.lang.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.ui.text.style.TextOverflow
import app.spark.lang.core.domain.LiveNewsItem
import app.spark.lang.core.domain.LtTrackItem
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
import app.spark.lang.audio.LtPlayerUiState
import app.spark.lang.core.domain.AnswerNormalizer
import app.spark.lang.core.domain.GuidedUnit
import app.spark.lang.core.domain.Lang
import app.spark.lang.core.domain.MemoryBand
import app.spark.lang.core.domain.PathStepInfo
import app.spark.lang.core.domain.PoolScope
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
    if (state.strokeStudio.active) {
        StrokeStudioScreen(
            state = state.strokeStudio,
            onClose = viewModel::closeStrokeStudio,
            onSelectDeck = viewModel::selectStrokeDeck,
            onToggleGuide = viewModel::toggleStrokeGuide,
            onHear = viewModel::playStrokeCharAudio,
            onStrokeDrawn = viewModel::submitUserStroke,
            onResetChar = viewModel::resetCurrentCharacterStrokes,
            onNextChar = viewModel::nextStrokeCharacter,
        )
        return
    }

    val activeUnit = state.lesson.unit
    if (activeUnit != null) {
        val hasNext = state.content.guidedUnits.any { it.ord == activeUnit.ord + 1 }
        GuidedLessonScreen(
            lesson = state.lesson,
            voiceState = state.voiceState,
            hasNextUnit = hasNext,
            onClose = viewModel::closeLesson,
            onGoStage = viewModel::goLessonStage,
            onPrevBrickPage = viewModel::prevBrickPage,
            onNextBrickPage = viewModel::nextBrickPage,
            onPlayAudio = viewModel::playLessonAudio,
            onOpenLtTrack = { tr ->
                viewModel.closeLesson()
                viewModel.openLtScreen(tr)
            },
            onSelectBuildTile = viewModel::selectBuildTile,
            onDeselectBuildTile = viewModel::deselectBuildTile,
            onClearBuildTiles = viewModel::clearBuildTiles,
            onBuildTypedChange = viewModel::updateBuildTyped,
            onToggleBuildMode = viewModel::toggleBuildMode,
            onToggleBuildHint = viewModel::toggleBuildHint,
            onPeekGloss = viewModel::peekLessonGloss,
            onSpeakBuild = viewModel::speakForLessonBuild,
            onStopSpeak = viewModel::stopSpeaking,
            onCompareVoice = { target -> viewModel.compareVoiceWithNative(target, null) },
            onCheckBuild = viewModel::checkBuild,
            onNextBuild = viewModel::nextBuild,
            onPlayDialogue = viewModel::playLessonDialogue,
            onToggleTranscript = viewModel::toggleLessonTranscript,
            onAnswerDialogueQ = viewModel::answerDialogueQ,
            onNextDialogueQ = viewModel::nextDialogueQ,
            onSelectCheckoutTile = viewModel::selectCheckoutTile,
            onDeselectCheckoutTile = viewModel::deselectCheckoutTile,
            onClearCheckoutTiles = viewModel::clearCheckoutTiles,
            onCheckoutTypedChange = viewModel::updateCheckoutTyped,
            onToggleCheckoutMode = viewModel::toggleCheckoutMode,
            onSpeakCheckout = viewModel::speakForLessonCheckout,
            onCheckCheckout = viewModel::checkCheckout,
            onNextUnit = viewModel::nextUnitInLesson,
        )
        return
    }

    if (state.ltScreenOpen) {
        LanguageTransferScreen(
            tracks = state.content.ltTracks,
            progressByTrack = state.ltProgress,
            playerState = state.ltPlayerState,
            isCachedFn = viewModel::isLtCached,
            onClose = viewModel::closeLtScreen,
            onSelectAndToggle = viewModel::selectAndToggleLtTrack,
            onSeekBy = viewModel::seekLtBy,
            onSeekTo = viewModel::seekLtTo,
            onCycleSpeed = viewModel::cycleLtSpeed,
            onPracticeTrack = viewModel::practiceLtTrack,
            onOpenLinkedUnit = viewModel::openGuidedUnitById,
        )
        return
    }

    if (state.sprint.active) {
        SessionScreen(
            sprint = state.sprint,
            voiceState = state.voiceState,
            onClose = viewModel::closeSprint,
            onSelectChoice = viewModel::submitChoice,
            onTypedChange = viewModel::updateTypedText,
            onSubmitText = viewModel::submitText,
            onSelectTile = viewModel::selectSprintTile,
            onDeselectTile = viewModel::deselectSprintTile,
            onClearTiles = viewModel::clearSprintTiles,
            onSubmitTiles = viewModel::submitSprintTiles,
            onPeekWord = viewModel::peekSprintWord,
            onSpeakCard = viewModel::speakForSprintCard,
            onStopSpeak = viewModel::stopSpeaking,
            onCompareVoice = { target ->
                viewModel.compareVoiceWithNative(target, state.sprint.currentCard?.tatoebaAudioId)
            },
            onRateCard = viewModel::rateCurrentCard,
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
            showJpFurigana = state.prefs.showJpFurigana,
            onBack = viewModel::closePassage,
            onPlayPassage = viewModel::playPassage,
            onPlayBroadcastAudio = { viewModel.playPassageBroadcastAudio(false) },
            onToggleFurigana = viewModel::toggleJpFurigana,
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
            Column(modifier = Modifier.fillMaxWidth()) {
                val activeLt = state.ltPlayerState.activeTrack
                if (activeLt != null) {
                    LtFloatingMiniPlayer(
                        track = activeLt,
                        playerState = state.ltPlayerState,
                        onOpen = { viewModel.openLtScreen() },
                        onTogglePlay = { viewModel.selectAndToggleLtTrack(activeLt) },
                        onDismiss = viewModel::dismissLtMiniPlayer,
                    )
                }
                SparkBottomBar(
                    activeTab = state.tab,
                    onSelect = viewModel::selectTab,
                )
            }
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
                    onOpenUnit = viewModel::openGuidedUnit,
                    onStartToday = { viewModel.startSprint(PracticeKind.TODAY_MIX) },
                    onOpenLt = { viewModel.openLtScreen() },
                )
                SparkTab.PRACTICE -> PracticeScreen(
                    state = state,
                    onSwitchLang = viewModel::switchLang,
                    onSelectLevel = viewModel::selectPracticeLevel,
                    onSetScope = viewModel::setPoolScope,
                    onUnlockBaseline = viewModel::unlockBaselineFor,
                    onOpenUnit = viewModel::openGuidedUnit,
                    onStartPractice = { kind ->
                        val lvl = state.practiceSelectedLevel
                        viewModel.startSprint(kind, levelOverride = lvl)
                    },
                )
                SparkTab.READ -> ReadScreen(
                    state = state,
                    onSwitchLang = viewModel::switchLang,
                    onSelectFilter = viewModel::setReaderFilter,
                    onSelectSegment = viewModel::setReadSegment,
                    onRefreshLiveNews = viewModel::refreshLiveNews,
                    onOpenLiveNews = viewModel::openLiveNewsItem,
                    onOpenPassage = viewModel::openPassage,
                    onOpenLt = { viewModel.openLtScreen() },
                )
                SparkTab.PROGRESS -> ProgressScreen(
                    state = state,
                    onSwitchLang = viewModel::switchLang,
                    onSetTheme = viewModel::setTheme,
                    onStartStep = viewModel::startPathStep,
                    onStartCheckpoint = viewModel::startCheckpoint,
                    onExportBackup = viewModel::exportBackupToUri,
                    onImportBackup = viewModel::importBackupFromUri,
                    onSaveAzureConfig = viewModel::setAzureConfig,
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
private fun LtFloatingMiniPlayer(
    track: LtTrackItem,
    playerState: LtPlayerUiState,
    onOpen: () -> Unit,
    onTogglePlay: () -> Unit,
    onDismiss: () -> Unit,
) {
    val c = LocalSparkColors.current
    val frac = if (playerState.durationMs > 0L) {
        (playerState.positionMs.toFloat() / playerState.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(c.sheet)
            .border(1.dp, c.line, RoundedCornerShape(16.dp))
            .clickable { onOpen() },
    ) {
        LinearProgressIndicator(
            progress = { frac },
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp),
            color = c.amber,
            trackColor = c.faint,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                Text(
                    text = "Track ${track.trackNum} · ${track.title}",
                    fontFamily = AtkinsonFontFamily,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = c.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (playerState.isDownloading) "Buffering…" else "Language Transfer",
                    fontFamily = AtkinsonFontFamily,
                    fontSize = 11.5.sp,
                    color = c.amber,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(99.dp))
                        .background(c.btnBg)
                        .clickable { onTogglePlay() }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = if (playerState.isPlaying) "⏸" else "▶",
                        fontFamily = AtkinsonFontFamily,
                        fontSize = 13.sp,
                        color = c.btnFg,
                    )
                }
                Text(
                    text = "×",
                    fontFamily = AtkinsonFontFamily,
                    fontSize = 19.sp,
                    color = c.stone,
                    modifier = Modifier
                        .clickable { onDismiss() }
                        .padding(horizontal = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun TodayScreen(
    state: MainUiState,
    onSwitchLang: (Lang) -> Unit,
    onOpenLevelPicker: () -> Unit,
    onOpenUnit: (GuidedUnit) -> Unit,
    onStartToday: () -> Unit,
    onOpenLt: () -> Unit,
) {
    val c = LocalSparkColors.current
    val nextUnit = state.nextUnitForLevel
    val lvlCounts = state.content.levelCounts[state.level]
    val totalVocab = lvlCounts?.vocabCount ?: if (state.lang == Lang.FR) 800 else 718
    val knownInLevel = state.fsrsCards.count {
        it.level == state.level && MemoryBand.fromStability(it.stability) != MemoryBand.NEW
    }
    val activeDays = state.dayBars.count { it.count > 0 }
    val timeText = if (state.totalMinutes >= 60) {
        "${state.totalMinutes / 60}h ${state.totalMinutes % 60}m"
    } else {
        "${state.totalMinutes} min"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 14.dp),
    ) {
        TopLanguageHeader(lang = state.lang, onSwitchLang = onSwitchLang) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(99.dp))
                    .border(1.dp, c.line, RoundedCornerShape(99.dp))
                    .clickable { onOpenLevelPicker() }
                    .padding(horizontal = 13.dp, vertical = 5.dp),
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

        Spacer(Modifier.height(22.dp))

        // Hero "Up Next" Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(c.sheet)
                .border(1.dp, c.line, RoundedCornerShape(24.dp))
                .padding(22.dp),
        ) {
            Text(
                text = if (nextUnit != null) "${nextUnit.level} · Up Next" else "${state.level} · Up Next",
                fontFamily = AtkinsonFontFamily,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
                color = c.amber,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = nextUnit?.title ?: "10-Card Review & Sentences",
                fontFamily = LiterataFontFamily,
                fontSize = 23.sp,
                lineHeight = 30.sp,
                color = c.ink,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = nextUnit?.subtitle ?: "Practice words and sentences from your current level.",
                fontFamily = AtkinsonFontFamily,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                color = c.stone,
            )
            if (nextUnit != null) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "~${nextUnit.estMin} min · ${nextUnit.bricks.size} new items",
                    fontFamily = AtkinsonFontFamily,
                    fontSize = 12.5.sp,
                    color = c.dim,
                )
            }
            Spacer(Modifier.height(18.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(99.dp))
                    .background(c.btnBg)
                    .clickable { if (nextUnit != null) onOpenUnit(nextUnit) else onStartToday() }
                    .padding(vertical = 15.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (nextUnit != null) "Start Lesson →" else "Start Practice →",
                    fontFamily = AtkinsonFontFamily,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = c.btnFg,
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        // Single Secondary Card
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(c.sheet)
                .border(1.dp, c.line, RoundedCornerShape(18.dp))
                .clickable { onStartToday() }
                .padding(18.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(
                    text = if (state.dueCount > 0) "Review ${state.dueCount} due cards" else "Quick 10-card practice",
                    fontFamily = AtkinsonFontFamily,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = c.ink,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = if (state.dueCount > 0) "Keep learned words fresh · ~3 min" else "Practice unlocked words & patterns · ~4 min",
                    fontFamily = AtkinsonFontFamily,
                    fontSize = 13.sp,
                    color = c.stone,
                )
            }
            Text(
                text = if (state.dueCount > 0) "Review →" else "Practice →",
                fontFamily = AtkinsonFontFamily,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (state.dueCount > 0) c.amber else c.jade,
            )
        }

        Spacer(Modifier.height(14.dp))

        // Compact Progress Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(c.sheet)
                .border(1.dp, c.line, RoundedCornerShape(18.dp))
                .padding(18.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                Column {
                    Text("Words learned", fontFamily = AtkinsonFontFamily, fontSize = 12.5.sp, color = c.stone)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "$knownInLevel of ${formatInt(totalVocab)}",
                        fontFamily = AtkinsonFontFamily,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = c.ink,
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Time practiced", fontFamily = AtkinsonFontFamily, fontSize = 12.5.sp, color = c.stone)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = timeText,
                        fontFamily = AtkinsonFontFamily,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = c.ink,
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            val maxDay = (state.dayBars.maxOfOrNull { it.count } ?: 10).coerceAtLeast(10)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(20.dp),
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

            Spacer(Modifier.height(8.dp))
            Text(
                text = "$activeDays active days in last 28",
                fontFamily = AtkinsonFontFamily,
                fontSize = 12.sp,
                color = c.stone,
            )
        }

        if (state.lang == Lang.FR && state.content.ltTracks.isNotEmpty() && state.ltPlayerState.activeTrack == null) {
            Spacer(Modifier.height(14.dp))
            val nextTrack = state.content.ltTracks.firstOrNull { state.ltProgress[it.trackNum]?.completed != true }
                ?: state.content.ltTracks.first()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(c.sheet)
                    .border(1.dp, c.line, RoundedCornerShape(18.dp))
                    .clickable { onOpenLt() }
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                    Text(
                        text = "Language Transfer · Track ${nextTrack.trackNum}/40",
                        fontFamily = AtkinsonFontFamily,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = c.ink,
                    )
                    Text(
                        text = nextTrack.title,
                        fontFamily = AtkinsonFontFamily,
                        fontSize = 12.5.sp,
                        color = c.stone,
                    )
                }
                Text("Listen 🎧", fontFamily = AtkinsonFontFamily, fontSize = 13.sp, color = c.amber, fontWeight = FontWeight.Medium)
            }
        }
        Spacer(Modifier.height(18.dp))
    }
}

@Composable
private fun PracticeScreen(
    state: MainUiState,
    onSwitchLang: (Lang) -> Unit,
    onSelectLevel: (String) -> Unit,
    onSetScope: (PoolScope) -> Unit,
    onUnlockBaseline: (String) -> Unit,
    onOpenUnit: (GuidedUnit) -> Unit,
    onStartPractice: (PracticeKind) -> Unit,
) {
    val c = LocalSparkColors.current
    val lvl = state.practiceSelectedLevel
    val effectiveLvl = if (lvl == "Stage0") state.lang.levels.first() else lvl
    val counts = state.content.levelCounts[effectiveLvl]
    val chips = listOf("Stage0") + state.lang.levels
    val unitLvl = if (lvl == "N1") "N2" else lvl
    val levelUnits = state.content.guidedUnits.filter { it.level == unitLvl }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 14.dp),
    ) {
        TopLanguageHeader(lang = state.lang, onSwitchLang = onSwitchLang) {
            Text(
                text = if (state.lang == Lang.FR) "279k sentences" else "166k sentences",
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
                        .padding(horizontal = 15.dp, vertical = 7.dp),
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

        Spacer(Modifier.height(18.dp))

        val lvlIdx = state.lang.levels.indexOf(effectiveLvl)
        if (lvl != "Stage0" && lvlIdx > 0 && state.assumedBaselineCount == 0) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(c.sheet)
                    .border(1.dp, c.amber, RoundedCornerShape(16.dp))
                    .clickable { onUnlockBaseline(effectiveLvl) }
                    .padding(15.dp),
            ) {
                Text(
                    text = "Already know lower levels? Unlock $effectiveLvl baseline",
                    fontFamily = AtkinsonFontFamily,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = c.amber,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = "Marks earlier words as familiar so you can start right at $effectiveLvl.",
                    fontFamily = AtkinsonFontFamily,
                    fontSize = 12.5.sp,
                    color = c.stone,
                )
            }
            Spacer(Modifier.height(14.dp))
        }
        if (!state.baselineNotice.isNullOrBlank()) {
            Text(state.baselineNotice, fontFamily = AtkinsonFontFamily, fontSize = 12.5.sp, color = c.jade)
            Spacer(Modifier.height(10.dp))
        }

        if (levelUnits.isNotEmpty()) {
            val doneUnits = levelUnits.count { it.id in state.completedStepIds }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "$unitLvl Lessons",
                    fontFamily = LiterataFontFamily,
                    fontSize = 18.sp,
                    color = c.ink,
                )
                Text(
                    text = "$doneUnits / ${levelUnits.size} done",
                    fontFamily = AtkinsonFontFamily,
                    fontSize = 12.5.sp,
                    color = c.stone,
                )
            }
            if (lvl == "N1") {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Showing N2 upper-intermediate lessons; N1 drills below",
                    fontFamily = AtkinsonFontFamily,
                    fontSize = 12.sp,
                    color = c.dim,
                )
            }
            Spacer(Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                levelUnits.forEach { u ->
                    val done = u.id in state.completedStepIds
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(c.sheet)
                            .border(1.dp, c.line, RoundedCornerShape(16.dp))
                            .clickable { onOpenUnit(u) }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                            Text(
                                text = "${u.ord}. ${u.title}",
                                fontFamily = AtkinsonFontFamily,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (done) c.jade else c.ink,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "${u.bricks.size} items · ~${u.estMin}m",
                                fontFamily = AtkinsonFontFamily,
                                fontSize = 12.sp,
                                color = c.stone,
                            )
                        }
                        Text(
                            text = if (done) "✓" else "Start →",
                            fontFamily = AtkinsonFontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (done) c.jade else c.peri,
                        )
                    }
                }
            }
            Spacer(Modifier.height(22.dp))
        }

        Text(
            text = "10-Card Drills",
            fontFamily = LiterataFontFamily,
            fontSize = 18.sp,
            color = c.ink,
        )
        Spacer(Modifier.height(10.dp))

        if (lvl == "Stage0") {
            if (state.lang == Lang.JP) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    DrillGridTile(
                        modifier = Modifier.weight(1f),
                        title = "Kana Quiz",
                        sub = "92 sounds & memory",
                        accent = c.amber,
                        onClick = { onStartPractice(PracticeKind.STAGE0) },
                    )
                    DrillGridTile(
                        modifier = Modifier.weight(1f),
                        title = "Draw Kana ✍️",
                        sub = "Stroke order studio",
                        accent = c.jade,
                        onClick = { onStartPractice(PracticeKind.HANDWRITING) },
                    )
                }
            } else {
                DrillGridTile(
                    modifier = Modifier.fillMaxWidth(),
                    title = "French Sound Decoder",
                    sub = "Silent endings, vowel blends & nasals",
                    accent = c.amber,
                    onClick = { onStartPractice(PracticeKind.STAGE0) },
                )
            }
        } else {
            val sCount = counts?.sentenceCount ?: 0
            val aCount = counts?.audioCount ?: 0
            val vCount = counts?.vocabCount ?: 0
            val kCount = counts?.kanjiCount ?: 0

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DrillGridTile(
                    modifier = Modifier.weight(1f),
                    title = "Sentences",
                    sub = "${formatInt(sCount)} offline",
                    accent = c.jade,
                    onClick = { onStartPractice(PracticeKind.I_PLUS_ONE) },
                )
                DrillGridTile(
                    modifier = Modifier.weight(1f),
                    title = "Speaking 🎤",
                    sub = "Say & check aloud",
                    accent = c.amber,
                    onClick = { onStartPractice(PracticeKind.SPEAKING) },
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DrillGridTile(
                    modifier = Modifier.weight(1f),
                    title = "Grammar",
                    sub = if (state.lang == Lang.FR) "Articles & verbs" else "Particles in context",
                    accent = c.peri,
                    onClick = { onStartPractice(PracticeKind.GRAMMAR_CLOZE) },
                )
                DrillGridTile(
                    modifier = Modifier.weight(1f),
                    title = if (state.lang == Lang.FR) "Verbs" else "Stroke Studio ✍️",
                    sub = if (state.lang == Lang.FR) "All key tenses" else "Draw $kCount $effectiveLvl kanji",
                    accent = c.jade,
                    onClick = {
                        onStartPractice(if (state.lang == Lang.FR) PracticeKind.VERBS_OR_KANJI else PracticeKind.HANDWRITING)
                    },
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DrillGridTile(
                    modifier = Modifier.weight(1f),
                    title = "Listening",
                    sub = "${formatInt(aCount)} audio clips",
                    accent = c.jade,
                    onClick = { onStartPractice(PracticeKind.LISTENING) },
                )
                DrillGridTile(
                    modifier = Modifier.weight(1f),
                    title = "Vocabulary",
                    sub = "${formatInt(vCount)} $effectiveLvl words",
                    accent = c.stone,
                    onClick = { onStartPractice(PracticeKind.VOCAB) },
                )
            }
            if (state.lang == Lang.JP) {
                Spacer(Modifier.height(10.dp))
                DrillGridTile(
                    modifier = Modifier.fillMaxWidth(),
                    title = "Kanji Meanings Quiz · $kCount chars",
                    sub = "ON/KUN readings & compounds",
                    accent = c.peri,
                    onClick = { onStartPractice(PracticeKind.VERBS_OR_KANJI) },
                )
            }
        }

        Spacer(Modifier.height(20.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Word pool",
                fontFamily = AtkinsonFontFamily,
                fontSize = 13.sp,
                color = c.stone,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    PoolScope.STRICT_UNLOCKED to "Unlocked only",
                    PoolScope.OPEN_SANDBOX to "Full level",
                ).forEach { (sc, label) ->
                    val on = state.prefs.poolScope == sc
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(99.dp))
                            .background(if (on) c.jade.copy(alpha = 0.16f) else Color.Transparent)
                            .border(1.dp, if (on) c.jade else c.line, RoundedCornerShape(99.dp))
                            .clickable { onSetScope(sc) }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Text(label, fontFamily = AtkinsonFontFamily, fontSize = 12.sp, color = if (on) c.jade else c.stone)
                    }
                }
            }
        }
        Spacer(Modifier.height(22.dp))
    }
}

@Composable
private fun DrillGridTile(
    modifier: Modifier = Modifier,
    title: String,
    sub: String,
    accent: Color,
    onClick: () -> Unit,
) {
    val c = LocalSparkColors.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(c.sheet)
            .border(1.dp, c.line, RoundedCornerShape(18.dp))
            .clickable { onClick() }
            .padding(16.dp),
    ) {
        Text(
            text = title,
            fontFamily = AtkinsonFontFamily,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = c.ink,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = sub,
            fontFamily = AtkinsonFontFamily,
            fontSize = 12.5.sp,
            color = accent,
        )
    }
}

@Composable
private fun ReadScreen(
    state: MainUiState,
    onSwitchLang: (Lang) -> Unit,
    onSelectFilter: (String) -> Unit,
    onSelectSegment: (Int) -> Unit,
    onRefreshLiveNews: () -> Unit,
    onOpenLiveNews: (LiveNewsItem) -> Unit,
    onOpenPassage: (app.spark.lang.core.domain.PassageItem) -> Unit,
    onOpenLt: () -> Unit,
) {
    val c = LocalSparkColors.current
    val filters = if (state.lang == Lang.FR) listOf("All", "A1", "A2", "B1", "B2", "2-Speaker") else listOf("All", "N5", "N4", "N3", "N2", "2-Speaker")
    val passages = state.content.passages.filter { p ->
        when (state.reader.filter) {
            "All" -> true
            "2-Speaker" -> p.mode == "listen"
            else -> p.level == state.reader.filter
        }
    }
    val seg = state.reader.readSegment

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 14.dp),
    ) {
        TopLanguageHeader(lang = state.lang, onSwitchLang = onSwitchLang) {
            Text(
                text = if (seg == 1) "${state.liveNews.size} articles" else "${state.content.passages.size} passages",
                fontFamily = AtkinsonFontFamily,
                fontSize = 12.5.sp,
                color = c.stone,
            )
        }

        Spacer(Modifier.height(16.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(99.dp))
                .background(c.sheet)
                .border(1.dp, c.line, RoundedCornerShape(99.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(99.dp))
                    .background(if (seg == 0) c.btnBg else Color.Transparent)
                    .clickable { onSelectSegment(0) }
                    .padding(vertical = 9.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Stories",
                    fontFamily = AtkinsonFontFamily,
                    fontSize = 13.sp,
                    fontWeight = if (seg == 0) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (seg == 0) c.btnFg else c.stone,
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(99.dp))
                    .background(if (seg == 1) c.btnBg else Color.Transparent)
                    .clickable { onSelectSegment(1) }
                    .padding(vertical = 9.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (state.lang == Lang.FR) "Live RFI" else "Live NHK",
                    fontFamily = AtkinsonFontFamily,
                    fontSize = 13.sp,
                    fontWeight = if (seg == 1) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (seg == 1) c.btnFg else c.stone,
                )
            }
            if (state.lang == Lang.FR && state.content.ltTracks.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(99.dp))
                        .clickable { onOpenLt() }
                        .padding(vertical = 9.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "LT · 40",
                        fontFamily = AtkinsonFontFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = c.amber,
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        if (seg == 1) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (state.lang == Lang.FR) "RFI Français Facile & Actualités" else "NHK News Web",
                    fontFamily = AtkinsonFontFamily,
                    fontSize = 13.sp,
                    color = c.stone,
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(99.dp))
                        .border(1.dp, c.line, RoundedCornerShape(99.dp))
                        .clickable(enabled = !state.reader.liveNewsLoading) { onRefreshLiveNews() }
                        .padding(horizontal = 13.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = if (state.reader.liveNewsLoading) "Fetching…" else "↻ Refresh",
                        fontFamily = AtkinsonFontFamily,
                        fontSize = 12.5.sp,
                        color = c.peri,
                    )
                }
            }

            if (!state.reader.liveNewsError.isNullOrBlank()) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = state.reader.liveNewsError,
                    fontFamily = AtkinsonFontFamily,
                    fontSize = 12.5.sp,
                    color = c.coral,
                )
            }

            Spacer(Modifier.height(14.dp))

            if (state.liveNews.isEmpty() && !state.reader.liveNewsLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(c.sheet)
                        .border(1.dp, c.line, RoundedCornerShape(16.dp))
                        .clickable { onRefreshLiveNews() }
                        .padding(18.dp),
                ) {
                    Text(
                        text = "Tap ↻ Refresh on Wi-Fi to cache fresh ${state.lang.displayName} news dispatches offline.",
                        fontFamily = AtkinsonFontFamily,
                        fontSize = 13.5.sp,
                        color = c.stone,
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    state.liveNews.forEach { n ->
                        val knownPct = remember(n.id, state.knownWordsSet) {
                            AnswerNormalizer.computeComprehensionPct(n.lang, n.summaryLines, state.knownWordsSet)
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(c.sheet)
                                .border(1.dp, c.line, RoundedCornerShape(16.dp))
                                .clickable { onOpenLiveNews(n) }
                                .padding(16.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "${n.source} · ${n.level}" + if (n.audioUrl != null) " · 🎧" else "",
                                    fontFamily = AtkinsonFontFamily,
                                    fontSize = 12.sp,
                                    color = c.amber,
                                    fontWeight = FontWeight.Medium,
                                )
                                Text(
                                    text = "$knownPct% known",
                                    fontFamily = AtkinsonFontFamily,
                                    fontSize = 12.sp,
                                    color = if (knownPct >= 75) c.jade else c.stone,
                                )
                            }
                            Spacer(Modifier.height(5.dp))
                            Text(
                                text = n.title,
                                fontFamily = LiterataFontFamily,
                                fontSize = 17.5.sp,
                                color = c.ink,
                            )
                            if (n.summaryLines.isNotEmpty()) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = n.summaryLines.first(),
                                    fontFamily = AtkinsonFontFamily,
                                    fontSize = 13.sp,
                                    color = c.stone,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
            return
        }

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

        Spacer(Modifier.height(14.dp))

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            passages.forEach { p ->
                val knownPct = remember(p.id, state.knownWordsSet) {
                    AnswerNormalizer.computeComprehensionPct(p.lang, p.lines, state.knownWordsSet)
                }
                val done = p.id in state.completedStepIds
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(c.sheet)
                        .border(1.dp, c.line, RoundedCornerShape(16.dp))
                        .clickable { onOpenPassage(p) }
                        .padding(16.dp),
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
                            fontWeight = FontWeight.Medium,
                        )
                        Text(
                            text = "$knownPct% known" + if (done) " · ✓" else "",
                            fontFamily = AtkinsonFontFamily,
                            fontSize = 12.sp,
                            color = if (knownPct >= 75 || done) c.jade else c.stone,
                        )
                    }
                    Spacer(Modifier.height(5.dp))
                    Text(
                        text = p.title,
                        fontFamily = LiterataFontFamily,
                        fontSize = 18.sp,
                        color = c.ink,
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = p.lines.firstOrNull { it.isNotBlank() }.orEmpty().take(90),
                        fontFamily = AtkinsonFontFamily,
                        fontSize = 13.sp,
                        color = c.stone,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        Spacer(Modifier.height(18.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProgressScreen(
    state: MainUiState,
    onSwitchLang: (Lang) -> Unit,
    onSetTheme: (ThemeMode) -> Unit,
    onStartStep: (PathStepInfo) -> Unit,
    onStartCheckpoint: (String) -> Unit,
    onExportBackup: (Uri) -> Unit,
    onImportBackup: (Uri) -> Unit,
    onSaveAzureConfig: (String, String) -> Unit,
) {
    val c = LocalSparkColors.current
    var expandedLevel by remember { mutableStateOf<String?>(null) }
    var selectedCheckpointLvl by remember(state.lang) { mutableStateOf(state.level) }
    var showAzureSheet by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) onExportBackup(uri)
    }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportBackup(uri)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 14.dp),
    ) {
        TopLanguageHeader(lang = state.lang, onSwitchLang = onSwitchLang) {
            Text(
                text = state.speechAvgScore?.let { "Speech avg $it%" } ?: "Progress & Exam",
                fontFamily = AtkinsonFontFamily,
                fontSize = 12.5.sp,
                color = if (state.speechAvgScore != null) c.jade else c.stone,
            )
        }

        Spacer(Modifier.height(20.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MetricCol(Modifier.weight(1f), "Known (21d+)", "${state.knownLongTermCount}", "long-term", c.jade)
            MetricCol(Modifier.weight(1f), "Learning", "${state.learningCount}", "active FSRS", c.amber)
            MetricCol(Modifier.weight(1f), "Tracked total", "${state.fsrsCards.size}", "words & rules", c.peri)
        }

        Spacer(Modifier.height(18.dp))

        // Level Checkpoints Card (15 min)
        val cpSummary = state.checkpoints[selectedCheckpointLvl]
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(c.sheet)
                .border(1.dp, c.line, RoundedCornerShape(18.dp))
                .padding(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Level Checkpoint (15 min)",
                    fontFamily = LiterataFontFamily,
                    fontSize = 17.sp,
                    color = c.ink,
                )
                Text(
                    text = when {
                        cpSummary == null -> "Untested"
                        cpSummary.passed -> "Passed ${cpSummary.bestScorePct}% ✓"
                        else -> "Best ${cpSummary.bestScorePct}%"
                    },
                    fontFamily = AtkinsonFontFamily,
                    fontSize = 12.5.sp,
                    color = if (cpSummary?.passed == true) c.jade else c.stone,
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                state.lang.levels.forEach { lvl ->
                    val on = lvl == selectedCheckpointLvl
                    val doneLvl = state.checkpoints[lvl]?.passed == true
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(99.dp))
                            .background(if (on) c.btnBg else Color.Transparent)
                            .border(1.dp, if (doneLvl && !on) c.jade else if (on) c.btnBg else c.line, RoundedCornerShape(99.dp))
                            .clickable { selectedCheckpointLvl = lvl }
                            .padding(horizontal = 12.dp, vertical = 5.dp),
                    ) {
                        Text(
                            text = if (doneLvl) "$lvl ✓" else lvl,
                            fontFamily = AtkinsonFontFamily,
                            fontSize = 12.sp,
                            color = if (on) c.btnFg else if (doneLvl) c.jade else c.stone,
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(c.btnBg)
                    .clickable { onStartCheckpoint(selectedCheckpointLvl) }
                    .padding(vertical = 11.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Start $selectedCheckpointLvl Checkpoint (20 items) →",
                    fontFamily = AtkinsonFontFamily,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = c.btnFg,
                )
            }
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

        Spacer(Modifier.height(18.dp))

        // Backup & Optional Voice Settings Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(c.sheet)
                .border(1.dp, c.line, RoundedCornerShape(18.dp))
                .padding(16.dp),
        ) {
            Text(
                text = "Backup & Speech Settings",
                fontFamily = LiterataFontFamily,
                fontSize = 17.sp,
                color = c.ink,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Save or restore your learned words, checkpoints, and Language Transfer progress.",
                fontFamily = AtkinsonFontFamily,
                fontSize = 12.5.sp,
                color = c.stone,
            )
            Spacer(Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.dp, c.line, RoundedCornerShape(12.dp))
                        .clickable { exportLauncher.launch("spark-backup.json") }
                        .padding(vertical = 11.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("Export JSON", fontFamily = AtkinsonFontFamily, fontSize = 13.sp, color = c.ink)
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.dp, c.line, RoundedCornerShape(12.dp))
                        .clickable { importLauncher.launch(arrayOf("application/json", "*/*")) }
                        .padding(vertical = 11.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("Import JSON", fontFamily = AtkinsonFontFamily, fontSize = 13.sp, color = c.ink)
                }
            }
            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.dp, c.line, RoundedCornerShape(12.dp))
                    .clickable { showAzureSheet = true }
                    .padding(horizontal = 14.dp, vertical = 11.dp),
            ) {
                Text(
                    text = if (state.prefs.azureSpeechKey.isNotBlank()) {
                        "Azure Phoneme Grading: Active (${state.prefs.azureSpeechRegion})"
                    } else {
                        "Azure Phoneme Key (Optional · Device STT active)"
                    },
                    fontFamily = AtkinsonFontFamily,
                    fontSize = 13.sp,
                    color = if (state.prefs.azureSpeechKey.isNotBlank()) c.jade else c.peri,
                )
            }
            if (!state.backupNotice.isNullOrBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = state.backupNotice,
                    fontFamily = AtkinsonFontFamily,
                    fontSize = 12.5.sp,
                    color = c.jade,
                )
            }
        }
        Spacer(Modifier.height(20.dp))
    }

    if (showAzureSheet) {
        var keyText by remember(state.prefs.azureSpeechKey) { mutableStateOf(state.prefs.azureSpeechKey) }
        var regionText by remember(state.prefs.azureSpeechRegion) { mutableStateOf(state.prefs.azureSpeechRegion) }
        ModalBottomSheet(
            onDismissRequest = { showAzureSheet = false },
            containerColor = c.sheet,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 8.dp)
                    .navigationBarsPadding(),
            ) {
                Text("Azure AI Speech (Optional F0 Tier)", fontFamily = LiterataFontFamily, fontSize = 19.sp, color = c.ink)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Leave blank to use Android SpeechRecognizer. Paste a free F0 key for 0–100 phoneme grading.",
                    fontFamily = AtkinsonFontFamily,
                    fontSize = 13.sp,
                    color = c.stone,
                )
                Spacer(Modifier.height(14.dp))
                OutlinedTextField(
                    value = keyText,
                    onValueChange = { keyText = it },
                    label = { Text("Speech Subscription Key") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = c.amber,
                        unfocusedBorderColor = c.line,
                        focusedTextColor = c.ink,
                        unfocusedTextColor = c.ink,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = regionText,
                    onValueChange = { regionText = it },
                    label = { Text("Region (e.g. centralindia)") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = c.amber,
                        unfocusedBorderColor = c.line,
                        focusedTextColor = c.ink,
                        unfocusedTextColor = c.ink,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(16.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(c.btnBg)
                        .clickable {
                            onSaveAzureConfig(keyText, regionText)
                            showAzureSheet = false
                        }
                        .padding(vertical = 14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("Save Speech Settings", fontFamily = AtkinsonFontFamily, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, color = c.btnFg)
                }
                Spacer(Modifier.height(18.dp))
            }
        }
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
