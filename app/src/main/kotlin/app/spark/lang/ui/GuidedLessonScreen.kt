package app.spark.lang.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.spark.lang.audio.VoiceCoachUiState
import app.spark.lang.core.domain.GuidedUnit
import app.spark.lang.ui.theme.AtkinsonFontFamily
import app.spark.lang.ui.theme.LiterataFontFamily
import app.spark.lang.ui.theme.LocalSparkColors

enum class LessonStage(val stepNum: Int, val label: String) {
    BRICKS(1, "Bricks"),
    BLUEPRINT(2, "Pattern"),
    BUILD(3, "Build"),
    DIALOGUE(4, "Listen"),
    CHECKOUT(5, "Check"),
    SUMMARY(6, "Done"),
}

data class LessonUiState(
    val unit: GuidedUnit? = null,
    val stage: LessonStage = LessonStage.BRICKS,
    val brickPage: Int = 0,
    val buildIndex: Int = 0,
    val buildBank: List<String> = emptyList(),
    val buildSelectedIndices: List<Int> = emptyList(),
    val buildTypedText: String = "",
    val buildUseTyping: Boolean = false,
    val buildRevealed: Boolean = false,
    val buildCorrect: Boolean? = null,
    val buildHintVisible: Boolean = false,
    val buildGlossBanner: String? = null,
    val playsUsed: Int = 0,
    val showDialogueTranscript: Boolean = false,
    val dialogueQIndex: Int = 0,
    val dialogueAnswers: Map<Int, Int> = emptyMap(),
    val checkoutBank: List<String> = emptyList(),
    val checkoutSelectedIndices: List<Int> = emptyList(),
    val checkoutTypedText: String = "",
    val checkoutUseTyping: Boolean = false,
    val checkoutRevealed: Boolean = false,
    val checkoutCorrect: Boolean? = null,
    val startedAtMs: Long = 0L,
)

