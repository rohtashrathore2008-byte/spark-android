package app.spark.lang.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.spark.lang.core.domain.Pt
import app.spark.lang.core.domain.StrokeCharacterSpec
import app.spark.lang.core.domain.StrokeEvaluator
import app.spark.lang.ui.theme.AtkinsonFontFamily
import app.spark.lang.ui.theme.LiterataFontFamily
import app.spark.lang.ui.theme.LocalSparkColors

data class StrokeStudioUiState(
    val active: Boolean = false,
    val loading: Boolean = false,
    val selectedDeck: String = "Hiragana",
    val cards: List<StrokeCharacterSpec> = emptyList(),
    val index: Int = 0,
    val strokeIndex: Int = 0,
    val missCountOnStroke: Int = 0,
    val guideOn: Boolean = true,
    val hintText: String? = null,
    val completedCurrent: Boolean = false,
) {
    val current: StrokeCharacterSpec? get() = cards.getOrNull(index)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StrokeStudioScreen(
    state: StrokeStudioUiState,
    onClose: () -> Unit,
    onSelectDeck: (String) -> Unit,
    onToggleGuide: () -> Unit,
    onHear: () -> Unit,
    onStrokeDrawn: (List<Pt>) -> Unit,
    onResetChar: () -> Unit,
    onNextChar: () -> Unit,
) {
    val c = LocalSparkColors.current
    val decks = listOf("Hiragana", "Katakana", "N5", "N4", "N3", "N2", "N1")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.ground)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 14.dp),
    ) {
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
                text = if (state.cards.isEmpty()) "Stroke Studio"
                else "${state.index + 1} / ${state.cards.size} · ${state.selectedDeck}",
                fontFamily = AtkinsonFontFamily,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = c.stone,
            )
        }

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            decks.forEach { d ->
                val on = d == state.selectedDeck
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(99.dp))
                        .background(if (on) c.btnBg else Color.Transparent)
                        .border(1.dp, if (on) c.btnBg else c.line, RoundedCornerShape(99.dp))
                        .clickable { onSelectDeck(d) }
                        .padding(horizontal = 13.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = d,
                        fontFamily = AtkinsonFontFamily,
                        fontSize = 12.5.sp,
                        fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (on) c.btnFg else c.stone,
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        if (state.loading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = c.amber, strokeWidth = 2.dp)
            }
            return
        }

        val spec = state.current
        if (spec == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No characters in this deck.", fontFamily = AtkinsonFontFamily, color = c.stone)
            }
            return
        }

        val parsedPaths = remember(spec.char) {
            spec.strokesSvg.map { d ->
                runCatching { PathParser().parsePathString(d).toPath() }.getOrElse { Path() }
            }
        }
        val activeStrokeStart = remember(spec.char, state.strokeIndex) {
            spec.strokesSvg.getOrNull(state.strokeIndex)?.let {
                StrokeEvaluator.sampleSvgPath(it).firstOrNull()
            }
        }
        var liveDragPts by remember(spec.char, state.strokeIndex, state.completedCurrent) {
            mutableStateOf<List<Pt>>(emptyList())
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    if (spec.reading.isNotBlank()) {
                        Text(
                            text = spec.reading,
                            fontFamily = AtkinsonFontFamily,
                            fontSize = 15.sp,
                            color = c.amber,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(Modifier.height(2.dp))
                    }
                    Text(
                        text = spec.meaning,
                        fontFamily = LiterataFontFamily,
                        fontSize = 17.sp,
                        lineHeight = 23.sp,
                        color = c.ink,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(99.dp))
                            .border(1.dp, c.line, RoundedCornerShape(99.dp))
                            .clickable { onHear() }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Text("🔊 Hear", fontFamily = AtkinsonFontFamily, fontSize = 12.5.sp, color = c.peri)
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(99.dp))
                            .background(if (state.guideOn) c.sheet else c.amber.copy(alpha = 0.16f))
                            .border(1.dp, if (state.guideOn) c.line else c.amber, RoundedCornerShape(99.dp))
                            .clickable { onToggleGuide() }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = if (state.guideOn) "Guide: On" else "Blind",
                            fontFamily = AtkinsonFontFamily,
                            fontSize = 12.5.sp,
                            color = if (state.guideOn) c.stone else c.amber,
                        )
                    }
                }
            }

            if (spec.radicals.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    spec.radicals.forEach { rad ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(c.sheet)
                                .border(1.dp, c.line, RoundedCornerShape(8.dp))
                                .padding(horizontal = 9.dp, vertical = 4.dp),
                        ) {
                            Text(rad, fontFamily = AtkinsonFontFamily, fontSize = 12.sp, color = c.stone)
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            val showGhost = state.guideOn || state.missCountOnStroke >= 2 || state.completedCurrent
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(22.dp))
                    .background(c.sheet)
                    .border(1.dp, if (state.completedCurrent) c.jade else c.line, RoundedCornerShape(22.dp)),
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(spec.char, state.strokeIndex, state.completedCurrent) {
                            if (state.completedCurrent) return@pointerInput
                            detectDragGestures(
                                onDragStart = { offset ->
                                    val w = size.width.toFloat().coerceAtLeast(1f)
                                    val h = size.height.toFloat().coerceAtLeast(1f)
                                    liveDragPts = listOf(Pt(offset.x * 109f / w, offset.y * 109f / h))
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    val w = size.width.toFloat().coerceAtLeast(1f)
                                    val h = size.height.toFloat().coerceAtLeast(1f)
                                    liveDragPts = liveDragPts + Pt(
                                        change.position.x * 109f / w,
                                        change.position.y * 109f / h,
                                    )
                                },
                                onDragEnd = {
                                    val drawn = liveDragPts
                                    liveDragPts = emptyList()
                                    if (drawn.size >= 2) onStrokeDrawn(drawn)
                                },
                                onDragCancel = {
                                    liveDragPts = emptyList()
                                },
                            )
                        },
                ) {
                    val w = size.width
                    val h = size.height
                    // Subtle genkouyoushi crosshairs
                    drawLine(c.faint, Offset(w / 2f, 0f), Offset(w / 2f, h), strokeWidth = 2f)
                    drawLine(c.faint, Offset(0f, h / 2f), Offset(w, h / 2f), strokeWidth = 2f)

                    val sx = w / 109f
                    val sy = h / 109f

                    withTransform({
                        scale(scaleX = sx, scaleY = sy, pivot = Offset.Zero)
                    }) {
                        parsedPaths.forEachIndexed { idx, path ->
                            val isDone = idx < state.strokeIndex || state.completedCurrent
                            val isCurrent = idx == state.strokeIndex && !state.completedCurrent
                            when {
                                isDone -> drawPath(
                                    path = path,
                                    color = c.jade,
                                    style = Stroke(width = 6.2f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                                )
                                showGhost -> drawPath(
                                    path = path,
                                    color = if (isCurrent) c.stone.copy(alpha = 0.5f) else c.line,
                                    style = Stroke(width = 4.8f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                                )
                            }
                        }

                        if (!state.completedCurrent && showGhost && activeStrokeStart != null) {
                            drawCircle(
                                color = c.amber,
                                radius = 4.2f,
                                center = Offset(activeStrokeStart.x, activeStrokeStart.y),
                            )
                        }

                        if (liveDragPts.size >= 2) {
                            val livePath = Path().apply {
                                moveTo(liveDragPts.first().x, liveDragPts.first().y)
                                for (i in 1 until liveDragPts.size) {
                                    lineTo(liveDragPts[i].x, liveDragPts[i].y)
                                }
                            }
                            drawPath(
                                path = livePath,
                                color = c.ink,
                                style = Stroke(width = 6.5f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                            )
                        }
                    }
                }

                Text(
                    text = if (state.completedCurrent) "Complete ✓"
                    else "Stroke ${state.strokeIndex + 1} / ${spec.strokesSvg.size}",
                    fontFamily = AtkinsonFontFamily,
                    fontSize = 12.sp,
                    color = if (state.completedCurrent) c.jade else c.stone,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp),
                )
            }

            Spacer(Modifier.height(10.dp))
            Text(
                text = state.hintText ?: if (state.completedCurrent) {
                    "${spec.char} — cleanly drawn and added to FSRS review."
                } else {
                    "Start at the amber dot and draw stroke ${state.strokeIndex + 1} in order."
                },
                fontFamily = AtkinsonFontFamily,
                fontSize = 13.5.sp,
                color = when {
                    state.completedCurrent -> c.jade
                    state.hintText != null -> c.amber
                    else -> c.stone
                },
            )
            Spacer(Modifier.height(14.dp))
        }

        Spacer(Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .border(1.dp, c.line, RoundedCornerShape(14.dp))
                    .clickable { onResetChar() }
                    .padding(horizontal = 18.dp, vertical = 15.dp),
            ) {
                Text("Clear", fontFamily = AtkinsonFontFamily, fontSize = 14.5.sp, color = c.stone)
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(c.btnBg)
                    .clickable { onNextChar() }
                    .padding(vertical = 15.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (state.completedCurrent) "Next Character →" else "Skip →",
                    fontFamily = AtkinsonFontFamily,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = c.btnFg,
                )
            }
        }
    }
}
