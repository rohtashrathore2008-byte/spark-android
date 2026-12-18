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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.spark.lang.audio.VoiceCoachUiState
import app.spark.lang.core.domain.PracticeKind
import app.spark.lang.core.domain.PromptStyle
import app.spark.lang.core.domain.Rating
import kotlinx.coroutines.delay
import app.spark.lang.ui.theme.AtkinsonFontFamily
import app.spark.lang.ui.theme.LiterataFontFamily
import app.spark.lang.ui.theme.LocalSparkColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SessionScreen(
    sprint: SprintUiState,
    voiceState: VoiceCoachUiState,
    onClose: () -> Unit,
    onSelectChoice: (Int) -> Unit,
    onTypedChange: (String) -> Unit,
    onSubmitText: () -> Unit,
    onSelectTile: (Int) -> Unit,
    onDeselectTile: (Int) -> Unit,
    onClearTiles: () -> Unit,
    onSubmitTiles: () -> Unit,
    onPeekWord: (String) -> Unit,
    onSpeakCard: () -> Unit,
    onStopSpeak: () -> Unit,
    onCompareVoice: (String) -> Unit,
    onRateCard: (Rating) -> Unit,
    onPlayAudio: () -> Unit,
    onToggleSlow: () -> Unit,
    onToggleHint: () -> Unit,
    onToggleRevealText: () -> Unit,
    onNext: () -> Unit,
    onTenMore: () -> Unit,
) {
    val c = LocalSparkColors.current
    var elapsedSec by remember(sprint.startedAtMs) { mutableIntStateOf(0) }
    if (sprint.kind == PracticeKind.CHECKPOINT && !sprint.finished && sprint.startedAtMs > 0L) {
        LaunchedEffect(sprint.startedAtMs) {
            while (true) {
                elapsedSec = ((System.currentTimeMillis() - sprint.startedAtMs) / 1000L).toInt().coerceAtLeast(0)
                delay(1000L)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.ground)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 14.dp),
    ) {
        // Top sprint bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "× End set",
                fontFamily = AtkinsonFontFamily,
                fontSize = 13.5.sp,
                color = c.stone,
                modifier = Modifier.clickable { onClose() },
            )
            Text(
                text = when {
                    sprint.finished -> "Completed"
                    sprint.kind == PracticeKind.CHECKPOINT ->
                        "${sprint.index + 1}/${sprint.cards.size.coerceAtLeast(1)} · %d:%02d / 15:00".format(elapsedSec / 60, elapsedSec % 60)
                    else -> "${sprint.index + 1} of ${sprint.cards.size.coerceAtLeast(1)} · ${sprint.kind.label}"
                },
                fontFamily = AtkinsonFontFamily,
                fontSize = 12.5.sp,
                color = if (sprint.kind == PracticeKind.CHECKPOINT) c.amber else c.stone,
            )
        }

        Spacer(Modifier.height(12.dp))

        if (sprint.loading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = c.amber, strokeWidth = 2.dp)
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "Building ${sprint.level} set…",
                        fontFamily = AtkinsonFontFamily,
                        fontSize = 13.5.sp,
                        color = c.stone,
                    )
                }
            }
            return
        }

        if (sprint.finished || sprint.currentCard == null) {
            SprintCompleteView(
                sprint = sprint,
                onDone = onClose,
                onTenMore = onTenMore,
            )
            return
        }

        // 10-segment hairline progress indicator
        val total = sprint.cards.size.coerceAtLeast(1)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            for (i in 0 until total) {
                val segColor = when {
                    i < sprint.index -> c.jade
                    i == sprint.index -> c.amber
                    else -> c.line
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(segColor)
                )
            }
        }

        val card = sprint.currentCard!!
        val isListening = card.tag.contains("Listening")

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(top = 24.dp),
        ) {
            Text(
                text = card.tag.uppercase(),
                fontFamily = AtkinsonFontFamily,
                fontSize = 11.5.sp,
                letterSpacing = 0.6.sp,
                color = c.peri,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = card.headline,
                fontFamily = AtkinsonFontFamily,
                fontSize = 15.sp,
                color = c.stone,
            )

            Spacer(Modifier.height(16.dp))

            val showText = !isListening || sprint.revealListeningText || sprint.revealed
            val displayText = if (showText) card.targetLanguagePrompt else card.audioText?.let { "Audio ready · tap Hear below" }

            if (!displayText.isNullOrBlank()) {
                if (showText && card.segments.isNotEmpty() && (card.targetLanguagePrompt?.length ?: 0) > 4) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        card.segments.forEach { seg ->
                            val hasGloss = card.glossMap.containsKey(seg)
                            Text(
                                text = seg,
                                fontFamily = LiterataFontFamily,
                                fontSize = 23.sp,
                                lineHeight = 32.sp,
                                color = if (sprint.peekedToken == seg) c.amber else c.ink,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (hasGloss) c.sheet.copy(alpha = 0.65f) else Color.Transparent)
                                    .clickable { onPeekWord(seg) }
                                    .padding(horizontal = if (hasGloss) 4.dp else 1.dp),
                            )
                        }
                    }
                } else {
                    Text(
                        text = displayText,
                        fontFamily = if (showText && card.targetLanguagePrompt != null) LiterataFontFamily else AtkinsonFontFamily,
                        fontSize = if (showText && (card.targetLanguagePrompt?.length ?: 0) <= 4) 56.sp else 23.sp,
                        lineHeight = if (showText && (card.targetLanguagePrompt?.length ?: 0) <= 4) 64.sp else 32.sp,
                        color = if (showText) c.ink else c.stone,
                    )
                }
            }

            if (!sprint.peekGloss.isNullOrBlank()) {
                Spacer(Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(c.sheet)
                        .border(1.dp, c.amber, RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = sprint.peekGloss!!,
                        fontFamily = AtkinsonFontFamily,
                        fontSize = 13.sp,
                        color = c.amber,
                    )
                }
            }

            if (!card.supportingNote.isNullOrBlank()) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = card.supportingNote!!,
                    fontFamily = AtkinsonFontFamily,
                    fontSize = 13.5.sp,
                    color = c.stone,
                )
            }

            Spacer(Modifier.height(16.dp))

            // Audio + Speed + Hint + Speak pills
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!card.audioText.isNullOrBlank() || card.tatoebaAudioId != null) {
                    SmallPill(label = "Hear", active = false, onClick = onPlayAudio)
                    SmallPill(label = "0.75× slow", active = sprint.slowAudio, onClick = onToggleSlow)
                }
                if (isListening && !sprint.revealed) {
                    SmallPill(
                        label = if (sprint.revealListeningText) "Hide text" else "Show text",
                        active = sprint.revealListeningText,
                        onClick = onToggleRevealText,
                    )
                }
                if (card.hint.isNotBlank() && !sprint.revealed) {
                    SmallPill(
                        label = "Hint",
                        active = sprint.hintVisible,
                        onClick = onToggleHint,
                    )
                }
                if (!sprint.revealed && (card.style is PromptStyle.TextInput || card.style is PromptStyle.WordTiles)) {
                    VoiceMicPill(
                        voiceState = voiceState,
                        onStartSpeak = onSpeakCard,
                        onStopSpeak = onStopSpeak,
                    )
                }
            }

            VoiceFeedbackCard(
                voiceState = voiceState,
                onCompareVoice = { onCompareVoice(card.audioText ?: card.headline) },
            )

            if (sprint.hintVisible && !sprint.revealed) {
                Spacer(Modifier.height(12.dp))
                Text(
                    text = card.hint,
                    fontFamily = AtkinsonFontFamily,
                    fontSize = 13.sp,
                    color = c.amber,
                )
            }

            HorizontalDivider(color = c.faint, thickness = 1.dp, modifier = Modifier.padding(vertical = 20.dp))

            when (val st = card.style) {
                is PromptStyle.Choice -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        st.options.forEachIndexed { optIdx, optText ->
                            val isSelected = sprint.selectedOption == optIdx
                            val isCorrectOpt = optIdx == st.correctIndex
                            val borderColor = when {
                                !sprint.revealed -> c.line
                                isCorrectOpt -> c.jade
                                isSelected -> c.coral
                                else -> c.faint
                            }
                            val bgColor = when {
                                !sprint.revealed -> c.sheet
                                isCorrectOpt -> c.jade.copy(alpha = 0.12f)
                                isSelected -> c.coral.copy(alpha = 0.12f)
                                else -> Color.Transparent
                            }
                            val textColor = when {
                                !sprint.revealed -> c.ink
                                isCorrectOpt -> c.jade
                                isSelected -> c.coral
                                else -> c.dim
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(bgColor)
                                    .border(1.dp, borderColor, RoundedCornerShape(14.dp))
                                    .clickable(enabled = !sprint.revealed) { onSelectChoice(optIdx) }
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = optText,
                                    fontFamily = AtkinsonFontFamily,
                                    fontSize = 15.sp,
                                    color = textColor,
                                    modifier = Modifier.weight(1f),
                                )
                                if (sprint.revealed && isCorrectOpt) {
                                    Text("✓", color = c.jade, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                } else if (sprint.revealed && isSelected && !isCorrectOpt) {
                                    Text("✕", color = c.coral, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
                is PromptStyle.TextInput -> {
                    OutlinedTextField(
                        value = sprint.typedText,
                        onValueChange = onTypedChange,
                        enabled = !sprint.revealed,
                        singleLine = true,
                        placeholder = {
                            Text(st.placeholder, fontFamily = AtkinsonFontFamily, color = c.dim)
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = c.amber,
                            unfocusedBorderColor = c.line,
                            focusedTextColor = c.ink,
                            unfocusedTextColor = c.ink,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (!sprint.revealed) {
                        Spacer(Modifier.height(12.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(c.btnBg)
                                .clickable { onSubmitText() }
                                .padding(vertical = 14.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "Check Answer",
                                fontFamily = AtkinsonFontFamily,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = c.btnFg,
                            )
                        }
                    }
                }
                is PromptStyle.WordTiles -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(c.sheet)
                            .border(1.dp, c.line, RoundedCornerShape(14.dp))
                            .padding(12.dp),
                    ) {
                        if (sprint.selectedTileIndices.isEmpty()) {
                            Text("Tap tiles below to construct...", fontFamily = AtkinsonFontFamily, fontSize = 13.5.sp, color = c.dim)
                        } else {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                sprint.selectedTileIndices.forEachIndexed { pos, bankIdx ->
                                    val tok = sprint.tileBank.getOrNull(bankIdx) ?: ""
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(c.pill)
                                            .border(1.dp, c.amber, RoundedCornerShape(10.dp))
                                            .clickable(enabled = !sprint.revealed) { onDeselectTile(pos) }
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                    ) {
                                        Text(tok, fontFamily = LiterataFontFamily, fontSize = 16.sp, color = c.ink)
                                    }
                                }
                            }
                        }
                    }
                    if (sprint.selectedTileIndices.isNotEmpty() && !sprint.revealed) {
                        Spacer(Modifier.height(10.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            Text("Clear tiles", fontFamily = AtkinsonFontFamily, fontSize = 12.5.sp, color = c.coral, modifier = Modifier.clickable { onClearTiles() })
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        sprint.tileBank.forEachIndexed { idx, tok ->
                            val used = idx in sprint.selectedTileIndices
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (used) Color.Transparent else c.sheet)
                                    .border(1.dp, if (used) c.faint else c.line, RoundedCornerShape(10.dp))
                                    .clickable(enabled = !used && !sprint.revealed) { onSelectTile(idx) }
                                    .padding(horizontal = 13.dp, vertical = 9.dp),
                            ) {
                                Text(tok, fontFamily = LiterataFontFamily, fontSize = 16.sp, color = if (used) c.dim else c.ink)
                            }
                        }
                    }
                    if (!sprint.revealed) {
                        Spacer(Modifier.height(14.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(c.btnBg)
                                .clickable { onSubmitTiles() }
                                .padding(vertical = 14.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "Check Answer",
                                fontFamily = AtkinsonFontFamily,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = c.btnFg,
                            )
                        }
                    }
                }
            }

            if (sprint.revealed) {
                Spacer(Modifier.height(16.dp))
                val ok = sprint.wasCorrect == true
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(c.sheet)
                        .border(1.dp, if (ok) c.jade else c.coral, RoundedCornerShape(14.dp))
                        .padding(14.dp),
                ) {
                    Text(
                        text = if (ok) "Clean recall · scheduled ahead" else "Missed · re-queued at end of set",
                        fontFamily = AtkinsonFontFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (ok) c.jade else c.coral,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = card.explanation,
                        fontFamily = LiterataFontFamily,
                        fontSize = 14.5.sp,
                        lineHeight = 21.sp,
                        color = c.ink,
                    )
                    if (ok) {
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                Rating.HARD to "Hard",
                                Rating.GOOD to "Good",
                                Rating.EASY to "Easy",
                            ).forEach { (r, label) ->
                                val active = sprint.chosenRating == r
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(99.dp))
                                        .background(if (active) c.jade.copy(alpha = 0.2f) else Color.Transparent)
                                        .border(1.dp, if (active) c.jade else c.line, RoundedCornerShape(99.dp))
                                        .clickable { onRateCard(r) }
                                        .padding(horizontal = 11.dp, vertical = 5.dp),
                                ) {
                                    Text(label, fontFamily = AtkinsonFontFamily, fontSize = 12.sp, color = if (active) c.jade else c.stone)
                                }
                            }
                        }
                    }
                }
            }
        }

        if (sprint.revealed) {
            Spacer(Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(c.btnBg)
                    .clickable { onNext() }
                    .padding(vertical = 15.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (sprint.index + 1 >= sprint.cards.size) "Finish Set →" else "Next →",
                    fontFamily = AtkinsonFontFamily,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = c.btnFg,
                )
            }
        }
    }
}

