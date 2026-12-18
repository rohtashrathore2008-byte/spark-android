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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.spark.lang.core.domain.AnswerNormalizer
import app.spark.lang.core.domain.Lang
import app.spark.lang.core.domain.PassageItem
import app.spark.lang.data.user.FsrsEntity
import app.spark.lang.ui.theme.AtkinsonFontFamily
import app.spark.lang.ui.theme.LiterataFontFamily
import app.spark.lang.ui.theme.LocalSparkColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PassageReaderScreen(
    passage: PassageItem,
    readerState: ReaderUiState,
    knownWords: Set<String>,
    fsrsCards: List<FsrsEntity>,
    showJpFurigana: Boolean,
    onBack: () -> Unit,
    onPlayPassage: (Boolean) -> Unit,
    onPlayBroadcastAudio: () -> Unit,
    onToggleFurigana: () -> Unit,
    onLookupPhrase: (String, String?) -> Unit,
    onDismissLookup: () -> Unit,
    onAddToReview: () -> Unit,
    onToggleTranslation: () -> Unit,
    onAnswerQuestion: (Int, Int) -> Unit,
) {
    val c = LocalSparkColors.current
    val linesToShow = if (readerState.displayLines.isNotEmpty()) readerState.displayLines else passage.lines
    val knownPct = remember(passage.id, knownWords) {
        AnswerNormalizer.computeComprehensionPct(passage.lang, passage.lines, knownWords)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.ground)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Header bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "← Library",
                fontFamily = AtkinsonFontFamily,
                fontSize = 13.5.sp,
                color = c.stone,
                modifier = Modifier.clickable { onBack() },
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (passage.lang == Lang.JP) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(99.dp))
                            .background(if (showJpFurigana) c.sheet else Color.Transparent)
                            .border(1.dp, if (showJpFurigana) c.peri else c.line, RoundedCornerShape(99.dp))
                            .clickable { onToggleFurigana() }
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = if (showJpFurigana) "あ Furigana: On" else "あ Furigana: Off",
                            fontFamily = AtkinsonFontFamily,
                            fontSize = 11.5.sp,
                            color = if (showJpFurigana) c.peri else c.stone,
                        )
                    }
                }
                Text(
                    text = "${passage.level} · $knownPct% known",
                    fontFamily = AtkinsonFontFamily,
                    fontSize = 12.5.sp,
                    color = if (knownPct >= 70) c.jade else c.stone,
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp),
        ) {
            Text(
                text = passage.kind.uppercase(),
                fontFamily = AtkinsonFontFamily,
                fontSize = 11.5.sp,
                letterSpacing = 0.5.sp,
                color = c.peri,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = passage.title,
                fontFamily = LiterataFontFamily,
                fontSize = 21.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 28.sp,
                color = c.ink,
            )
            Spacer(Modifier.height(16.dp))

            // Clean Literata prose lines (tap French words or lines to look up & hear)
            linesToShow.forEach { ln ->
                if (ln.isBlank()) {
                    Spacer(Modifier.height(10.dp))
                } else if (passage.lang == Lang.FR) {
                    val words = ln.split(Regex("(?<=\\s)|(?=\\s)")).filter { it.isNotEmpty() }
                    FlowRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp),
                    ) {
                        words.forEach { tok ->
                            val clean = tok.trim()
                            Text(
                                text = tok,
                                fontFamily = LiterataFontFamily,
                                fontSize = 17.5.sp,
                                lineHeight = 29.sp,
                                color = c.ink,
                                modifier = if (clean.isNotEmpty()) {
                                    Modifier.clickable { onLookupPhrase(clean, passage.glossary[clean.lowercase()]) }
                                } else {
                                    Modifier
                                },
                            )
                        }
                    }
                } else {
                    Text(
                        text = ln,
                        fontFamily = LiterataFontFamily,
                        fontSize = 17.5.sp,
                        lineHeight = 29.sp,
                        color = c.ink,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onLookupPhrase(ln, null) }
                            .padding(vertical = 2.dp),
                    )
                }
            }

            // Whisper-underlined Glossary chips for instant 1-tap lookup + FSRS track
            if (passage.glossary.isNotEmpty()) {
                Spacer(Modifier.height(18.dp))
                Text(
                    text = "KEY PHRASES (TAP FOR MEANING & AUDIO)",
                    fontFamily = AtkinsonFontFamily,
                    fontSize = 11.5.sp,
                    color = c.stone,
                    letterSpacing = 0.5.sp,
                )
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    passage.glossary.forEach { (phrase, meaning) ->
                        val tracked = fsrsCards.any { it.itemKey == "${passage.lang.code}:${phrase.lowercase()}" }
                        Text(
                            text = phrase,
                            fontFamily = LiterataFontFamily,
                            fontSize = 15.sp,
                            color = if (tracked) c.amber else c.peri,
                            textDecoration = TextDecoration.Underline,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background((if (tracked) c.amber else c.peri).copy(alpha = 0.10f))
                                .clickable { onLookupPhrase(phrase, meaning) }
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                }
            }

            if (readerState.showTranslation && passage.translation.isNotBlank()) {
                Spacer(Modifier.height(16.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(c.sheet)
                        .border(1.dp, c.line, RoundedCornerShape(14.dp))
                        .padding(14.dp),
                ) {
                    Text("English Translation", fontFamily = AtkinsonFontFamily, fontSize = 11.5.sp, color = c.stone)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = passage.translation,
                        fontFamily = AtkinsonFontFamily,
                        fontSize = 13.5.sp,
                        lineHeight = 20.sp,
                        color = c.ink,
                    )
                }
            }

            HorizontalDivider(color = c.line, thickness = 1.dp, modifier = Modifier.padding(vertical = 22.dp))

            Text(
                text = "COMPREHENSION CHECK",
                fontFamily = AtkinsonFontFamily,
                fontSize = 11.5.sp,
                letterSpacing = 0.5.sp,
                color = c.stone,
            )
            Spacer(Modifier.height(10.dp))

            passage.questions.forEachIndexed { qIdx, q ->
                val chosen = readerState.answers[qIdx]
                Text(
                    text = "${qIdx + 1}. ${q.prompt}",
                    fontFamily = AtkinsonFontFamily,
                    fontSize = 14.5.sp,
                    color = c.ink,
                )
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    q.options.forEachIndexed { oIdx, opt ->
                        val answered = chosen != null
                        val isPicked = chosen == oIdx
                        val isRight = oIdx == q.correctIndex
                        val border = when {
                            !answered -> c.line
                            isRight -> c.jade
                            isPicked -> c.coral
                            else -> c.faint
                        }
                        val color = when {
                            !answered -> c.ink
                            isRight -> c.jade
                            isPicked -> c.coral
                            else -> c.dim
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.dp, border, RoundedCornerShape(12.dp))
                                .clickable(enabled = !answered) { onAnswerQuestion(qIdx, oIdx) }
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(opt, fontFamily = AtkinsonFontFamily, fontSize = 14.sp, color = color)
                            if (answered && isRight) Text("✓", color = c.jade, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                if (chosen != null && q.solution.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(q.solution, fontFamily = AtkinsonFontFamily, fontSize = 12.5.sp, color = c.stone)
                }
                Spacer(Modifier.height(16.dp))
            }
            Spacer(Modifier.height(16.dp))
        }

        // Quiet inline lookup sheet when a word/line is tapped
        readerState.lookup?.let { lk ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 6.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(c.sheet)
                    .border(1.dp, c.peri, RoundedCornerShape(16.dp))
                    .padding(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = lk.phrase,
                        fontFamily = LiterataFontFamily,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = c.ink,
                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(99.dp))
                                .background(if (lk.alreadyTracked) c.jade else c.peri)
                                .clickable(enabled = !lk.alreadyTracked) { onAddToReview() }
                                .padding(horizontal = 12.dp, vertical = 5.dp),
                        ) {
                            Text(
                                text = if (lk.alreadyTracked) "In FSRS ✓" else "+ Review",
                                fontFamily = AtkinsonFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                            )
                        }
                        Text(
                            text = "×",
                            fontSize = 18.sp,
                            color = c.stone,
                            modifier = Modifier.clickable { onDismissLookup() }.padding(horizontal = 4.dp),
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = lk.meaning,
                    fontFamily = AtkinsonFontFamily,
                    fontSize = 13.5.sp,
                    color = c.stone,
                )
            }
        }

        // Bottom Audio & Translation bar
        HorizontalDivider(color = c.faint, thickness = 1.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(c.tabBar)
                .padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "▶ Play audio",
                fontFamily = AtkinsonFontFamily,
                fontSize = 13.5.sp,
                color = c.ink,
                modifier = Modifier.clickable { onPlayPassage(false) },
            )
            if (!readerState.externalAudioUrl.isNullOrBlank()) {
                Text(
                    text = "🎧 Broadcast",
                    fontFamily = AtkinsonFontFamily,
                    fontSize = 13.5.sp,
                    color = c.jade,
                    modifier = Modifier.clickable { onPlayBroadcastAudio() },
                )
            } else {
                Text(
                    text = "0.75× slow",
                    fontFamily = AtkinsonFontFamily,
                    fontSize = 13.5.sp,
                    color = c.amber,
                    modifier = Modifier.clickable { onPlayPassage(true) },
                )
            }
            Text(
                text = if (readerState.showTranslation) "Hide Info" else if (passage.translation.startsWith("Source:")) "Source" else "Translation",
                fontFamily = AtkinsonFontFamily,
                fontSize = 13.5.sp,
                color = c.stone,
                modifier = Modifier.clickable { onToggleTranslation() },
            )
        }
    }
}