@Composable
fun GuidedLessonScreen(
    lesson: LessonUiState,
    voiceState: VoiceCoachUiState,
    hasNextUnit: Boolean,
    onClose: () -> Unit,
    onGoStage: (LessonStage) -> Unit,
    onPrevBrickPage: () -> Unit,
    onNextBrickPage: () -> Unit,
    onPlayAudio: (String, Boolean) -> Unit,
    onOpenLtTrack: (Int) -> Unit,
    onSelectBuildTile: (Int) -> Unit,
    onDeselectBuildTile: (Int) -> Unit,
    onClearBuildTiles: () -> Unit,
    onBuildTypedChange: (String) -> Unit,
    onToggleBuildMode: () -> Unit,
    onToggleBuildHint: () -> Unit,
    onPeekGloss: (String) -> Unit,
    onSpeakBuild: () -> Unit,
    onStopSpeak: () -> Unit,
    onCompareVoice: (String) -> Unit,
    onCheckBuild: () -> Unit,
    onNextBuild: () -> Unit,
    onPlayDialogue: (Boolean) -> Unit,
    onToggleTranscript: () -> Unit,
    onAnswerDialogueQ: (Int, Int) -> Unit,
    onNextDialogueQ: () -> Unit,
    onSelectCheckoutTile: (Int) -> Unit,
    onDeselectCheckoutTile: (Int) -> Unit,
    onClearCheckoutTiles: () -> Unit,
    onCheckoutTypedChange: (String) -> Unit,
    onToggleCheckoutMode: () -> Unit,
    onSpeakCheckout: () -> Unit,
    onCheckCheckout: () -> Unit,
    onNextUnit: () -> Unit,
) {
    val unit = lesson.unit ?: return
    val c = LocalSparkColors.current
    val displayStep = lesson.stage.stepNum.coerceAtMost(5)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.ground)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 14.dp),
    ) {
        // Minimal Mobbin-clean header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "×",
                fontFamily = AtkinsonFontFamily,
                fontSize = 22.sp,
                color = c.stone,
                modifier = Modifier
                    .clickable { onClose() }
                    .padding(end = 12.dp, top = 2.dp, bottom = 2.dp),
            )
            Text(
                text = "$displayStep / 5 · ${lesson.stage.label}",
                fontFamily = AtkinsonFontFamily,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = c.stone,
            )
        }

        Spacer(Modifier.height(10.dp))

        // Clean 5-segment strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            for (i in 1..5) {
                val segColor = when {
                    lesson.stage.stepNum > i || lesson.stage == LessonStage.SUMMARY -> c.jade
                    lesson.stage.stepNum == i -> c.amber
                    else -> c.line
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(segColor)
                )
            }
        }

        Spacer(Modifier.height(18.dp))

        when (lesson.stage) {
            LessonStage.BRICKS -> BricksStageView(
                unit = unit,
                brickPage = lesson.brickPage,
                onPlayAudio = onPlayAudio,
                onOpenLtTrack = onOpenLtTrack,
                onPrevPage = onPrevBrickPage,
                onNextPage = onNextBrickPage,
                onContinueBlueprint = { onGoStage(LessonStage.BLUEPRINT) },
                onFastTrackBuild = { onGoStage(LessonStage.BUILD) },
            )
            LessonStage.BLUEPRINT -> BlueprintStageView(
                unit = unit,
                onPlayAudio = onPlayAudio,
                onBackBricks = { onGoStage(LessonStage.BRICKS) },
                onStartBuild = { onGoStage(LessonStage.BUILD) },
            )
            LessonStage.BUILD -> BuildStageView(
                unit = unit,
                lesson = lesson,
                voiceState = voiceState,
                onPlayAudio = onPlayAudio,
                onSelectTile = onSelectBuildTile,
                onDeselectTile = onDeselectBuildTile,
                onClearTiles = onClearBuildTiles,
                onTypedChange = onBuildTypedChange,
                onToggleMode = onToggleBuildMode,
                onToggleHint = onToggleBuildHint,
                onPeekGloss = onPeekGloss,
                onSpeak = onSpeakBuild,
                onStopSpeak = onStopSpeak,
                onCompareVoice = onCompareVoice,
                onCheck = onCheckBuild,
                onNext = onNextBuild,
            )
            LessonStage.DIALOGUE -> DialogueStageView(
                unit = unit,
                lesson = lesson,
                onPlayDialogue = onPlayDialogue,
                onToggleTranscript = onToggleTranscript,
                onAnswerQ = onAnswerDialogueQ,
                onNextQ = onNextDialogueQ,
                onContinueCheckout = { onGoStage(LessonStage.CHECKOUT) },
            )
            LessonStage.CHECKOUT -> CheckoutStageView(
                unit = unit,
                lesson = lesson,
                voiceState = voiceState,
                onPlayAudio = onPlayAudio,
                onSelectTile = onSelectCheckoutTile,
                onDeselectTile = onDeselectCheckoutTile,
                onClearTiles = onClearCheckoutTiles,
                onTypedChange = onCheckoutTypedChange,
                onToggleMode = onToggleCheckoutMode,
                onSpeak = onSpeakCheckout,
                onStopSpeak = onStopSpeak,
                onCompareVoice = onCompareVoice,
                onCheck = onCheckCheckout,
                onFinish = { onGoStage(LessonStage.SUMMARY) },
            )
            LessonStage.SUMMARY -> UnitSummaryView(
                unit = unit,
                hasNextUnit = hasNextUnit,
                onDone = onClose,
                onNextUnit = onNextUnit,
            )
        }
    }
}