@Composable
private fun SprintCompleteView(
    sprint: SprintUiState,
    onDone: () -> Unit,
    onTenMore: () -> Unit,
) {
    val c = LocalSparkColors.current
    val elapsedSec = ((System.currentTimeMillis() - sprint.startedAtMs).coerceAtLeast(1000L) / 1000L).toInt()
    val min = elapsedSec / 60
    val sec = elapsedSec % 60
    val accuracy = if (sprint.answeredCount > 0) (sprint.correctCount * 100 / sprint.answeredCount) else 100

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
    ) {
        val isCheckpoint = sprint.kind == PracticeKind.CHECKPOINT
        val passedCheckpoint = isCheckpoint && accuracy >= 75
        Text(
            text = when {
                isCheckpoint && passedCheckpoint -> "${sprint.level} CHECKPOINT PASSED ✓"
                isCheckpoint -> "${sprint.level} CHECKPOINT COMPLETE"
                else -> "SET COMPLETE"
            },
            fontFamily = AtkinsonFontFamily,
            fontSize = 12.sp,
            letterSpacing = 0.8.sp,
            color = if (isCheckpoint && !passedCheckpoint) c.amber else c.jade,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "$accuracy%",
            fontFamily = AtkinsonFontFamily,
            fontSize = 64.sp,
            color = if (isCheckpoint && !passedCheckpoint) c.amber else c.jade,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = if (isCheckpoint) {
                "${sprint.correctCount}/${sprint.answeredCount} correct in ${min}m ${sec}s · 75%+ passes ${sprint.level}"
            } else {
                "${sprint.answeredCount} items reviewed in ${min}m ${sec}s · FSRS updated"
            },
            fontFamily = AtkinsonFontFamily,
            fontSize = 14.5.sp,
            color = c.stone,
        )
        Spacer(Modifier.height(34.dp))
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
                Text(
                    text = "Done",
                    fontFamily = AtkinsonFontFamily,
                    fontSize = 15.sp,
                    color = c.ink,
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(c.btnBg)
                    .clickable { onTenMore() }
                    .padding(vertical = 15.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "10 more →",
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
private fun SmallPill(label: String, active: Boolean, onClick: () -> Unit) {
    val c = LocalSparkColors.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(99.dp))
            .background(if (active) c.pill else Color.Transparent)
            .border(1.dp, if (active) c.stone else c.line, RoundedCornerShape(99.dp))
            .clickable { onClick() }
            .padding(horizontal = 13.dp, vertical = 7.dp),
    ) {
        Text(
            text = label,
            fontFamily = AtkinsonFontFamily,
            fontSize = 12.5.sp,
            color = if (active) c.ink else c.stone,
        )
    }
}
