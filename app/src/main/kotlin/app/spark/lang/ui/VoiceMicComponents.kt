package app.spark.lang.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import app.spark.lang.audio.VoiceCoachUiState
import app.spark.lang.ui.theme.AtkinsonFontFamily
import app.spark.lang.ui.theme.LiterataFontFamily
import app.spark.lang.ui.theme.LocalSparkColors

@Composable
fun VoiceMicPill(
    voiceState: VoiceCoachUiState,
    onStartSpeak: () -> Unit,
    onStopSpeak: () -> Unit,
) {
    val c = LocalSparkColors.current
    val context = LocalContext.current
    var permDeniedNote by remember { mutableStateOf(false) }
    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permDeniedNote = false
            onStartSpeak()
        } else {
            permDeniedNote = true
        }
    }

    Column {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(99.dp))
                .background(if (voiceState.isRecording) c.amber.copy(alpha = 0.2f) else c.sheet)
                .border(1.dp, if (voiceState.isRecording) c.amber else c.line, RoundedCornerShape(99.dp))
                .clickable {
                    if (voiceState.isRecording) {
                        onStopSpeak()
                    } else {
                        val hasPerm = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.RECORD_AUDIO
                        ) == PackageManager.PERMISSION_GRANTED
                        if (hasPerm) {
                            permDeniedNote = false
                            onStartSpeak()
                        } else {
                            permLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    }
                }
                .padding(horizontal = 13.dp, vertical = 7.dp),
        ) {
            Text(
                text = when {
                    voiceState.isRecording -> "⏹ Listening… (tap to stop)"
                    voiceState.isScoring -> "Checking voice…"
                    else -> "🎤 Speak"
                },
                fontFamily = AtkinsonFontFamily,
                fontSize = 12.5.sp,
                fontWeight = if (voiceState.isRecording) FontWeight.SemiBold else FontWeight.Normal,
                color = if (voiceState.isRecording) c.amber else c.ink,
            )
        }
        if (permDeniedNote) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Allow Microphone permission to speak your answer.",
                fontFamily = AtkinsonFontFamily,
                fontSize = 12.sp,
                color = c.coral,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VoiceFeedbackCard(
    voiceState: VoiceCoachUiState,
    onCompareVoice: () -> Unit,
) {
    val c = LocalSparkColors.current
    val eval = voiceState.evalResult
    val partial = voiceState.partialText

    if (voiceState.isRecording && partial.isNotBlank()) {
        Spacer(Modifier.height(10.dp))
        Text(
            text = "Hearing: “$partial”",
            fontFamily = AtkinsonFontFamily,
            fontSize = 13.sp,
            color = c.amber,
        )
    }

    if (!voiceState.error.isNullOrBlank()) {
        Spacer(Modifier.height(10.dp))
        Text(
            text = voiceState.error,
            fontFamily = AtkinsonFontFamily,
            fontSize = 12.5.sp,
            color = c.coral,
        )
    }

    if (eval != null) {
        Spacer(Modifier.height(12.dp))
        val border = if (eval.matched) c.jade else c.amber
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(c.sheet)
                .border(1.dp, border, RoundedCornerShape(14.dp))
                .padding(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = when {
                        eval.usedAzure && eval.overallScore != null ->
                            "Phoneme Score: ${eval.overallScore}/100"
                        eval.matched -> "Spoken match · ${eval.similarityPct}%"
                        else -> "Heard (${eval.similarityPct}% match)"
                    },
                    fontFamily = AtkinsonFontFamily,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (eval.matched) c.jade else c.amber,
                )
                if (eval.hasMirrorAudio) {
                    Text(
                        text = "🔁 Compare Voice",
                        fontFamily = AtkinsonFontFamily,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = c.peri,
                        modifier = Modifier.clickable { onCompareVoice() },
                    )
                }
            }

            if (eval.transcript.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = eval.transcript,
                    fontFamily = LiterataFontFamily,
                    fontSize = 16.sp,
                    color = c.ink,
                )
            }

            if (eval.wordScores.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    eval.wordScores.forEach { ws ->
                        val col = when {
                            ws.score >= 80 -> c.jade
                            ws.score >= 60 -> c.amber
                            else -> c.coral
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(col.copy(alpha = 0.12f))
                                .border(1.dp, col.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = if (eval.usedAzure) "${ws.word} ${ws.score}" else ws.word,
                                fontFamily = AtkinsonFontFamily,
                                fontSize = 12.sp,
                                color = col,
                            )
                        }
                    }
                }
            }

            if (eval.tips.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                eval.tips.forEach { tip ->
                    Text(
                        text = tip,
                        fontFamily = AtkinsonFontFamily,
                        fontSize = 12.sp,
                        color = c.stone,
                    )
                }
            }
        }
    }
}