@Composable
private fun BricksStageView(
    unit: GuidedUnit,
    brickPage: Int,
    onPlayAudio: (String, Boolean) -> Unit,
    onOpenLtTrack: (Int) -> Unit,
    onPrevPage: () -> Unit,
    onNextPage: () -> Unit,
    onContinueBlueprint: () -> Unit,
    onFastTrackBuild: () -> Unit,
) {
    val c = LocalSparkColors.current
    val pageSize = 3
    val totalPages = ((unit.bricks.size + pageSize - 1) / pageSize).coerceAtLeast(1)
    val page = brickPage.coerceIn(0, totalPages - 1)
    val visibleBricks = unit.bricks.drop(page * pageSize).take(pageSize)
    val isLastPage = page + 1 >= totalPages

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
            Text(
                text = "${unit.level} · Unit ${unit.ord}",
                fontFamily = AtkinsonFontFamily,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
                color = c.peri,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = unit.title,
                fontFamily = LiterataFontFamily,
                fontSize = 23.sp,
                lineHeight = 30.sp,
                color = c.ink,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Tap any card to hear it (${page * pageSize + 1}–${(page * pageSize + visibleBricks.size)} of ${unit.bricks.size}).",
                fontFamily = AtkinsonFontFamily,
                fontSize = 13.5.sp,
                color = c.stone,
            )

            if (page == 0 && unit.ltTracks.isNotEmpty()) {
                val firstTrack = unit.ltTracks.first()
                Spacer(Modifier.height(14.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(99.dp))
                        .background(c.sheet)
                        .border(1.dp, c.amber, RoundedCornerShape(99.dp))
                        .clickable { onOpenLtTrack(firstTrack) }
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                ) {
                    Text(
                        text = "🎧 Language Transfer · Track $firstTrack",
                        fontFamily = AtkinsonFontFamily,
                        fontSize = 12.5.sp,
                        color = c.amber,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                visibleBricks.forEach { b ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(c.sheet)
                            .border(1.dp, c.line, RoundedCornerShape(18.dp))
                            .clickable { onPlayAudio(b.audioText, false) }
                            .padding(horizontal = 18.dp, vertical = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = b.display,
                                fontFamily = LiterataFontFamily,
                                fontSize = 21.sp,
                                fontWeight = FontWeight.Medium,
                                color = c.ink,
                            )
                            if (b.reading.isNotBlank()) {
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = b.reading,
                                    fontFamily = AtkinsonFontFamily,
                                    fontSize = 13.sp,
                                    color = c.amber,
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = b.meaning + if (b.literal.isNotBlank()) " · ${b.literal}" else "",
                                fontFamily = AtkinsonFontFamily,
                                fontSize = 13.5.sp,
                                color = c.stone,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(99.dp))
                                .background(c.pill)
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = "🔊 Hear",
                                fontFamily = AtkinsonFontFamily,
                                fontSize = 12.5.sp,
                                color = c.peri,
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
        }

        Spacer(Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .border(1.dp, c.line, RoundedCornerShape(14.dp))
                    .clickable { if (page > 0) onPrevPage() else onFastTrackBuild() }
                    .padding(horizontal = 16.dp, vertical = 15.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (page > 0) "← Previous" else "Skip to build",
                    fontFamily = AtkinsonFontFamily,
                    fontSize = 14.sp,
                    color = c.stone,
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(c.btnBg)
                    .clickable { if (isLastPage) onContinueBlueprint() else onNextPage() }
                    .padding(vertical = 15.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (isLastPage) "How it fits →" else "Next (${page + 1}/$totalPages) →",
                    fontFamily = AtkinsonFontFamily,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = c.btnFg,
                )
            }
        }
    }
}

@Composable
private fun BlueprintStageView(
    unit: GuidedUnit,
    onPlayAudio: (String, Boolean) -> Unit,
    onBackBricks: () -> Unit,
    onStartBuild: () -> Unit,
) {
    val c = LocalSparkColors.current
    val bp = unit.blueprint
    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
            Text(
                text = "Pattern",
                fontFamily = AtkinsonFontFamily,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
                color = c.peri,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = bp.headline,
                fontFamily = LiterataFontFamily,
                fontSize = 22.sp,
                lineHeight = 29.sp,
                color = c.ink,
            )
            Spacer(Modifier.height(16.dp))
            bp.bullets.forEach { bullet ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(c.sheet)
                        .border(1.dp, c.line, RoundedCornerShape(14.dp))
                        .padding(14.dp),
                ) {
                    Text(
                        text = bullet,
                        fontFamily = AtkinsonFontFamily,
                        fontSize = 14.5.sp,
                        lineHeight = 21.sp,
                        color = c.ink,
                    )
                }
            }
            if (bp.contrasts.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Tap any comparison to hear the difference",
                    fontFamily = AtkinsonFontFamily,
                    fontSize = 12.5.sp,
                    color = c.stone,
                )
                Spacer(Modifier.height(8.dp))
                bp.contrasts.forEach { cp ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 5.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(c.sheet)
                            .border(1.dp, c.line, RoundedCornerShape(16.dp))
                            .clickable { onPlayAudio(cp.audioText, false) }
                            .padding(16.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(cp.left, fontFamily = LiterataFontFamily, fontSize = 16.sp, color = c.jade)
                            Text("vs", fontFamily = AtkinsonFontFamily, fontSize = 12.5.sp, color = c.dim)
                            Text(cp.right, fontFamily = LiterataFontFamily, fontSize = 16.sp, color = c.amber)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(cp.note, fontFamily = AtkinsonFontFamily, fontSize = 13.sp, color = c.stone)
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .border(1.dp, c.line, RoundedCornerShape(14.dp))
                    .clickable { onBackBricks() }
                    .padding(horizontal = 16.dp, vertical = 15.dp),
            ) {
                Text("← Bricks", fontFamily = AtkinsonFontFamily, fontSize = 14.sp, color = c.stone)
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(c.btnBg)
                    .clickable { onStartBuild() }
                    .padding(vertical = 15.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Start Build (${unit.builds.size}) →",
                    fontFamily = AtkinsonFontFamily,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = c.btnFg,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun BuildStageView(
    unit: GuidedUnit,
    lesson: LessonUiState,
    voiceState: VoiceCoachUiState,
    onPlayAudio: (String, Boolean) -> Unit,
    onSelectTile: (Int) -> Unit,
    onDeselectTile: (Int) -> Unit,
    onClearTiles: () -> Unit,
    onTypedChange: (String) -> Unit,
    onToggleMode: () -> Unit,
    onToggleHint: () -> Unit,
    onPeekGloss: (String) -> Unit,
    onSpeak: () -> Unit,
    onStopSpeak: () -> Unit,
    onCompareVoice: (String) -> Unit,
    onCheck: () -> Unit,
    onNext: () -> Unit,
) {
    val c = LocalSparkColors.current
    val item = unit.builds.getOrNull(lesson.buildIndex) ?: return

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
            Text(
                text = "Build ${lesson.buildIndex + 1} of ${unit.builds.size}",
                fontFamily = AtkinsonFontFamily,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
                color = c.peri,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = item.promptEn,
                fontFamily = LiterataFontFamily,
                fontSize = 23.sp,
                lineHeight = 31.sp,
                color = c.ink,
            )
            Spacer(Modifier.height(14.dp))

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (item.hint.isNotBlank() || item.gloss.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(99.dp))
                            .border(1.dp, c.line, RoundedCornerShape(99.dp))
                            .clickable { onToggleHint() }
                            .padding(horizontal = 13.dp, vertical = 7.dp),
                    ) {
                        Text("Hint & Glossary", fontFamily = AtkinsonFontFamily, fontSize = 12.5.sp, color = c.stone)
                    }
                }
                if (item.kind == "tiles" && !lesson.buildRevealed) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(99.dp))
                            .border(1.dp, c.line, RoundedCornerShape(99.dp))
                            .clickable { onToggleMode() }
                            .padding(horizontal = 13.dp, vertical = 7.dp),
                    ) {
                        Text(
                            text = if (lesson.buildUseTyping) "Use Tiles" else "Type Instead",
                            fontFamily = AtkinsonFontFamily,
                            fontSize = 12.5.sp,
                            color = c.peri,
                        )
                    }
                }
                if (!lesson.buildRevealed) {
                    VoiceMicPill(
                        voiceState = voiceState,
                        onStartSpeak = onSpeak,
                        onStopSpeak = onStopSpeak,
                    )
                }
            }

            VoiceFeedbackCard(
                voiceState = voiceState,
                onCompareVoice = { onCompareVoice(item.target) },
            )

            Spacer(Modifier.height(20.dp))

            if (lesson.buildUseTyping || item.kind == "text") {
                OutlinedTextField(
                    value = lesson.buildTypedText,
                    onValueChange = onTypedChange,
                    enabled = !lesson.buildRevealed,
                    singleLine = true,
                    placeholder = { Text("Type in ${unit.lang.displayName}…", fontFamily = AtkinsonFontFamily, color = c.dim) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = c.amber,
                        unfocusedBorderColor = c.line,
                        focusedTextColor = c.ink,
                        unfocusedTextColor = c.ink,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(c.sheet)
                        .border(1.dp, c.line, RoundedCornerShape(16.dp))
                        .padding(16.dp),
                ) {
                    if (lesson.buildSelectedIndices.isEmpty()) {
                        Text("Tap words below in order…", fontFamily = AtkinsonFontFamily, fontSize = 14.sp, color = c.dim)
                    } else {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            lesson.buildSelectedIndices.forEachIndexed { trayPos, bankIdx ->
                                val tok = lesson.buildBank.getOrNull(bankIdx) ?: ""
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(c.pill)
                                        .border(1.dp, c.amber, RoundedCornerShape(10.dp))
                                        .clickable(enabled = !lesson.buildRevealed) { onDeselectTile(trayPos) }
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                ) {
                                    Text(tok, fontFamily = LiterataFontFamily, fontSize = 16.sp, color = c.ink)
                                }
                            }
                        }
                    }
                }

                if (lesson.buildSelectedIndices.isNotEmpty() && !lesson.buildRevealed) {
                    Spacer(Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        Text(
                            text = "Clear tiles",
                            fontFamily = AtkinsonFontFamily,
                            fontSize = 12.5.sp,
                            color = c.coral,
                            modifier = Modifier.clickable { onClearTiles() },
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    lesson.buildBank.forEachIndexed { idx, tok ->
                        val used = idx in lesson.buildSelectedIndices
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (used) Color.Transparent else c.sheet)
                                .border(1.dp, if (used) c.faint else c.line, RoundedCornerShape(10.dp))
                                .clickable(enabled = !used && !lesson.buildRevealed) { onSelectTile(idx) }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                        ) {
                            Text(
                                text = tok,
                                fontFamily = LiterataFontFamily,
                                fontSize = 16.sp,
                                color = if (used) c.dim else c.ink,
                            )
                        }
                    }
                }
            }

            if (lesson.buildRevealed) {
                Spacer(Modifier.height(18.dp))
                val ok = lesson.buildCorrect == true
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(c.sheet)
                        .border(1.dp, if (ok) c.jade else c.coral, RoundedCornerShape(16.dp))
                        .padding(16.dp),
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            text = if (ok) "Nice! Exact match" else "Model sentence",
                            fontFamily = AtkinsonFontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (ok) c.jade else c.coral,
                        )
                        Text(
                            text = "🔊 Hear",
                            fontFamily = AtkinsonFontFamily,
                            fontSize = 12.5.sp,
                            color = c.peri,
                            modifier = Modifier.clickable { onPlayAudio(item.target, false) },
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(item.target, fontFamily = LiterataFontFamily, fontSize = 17.5.sp, color = c.ink)
                    if (item.explanation.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(item.explanation, fontFamily = AtkinsonFontFamily, fontSize = 13.sp, color = c.stone)
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(c.btnBg)
                .clickable { if (lesson.buildRevealed) onNext() else onCheck() }
                .padding(vertical = 15.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = when {
                    !lesson.buildRevealed -> "Check Answer"
                    lesson.buildIndex + 1 >= unit.builds.size -> "Continue to Listening →"
                    else -> "Next Build →"
                },
                fontFamily = AtkinsonFontFamily,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = c.btnFg,
            )
        }
    }

    if (lesson.buildHintVisible) {
        ModalBottomSheet(
            onDismissRequest = onToggleHint,
            containerColor = c.sheet,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 8.dp)
                    .navigationBarsPadding(),
            ) {
                Text(
                    text = "Hint & Word Meanings",
                    fontFamily = LiterataFontFamily,
                    fontSize = 19.sp,
                    color = c.ink,
                )
                if (item.hint.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = item.hint,
                        fontFamily = AtkinsonFontFamily,
                        fontSize = 14.sp,
                        color = c.amber,
                    )
                }
                if (item.gloss.isNotEmpty()) {
                    Spacer(Modifier.height(14.dp))
                    item.gloss.forEach { (tok, info) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onPeekGloss("$tok -> $info")
                                    onPlayAudio(tok, false)
                                }
                                .padding(vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(tok, fontFamily = LiterataFontFamily, fontSize = 16.sp, color = c.ink)
                            Text(info, fontFamily = AtkinsonFontFamily, fontSize = 13.5.sp, color = c.stone)
                        }
                        HorizontalDivider(color = c.faint, thickness = 1.dp)
                    }
                }
                Spacer(Modifier.height(18.dp))
            }
        }
    }
}

