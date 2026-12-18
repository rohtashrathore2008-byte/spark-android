package app.spark.lang.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.spark.lang.core.domain.PromptStyle
import app.spark.lang.ui.theme.AtkinsonFontFamily
import app.spark.lang.ui.theme.LiterataFontFamily
import app.spark.lang.ui.theme.LocalSparkColors

@Composable
fun SessionScreen(
    sprint: SprintUiState,
    onClose: () -> Unit,
    onSelectChoice: (Int) -> Unit,
    onTypedChange: (String) -> Unit,
    onSubmitText: () -> Unit,
    onPlayAudio: () -> Unit,
    onToggleSlow: () -> Unit,
    onToggleHint: () -> Unit,
    onToggleRevealText: () -> Unit,
    onNext: () -> Unit,
    onTenMore: () -> Unit,
) {
    val c = LocalSparkColors.current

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
                text = if (sprint.finished) "Completed" else "${sprint.index + 1} of ${sprint.cards.size.coerceAtLeast(1)} · ${sprint.kind.label}",
                fontFamily = AtkinsonFontFamily,
                fontSize = 12.5.sp,
                color = c.stone,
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
                Text(
                    text = displayText,
                    fontFamily = if (showText && card.targetLanguagePrompt != null) LiterataFontFamily else AtkinsonFontFamily,
                    fontSize = if (showText && (card.targetLanguagePrompt?.length ?: 0) <= 4) 56.sp else 23.sp,
                    lineHeight = if (showText && (card.targetLanguagePrompt?.length ?: 0) <= 4) 64.sp else 32.sp,
                    color = if (showText) c.ink else c.stone,
                )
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

            // Audio + Speed + Hint pills
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
            }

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
        Text(
            text = "SET COMPLETE",
            fontFamily = AtkinsonFontFamily,
            fontSize = 12.sp,
            letterSpacing = 0.8.sp,
            color = c.jade,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "$accuracy%",
            fontFamily = AtkinsonFontFamily,
            fontSize = 64.sp,
            color = c.jade,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "${sprint.answeredCount} items reviewed in ${min}m ${sec}s · FSRS updated",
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
