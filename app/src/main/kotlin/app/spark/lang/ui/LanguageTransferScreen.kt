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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.spark.lang.audio.LtPlayerUiState
import app.spark.lang.core.domain.LtTrackItem
import app.spark.lang.data.user.LtTrackProgressEntity
import app.spark.lang.ui.theme.AtkinsonFontFamily
import app.spark.lang.ui.theme.LiterataFontFamily
import app.spark.lang.ui.theme.LocalSparkColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LanguageTransferScreen(
    tracks: List<LtTrackItem>,
    progressByTrack: Map<Int, LtTrackProgressEntity>,
    playerState: LtPlayerUiState,
    isCachedFn: (LtTrackItem) -> Boolean,
    onClose: () -> Unit,
    onSelectAndToggle: (LtTrackItem) -> Unit,
    onSeekBy: (Long) -> Unit,
    onSeekTo: (Long) -> Unit,
    onCycleSpeed: () -> Unit,
    onPracticeTrack: (LtTrackItem) -> Unit,
    onOpenLinkedUnit: (String) -> Unit,
) {
    val c = LocalSparkColors.current
    val nextUp = playerState.activeTrack
        ?: tracks.firstOrNull { progressByTrack[it.trackNum]?.completed != true }
        ?: tracks.firstOrNull()
    var nowPlayingTrack by remember(playerState.activeTrack?.trackNum) {
        mutableStateOf(playerState.activeTrack)
    }
    val doneCount = progressByTrack.values.count { it.completed }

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
                text = "← Back",
                fontFamily = AtkinsonFontFamily,
                fontSize = 14.sp,
                color = c.stone,
                modifier = Modifier.clickable { onClose() },
            )
            Text(
                text = "$doneCount / ${tracks.size} finished",
                fontFamily = AtkinsonFontFamily,
                fontSize = 12.5.sp,
                color = if (doneCount > 0) c.jade else c.stone,
            )
        }

        Spacer(Modifier.height(16.dp))

        Text(
            text = "Language Transfer · French",
            fontFamily = LiterataFontFamily,
            fontSize = 24.sp,
            color = c.ink,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "40 audio lessons · tap any episode to listen or save offline",
            fontFamily = AtkinsonFontFamily,
            fontSize = 13.sp,
            color = c.stone,
        )

        if (nextUp != null) {
            Spacer(Modifier.height(16.dp))
            val isPlaying = playerState.activeTrack?.trackNum == nextUp.trackNum && playerState.isPlaying
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(c.sheet)
                    .border(1.dp, c.line, RoundedCornerShape(18.dp))
                    .clickable {
                        if (playerState.activeTrack?.trackNum != nextUp.trackNum) {
                            onSelectAndToggle(nextUp)
                        }
                        nowPlayingTrack = nextUp
                    }
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        text = if (isPlaying) "Now playing · Track ${nextUp.trackNum}" else "Up next · Track ${nextUp.trackNum}",
                        fontFamily = AtkinsonFontFamily,
                        fontSize = 12.sp,
                        color = c.amber,
                        fontWeight = FontWeight.Medium,
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = nextUp.title,
                        fontFamily = LiterataFontFamily,
                        fontSize = 17.sp,
                        color = c.ink,
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(99.dp))
                        .background(c.btnBg)
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                ) {
                    Text(
                        text = if (isPlaying) "Controls" else "▶ Listen",
                        fontFamily = AtkinsonFontFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = c.btnFg,
                    )
                }
            }
        }

        Spacer(Modifier.height(18.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
            tracks.forEach { t ->
                val isActive = playerState.activeTrack?.trackNum == t.trackNum
                val prog = progressByTrack[t.trackNum]
                val done = prog?.completed == true
                val cached = isCachedFn(t)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isActive) c.sheet else Color.Transparent)
                        .clickable {
                            if (!isActive || !playerState.isPlaying) {
                                onSelectAndToggle(t)
                            }
                            nowPlayingTrack = t
                        }
                        .padding(vertical = 13.dp, horizontal = if (isActive) 12.dp else 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = "${t.trackNum}. ${t.title}",
                            fontFamily = AtkinsonFontFamily,
                            fontSize = 15.sp,
                            fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
                            color = when {
                                isActive -> c.amber
                                done -> c.jade
                                else -> c.ink
                            },
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = t.focus,
                            fontFamily = AtkinsonFontFamily,
                            fontSize = 12.5.sp,
                            color = c.stone,
                            maxLines = 2,
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = if (done) "✓" else formatMmSs(t.durationSec * 1000L),
                            fontFamily = AtkinsonFontFamily,
                            fontSize = 12.5.sp,
                            color = if (done) c.jade else c.stone,
                        )
                        if (cached) {
                            Text("Saved", fontFamily = AtkinsonFontFamily, fontSize = 11.sp, color = c.dim)
                        }
                    }
                }
                HorizontalDivider(color = c.faint, thickness = 1.dp)
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    val sheetTrack = nowPlayingTrack
    if (sheetTrack != null) {
        ModalBottomSheet(
            onDismissRequest = { nowPlayingTrack = null },
            containerColor = c.sheet,
        ) {
            val saved = progressByTrack[sheetTrack.trackNum]
            val cached = isCachedFn(sheetTrack)
            val isSameTrack = playerState.activeTrack?.trackNum == sheetTrack.trackNum
            val durMs = if (isSameTrack && playerState.durationMs > 0) playerState.durationMs else (sheetTrack.durationSec * 1000L)
            val posMs = if (isSameTrack) playerState.positionMs else (saved?.positionMs ?: 0L)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 8.dp)
                    .navigationBarsPadding(),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Track ${sheetTrack.trackNum} of ${tracks.size}",
                        fontFamily = AtkinsonFontFamily,
                        fontSize = 12.5.sp,
                        color = c.peri,
                        fontWeight = FontWeight.Medium,
                    )
                    Text(
                        text = when {
                            playerState.isDownloading && isSameTrack -> "Downloading ${(playerState.downloadProgress * 100).toInt()}%…"
                            cached -> "Saved offline ✓"
                            else -> "Streams (${(sheetTrack.lqBytes / (1024 * 1024)).coerceAtLeast(1)} MB)"
                        },
                        fontFamily = AtkinsonFontFamily,
                        fontSize = 12.sp,
                        color = if (cached) c.jade else c.stone,
                    )
                }

                Spacer(Modifier.height(8.dp))
                Text(
                    text = sheetTrack.title,
                    fontFamily = LiterataFontFamily,
                    fontSize = 21.sp,
                    color = c.ink,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = sheetTrack.focus,
                    fontFamily = AtkinsonFontFamily,
                    fontSize = 13.5.sp,
                    color = c.stone,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Pause when prompted and say the French out loud before the student answers.",
                    fontFamily = AtkinsonFontFamily,
                    fontSize = 12.5.sp,
                    color = c.amber,
                )

                if (playerState.isDownloading && isSameTrack) {
                    Spacer(Modifier.height(12.dp))
                    LinearProgressIndicator(
                        progress = { playerState.downloadProgress },
                        modifier = Modifier.fillMaxWidth(),
                        color = c.amber,
                        trackColor = c.line,
                    )
                }

                if (!playerState.error.isNullOrBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(playerState.error!!, fontFamily = AtkinsonFontFamily, fontSize = 12.5.sp, color = c.coral)
                }

                Spacer(Modifier.height(12.dp))
                Slider(
                    value = posMs.toFloat(),
                    onValueChange = { onSeekTo(it.toLong()) },
                    valueRange = 0f..durMs.coerceAtLeast(1L).toFloat(),
                    enabled = isSameTrack && !playerState.isDownloading,
                    colors = SliderDefaults.colors(
                        thumbColor = c.amber,
                        activeTrackColor = c.amber,
                        inactiveTrackColor = c.line,
                    ),
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(formatMmSs(posMs), fontFamily = AtkinsonFontFamily, fontSize = 12.sp, color = c.stone)
                    Text(formatMmSs(durMs), fontFamily = AtkinsonFontFamily, fontSize = 12.sp, color = c.stone)
                }

                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, c.line, RoundedCornerShape(12.dp))
                            .clickable { onSeekBy(-10_000L) }
                            .padding(horizontal = 12.dp, vertical = 11.dp),
                    ) {
                        Text("-10s", fontFamily = AtkinsonFontFamily, fontSize = 13.sp, color = c.stone)
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(c.btnBg)
                            .clickable { onSelectAndToggle(sheetTrack) }
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = when {
                                isSameTrack && playerState.isDownloading -> "Buffering…"
                                isSameTrack && playerState.isPlaying -> "⏸ Pause"
                                else -> "▶ Play"
                            },
                            fontFamily = AtkinsonFontFamily,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = c.btnFg,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, c.line, RoundedCornerShape(12.dp))
                            .clickable { onSeekBy(15_000L) }
                            .padding(horizontal = 12.dp, vertical = 11.dp),
                    ) {
                        Text("+15s", fontFamily = AtkinsonFontFamily, fontSize = 13.sp, color = c.stone)
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, c.line, RoundedCornerShape(12.dp))
                            .clickable { onCycleSpeed() }
                            .padding(horizontal = 12.dp, vertical = 11.dp),
                    ) {
                        Text("${playerState.speed}×", fontFamily = AtkinsonFontFamily, fontSize = 13.sp, color = c.amber)
                    }
                }

                Spacer(Modifier.height(14.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(c.jade.copy(alpha = 0.14f))
                            .border(1.dp, c.jade, RoundedCornerShape(14.dp))
                            .clickable {
                                nowPlayingTrack = null
                                onPracticeTrack(sheetTrack)
                            }
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "Practice Track #${sheetTrack.trackNum} →",
                            fontFamily = AtkinsonFontFamily,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = c.jade,
                        )
                    }
                    if (sheetTrack.linkedUnitId.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .border(1.dp, c.line, RoundedCornerShape(14.dp))
                                .clickable {
                                    nowPlayingTrack = null
                                    onOpenLinkedUnit(sheetTrack.linkedUnitId)
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                        ) {
                            Text("Lesson", fontFamily = AtkinsonFontFamily, fontSize = 13.5.sp, color = c.peri)
                        }
                    }
                }
                Spacer(Modifier.height(18.dp))
            }
        }
    }
}

private fun formatMmSs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val m = totalSec / 60
    val s = totalSec % 60
    return "%d:%02d".format(m, s)
}