@Composable
private fun DialogueStageView(
    unit: GuidedUnit,
    lesson: LessonUiState,
    onPlayDialogue: (Boolean) -> Unit,
    onToggleTranscript: () -> Unit,
    onAnswerQ: (Int, Int) -> Unit,
    onNextQ: () -> Unit,
    onContinueCheckout: () -> Unit,
) {
    val c = LocalSparkColors.current
    val dlg = unit.dialogue
    val qCount = dlg.questions.size.coerceAtLeast(1)
    val qIdx = lesson.dialogueQIndex.coerceIn(0, qCount - 1)
    val currentQ = dlg.questions.getOrNull(qIdx)
    val picked = lesson.dialogueAnswers[qIdx]
    val allAnswered = lesson.dialogueAnswers.size >= dlg.questions.size

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
            // Centered clean Audio Card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(c.sheet)
                    .border(1.dp, c.line, RoundedCornerShape(20.dp))
                    .padding(18.dp),
            ) {
                Text(
                    text = "Listening Check",
                    fontFamily = AtkinsonFontFamily,
                    fontSize = 12.5.sp,
                    color = c.peri,
                    fontWeight = FontWeight.Medium,
                )
                Spacer(Modifier.height(4.dp))
                Text(dlg.title, fontFamily = LiterataFontFamily, fontSize = 21.sp, color = c.ink)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Every word is from your unlocked lessons · Plays: ${lesson.playsUsed}/${dlg.plays}",
                    fontFamily = AtkinsonFontFamily,
                    fontSize = 13.sp,
                    color = c.stone,
                )
                Spacer(Modifier.height(14.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(99.dp))
                            .background(c.btnBg)
                            .clickable { onPlayDialogue(false) }
                            .padding(horizontal = 16.dp, vertical = 9.dp),
                    ) {
                        Text(
                            text = "▶ Play",
                            fontFamily = AtkinsonFontFamily,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = c.btnFg,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(99.dp))
                            .border(1.dp, c.line, RoundedCornerShape(99.dp))
                            .clickable { onPlayDialogue(true) }
                            .padding(horizontal = 13.dp, vertical = 9.dp),
                    ) {
                        Text("0.75×", fontFamily = AtkinsonFontFamily, fontSize = 13.sp, color = c.stone)
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(99.dp))
                            .border(1.dp, c.line, RoundedCornerShape(99.dp))
                            .clickable { onToggleTranscript() }
                            .padding(horizontal = 13.dp, vertical = 9.dp),
                    ) {
                        Text(
                            text = if (lesson.showDialogueTranscript) "Hide text" else "Transcript",
                            fontFamily = AtkinsonFontFamily,
                            fontSize = 13.sp,
                            color = c.peri,
                        )
                    }
                }
            }

            if (lesson.showDialogueTranscript || allAnswered) {
                Spacer(Modifier.height(12.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(c.sheet)
                        .border(1.dp, c.line, RoundedCornerShape(16.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    dlg.turns.forEach { t ->
                        Column {
                            Text(t.speaker, fontFamily = AtkinsonFontFamily, fontSize = 11.5.sp, color = c.amber, fontWeight = FontWeight.Medium)
                            Text(t.text, fontFamily = LiterataFontFamily, fontSize = 16.sp, color = c.ink)
                            if (allAnswered) {
                                Text(t.eng, fontFamily = AtkinsonFontFamily, fontSize = 12.5.sp, color = c.stone)
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            if (currentQ != null) {
                Text(
                    text = "Question ${qIdx + 1} of ${dlg.questions.size}",
                    fontFamily = AtkinsonFontFamily,
                    fontSize = 12.sp,
                    color = c.stone,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = currentQ.prompt,
                    fontFamily = LiterataFontFamily,
                    fontSize = 18.sp,
                    lineHeight = 25.sp,
                    color = c.ink,
                )
                Spacer(Modifier.height(12.dp))
                currentQ.options.forEachIndexed { optIdx, opt ->
                    val isSel = picked == optIdx
                    val isRight = optIdx == currentQ.correctIndex
                    val border = when {
                        picked == null -> c.line
                        isRight -> c.jade
                        isSel -> c.coral
                        else -> c.faint
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (picked != null && isRight) c.jade.copy(alpha = 0.12f) else c.sheet)
                            .border(1.dp, border, RoundedCornerShape(14.dp))
                            .clickable(enabled = picked == null) { onAnswerQ(qIdx, optIdx) }
                            .padding(horizontal = 16.dp, vertical = 13.dp),
                    ) {
                        Text(opt, fontFamily = AtkinsonFontFamily, fontSize = 14.5.sp, color = c.ink)
                    }
                }
                if (picked != null && currentQ.solution.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(currentQ.solution, fontFamily = AtkinsonFontFamily, fontSize = 13.sp, color = c.jade)
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        val hasMoreQ = qIdx + 1 < dlg.questions.size
        val btnReady = if (allAnswered) true else (picked != null)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(if (btnReady) c.btnBg else c.pill)
                .clickable(enabled = btnReady) {
                    if (allAnswered) onContinueCheckout()
                    else if (hasMoreQ) onNextQ()
                }
                .padding(vertical = 15.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = when {
                    allAnswered -> "Continue to Final Check →"
                    picked != null && hasMoreQ -> "Next Question →"
                    else -> "Choose an answer above"
                },
                fontFamily = AtkinsonFontFamily,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (btnReady) c.btnFg else c.stone,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CheckoutStageView(
    unit: GuidedUnit,
    lesson: LessonUiState,
    voiceState: VoiceCoachUiState,
    onPlayAudio: (String, Boolean) -> Unit,
    onSelectTile: (Int) -> Unit,
    onDeselectTile: (Int) -> Unit,
    onClearTiles: () -> Unit,
    onTypedChange: (String) -> Unit,
    onToggleMode: () -> Unit,
    onSpeak: () -> Unit,
    onStopSpeak: () -> Unit,
    onCompareVoice: (String) -> Unit,
    onCheck: () -> Unit,
    onFinish: () -> Unit,
) {
    val c = LocalSparkColors.current
    val co = unit.checkout

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
            Text(
                text = "Final Check",
                fontFamily = AtkinsonFontFamily,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
                color = c.amber,
            )
            Spacer(Modifier.height(6.dp))
            Text(co.scenario, fontFamily = AtkinsonFontFamily, fontSize = 14.sp, color = c.stone)
            Spacer(Modifier.height(8.dp))
            Text(co.promptEn, fontFamily = LiterataFontFamily, fontSize = 22.sp, lineHeight = 30.sp, color = c.ink)
            Spacer(Modifier.height(12.dp))

            if (!lesson.checkoutRevealed) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(99.dp))
                            .border(1.dp, c.line, RoundedCornerShape(99.dp))
                            .clickable { onToggleMode() }
                            .padding(horizontal = 13.dp, vertical = 7.dp),
                    ) {
                        Text(
                            text = if (lesson.checkoutUseTyping) "Use Tiles" else "Type Full Sentence",
                            fontFamily = AtkinsonFontFamily,
                            fontSize = 12.5.sp,
                            color = c.peri,
                        )
                    }
                    VoiceMicPill(
                        voiceState = voiceState,
                        onStartSpeak = onSpeak,
                        onStopSpeak = onStopSpeak,
                    )
                }
            }

            VoiceFeedbackCard(
                voiceState = voiceState,
                onCompareVoice = { onCompareVoice(co.sample) },
            )

            Spacer(Modifier.height(18.dp))

            if (lesson.checkoutUseTyping) {
                OutlinedTextField(
                    value = lesson.checkoutTypedText,
                    onValueChange = onTypedChange,
                    enabled = !lesson.checkoutRevealed,
                    placeholder = { Text(co.hint, fontFamily = AtkinsonFontFamily, color = c.dim) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = c.amber,
                        unfocusedBorderColor = c.line,
                        focusedTextColor = c.ink,
                        unfocusedTextColor = c.ink,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(c.sheet)
                        .border(1.dp, c.line, RoundedCornerShape(16.dp))
                        .padding(16.dp),
                ) {
                    if (lesson.checkoutSelectedIndices.isEmpty()) {
                        Text("Assemble your answer from the tiles below…", fontFamily = AtkinsonFontFamily, fontSize = 14.sp, color = c.dim)
                    } else {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            lesson.checkoutSelectedIndices.forEachIndexed { pos, bankIdx ->
                                val tok = lesson.checkoutBank.getOrNull(bankIdx) ?: ""
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(c.pill)
                                        .border(1.dp, c.amber, RoundedCornerShape(10.dp))
                                        .clickable(enabled = !lesson.checkoutRevealed) { onDeselectTile(pos) }
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                ) {
                                    Text(tok, fontFamily = LiterataFontFamily, fontSize = 15.5.sp, color = c.ink)
                                }
                            }
                        }
                    }
                }
                if (lesson.checkoutSelectedIndices.isNotEmpty() && !lesson.checkoutRevealed) {
                    Spacer(Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        Text("Clear tiles", fontFamily = AtkinsonFontFamily, fontSize = 12.5.sp, color = c.coral, modifier = Modifier.clickable { onClearTiles() })
                    }
                }
                Spacer(Modifier.height(14.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    lesson.checkoutBank.forEachIndexed { idx, tok ->
                        val used = idx in lesson.checkoutSelectedIndices
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (used) Color.Transparent else c.sheet)
                                .border(1.dp, if (used) c.faint else c.line, RoundedCornerShape(10.dp))
                                .clickable(enabled = !used && !lesson.checkoutRevealed) { onSelectTile(idx) }
                                .padding(horizontal = 13.dp, vertical = 9.dp),
                        ) {
                            Text(tok, fontFamily = LiterataFontFamily, fontSize = 15.5.sp, color = if (used) c.dim else c.ink)
                        }
                    }
                }
            }

            if (lesson.checkoutRevealed) {
                Spacer(Modifier.height(18.dp))
                val ok = lesson.checkoutCorrect == true
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(c.sheet)
                        .border(1.dp, if (ok) c.jade else c.amber, RoundedCornerShape(16.dp))
                        .padding(16.dp),
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            text = if (ok) "Natural & accurate!" else "Model response",
                            fontFamily = AtkinsonFontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (ok) c.jade else c.amber,
                        )
                        Text(
                            text = "🔊 Hear",
                            fontFamily = AtkinsonFontFamily,
                            fontSize = 12.5.sp,
                            color = c.peri,
                            modifier = Modifier.clickable { onPlayAudio(co.sample, false) },
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(co.sample, fontFamily = LiterataFontFamily, fontSize = 17.sp, color = c.ink)
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(c.btnBg)
                .clickable { if (lesson.checkoutRevealed) onFinish() else onCheck() }
                .padding(vertical = 15.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = if (lesson.checkoutRevealed) "Complete Lesson →" else "Check Response",
                fontFamily = AtkinsonFontFamily,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = c.btnFg,
            )
        }
    }
}

@Composable
private fun UnitSummaryView(
    unit: GuidedUnit,
    hasNextUnit: Boolean,
    onDone: () -> Unit,
    onNextUnit: () -> Unit,
) {
    val c = LocalSparkColors.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.Center,
    ) {
        Text("Lesson complete", fontFamily = AtkinsonFontFamily, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = c.jade)
        Spacer(Modifier.height(8.dp))
        Text("+${unit.bricks.size} items unlocked", fontFamily = LiterataFontFamily, fontSize = 32.sp, color = c.ink)
        Spacer(Modifier.height(8.dp))
        Text(
            text = "${unit.title} is now added to your review schedule and practice sentences.",
            fontFamily = AtkinsonFontFamily,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            color = c.stone,
        )
        Spacer(Modifier.height(22.dp))
        unit.bricks.take(8).forEach { b ->
            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(b.display, fontFamily = LiterataFontFamily, fontSize = 15.5.sp, color = c.ink)
                Text(b.meaning, fontFamily = AtkinsonFontFamily, fontSize = 13.sp, color = c.jade)
            }
            HorizontalDivider(color = c.faint, thickness = 1.dp)
        }
        Spacer(Modifier.height(28.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .border(1.dp, c.line, RoundedCornerShape(14.dp))
                    .clickable { onDone() }
                    .padding(vertical = 15.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text("Done", fontFamily = AtkinsonFontFamily, fontSize = 14.5.sp, color = c.ink)
            }
            if (hasNextUnit) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(c.btnBg)
                        .clickable { onNextUnit() }
                        .padding(vertical = 15.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("Next Lesson →", fontFamily = AtkinsonFontFamily, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = c.btnFg)
                }
            }
        }
    }
}
