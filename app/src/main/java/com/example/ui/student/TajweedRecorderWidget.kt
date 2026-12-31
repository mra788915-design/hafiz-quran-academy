package com.example.ui.student

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.ui.theme.AmberPromoEnd
import com.example.ui.theme.AmberPromoMid
import com.example.ui.theme.DeepTealHeroStart
import com.example.ui.theme.GoldChampagne
import com.example.ui.theme.JameelNooriNastaleeqFontFamily
import kotlinx.coroutines.delay
import java.io.File
import java.util.Locale

private fun createRecorder(context: Context): MediaRecorder {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        MediaRecorder(context)
    } else {
        @Suppress("DEPRECATION")
        MediaRecorder()
    }
}

/**
 * Interactive audio recording & playback widget for practicing Tajweed recitation
 * directly inside each Daily Quranic Quiz question.
 */
@Composable
fun TajweedRecorderWidget(
    questionId: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val dir = remember(context) { File(context.cacheDir, "tajweed_practice").apply { mkdirs() } }
    val audioFile = remember(questionId) { File(dir, "rec_${questionId}.m4a") }

    var hasRecording by remember(questionId) { mutableStateOf(audioFile.exists() && audioFile.length() > 100L) }
    var isRecording by remember(questionId) { mutableStateOf(false) }
    var isPlaying by remember(questionId) { mutableStateOf(false) }
    var elapsedSec by remember(questionId) { mutableIntStateOf(0) }
    var recordedDurationSec by remember(questionId) { mutableIntStateOf(0) }
    var permissionDenied by remember { mutableStateOf(false) }

    var recorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var player by remember { mutableStateOf<MediaPlayer?>(null) }

    fun releaseRecorder() {
        runCatching {
            recorder?.apply {
                stop()
                reset()
                release()
            }
        }
        recorder = null
        isRecording = false
    }

    fun releasePlayer() {
        runCatching {
            player?.apply {
                if (isPlaying) stop()
                reset()
                release()
            }
        }
        player = null
        isPlaying = false
    }

    fun startRecording() {
        releasePlayer()
        releaseRecorder()
        runCatching {
            if (audioFile.exists()) audioFile.delete()
            val mr = createRecorder(context).apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(96_000)
                setAudioSamplingRate(44_100)
                setOutputFile(audioFile.absolutePath)
                prepare()
                start()
            }
            recorder = mr
            elapsedSec = 0
            hasRecording = false
            isRecording = true
            permissionDenied = false
        }.onFailure { err ->
            releaseRecorder()
            Toast.makeText(
                context,
                "Could not start mic: ${err.localizedMessage ?: "Unavailable"}",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    fun stopRecording() {
        if (!isRecording) return
        val secs = elapsedSec.coerceAtLeast(1)
        releaseRecorder()
        if (audioFile.exists() && audioFile.length() > 100L) {
            hasRecording = true
            recordedDurationSec = secs
        } else {
            hasRecording = false
        }
    }

    fun togglePlayback() {
        if (isPlaying) {
            releasePlayer()
            return
        }
        if (!audioFile.exists() || audioFile.length() <= 100L) return
        releaseRecorder()
        runCatching {
            val mp = MediaPlayer().apply {
                setDataSource(audioFile.absolutePath)
                setOnCompletionListener {
                    releasePlayer()
                }
                setOnErrorListener { _, _, _ ->
                    releasePlayer()
                    true
                }
                prepare()
                start()
            }
            player = mp
            elapsedSec = 0
            isPlaying = true
        }.onFailure {
            releasePlayer()
            Toast.makeText(context, "Unable to play recording", Toast.LENGTH_SHORT).show()
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permissionDenied = false
            startRecording()
        } else {
            permissionDenied = true
        }
    }

    LaunchedEffect(isRecording, isPlaying) {
        if (isRecording || isPlaying) {
            while (isRecording || isPlaying) {
                delay(1000L)
                elapsedSec += 1
                if (isRecording && elapsedSec >= 45) {
                    stopRecording()
                }
            }
        }
    }

    DisposableEffect(questionId) {
        onDispose {
            releaseRecorder()
            releasePlayer()
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "tajweed_mic_pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.18f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 650, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )
    val barPhase by pulseTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 480, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "wave_bar"
    )

    val formattedTimer = remember(elapsedSec, recordedDurationSec, isRecording, isPlaying) {
        val sec = if (isRecording || isPlaying) elapsedSec else recordedDurationSec
        String.format(Locale.US, "%02d:%02d", sec / 60, sec % 60)
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color.White.copy(alpha = 0.11f),
        border = BorderStroke(
            width = 1.dp,
            color = when {
                isRecording -> Color(0xFFFCA5A5)
                isPlaying -> AmberPromoMid
                else -> GoldChampagne.copy(alpha = 0.35f)
            }
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("tajweed_recorder_widget")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .graphicsLayer {
                                if (isRecording) {
                                    scaleX = pulseScale
                                    scaleY = pulseScale
                                }
                            }
                            .clip(CircleShape)
                            .background(
                                when {
                                    isRecording -> Color(0xFFDC2626)
                                    else -> AmberPromoEnd
                                }
                            )
                            .clickable {
                                if (isRecording) {
                                    stopRecording()
                                } else {
                                    val granted = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.RECORD_AUDIO
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (granted) startRecording()
                                    else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            }
                            .testTag("tajweed_record_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isRecording) Icons.Default.Stop else Icons.Default.Mic,
                            contentDescription = if (isRecording) "Stop Recording" else "Record Tajweed Practice",
                            tint = if (isRecording) Color.White else DeepTealHeroStart,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when {
                                isRecording -> "Recording Tajweed... ($formattedTimer)"
                                isPlaying -> "Playing Your Voice ($formattedTimer)"
                                hasRecording -> "Recorded • Tap Play ($formattedTimer)"
                                else -> "Practice Your Tajweed"
                            },
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 1
                        )
                        Text(
                            text = when {
                                isRecording -> "اپنی تلاوت صاف آواز میں پڑھیں"
                                hasRecording -> "قاری صاحب سے اپنی ادائیگی کا موازنہ کریں"
                                else -> "مائیک دبائیں اور اپنی تلاوت ریکارڈ کر کے سنیں"
                            },
                            fontFamily = JameelNooriNastaleeqFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                            lineHeight = 20.sp,
                            color = GoldChampagne.copy(alpha = 0.92f),
                            maxLines = 1
                        )
                    }
                }

                // Animated Waveform Bars while Recording or Playing
                AnimatedVisibility(visible = isRecording || isPlaying) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(end = 4.dp)
                    ) {
                        listOf(0.6f, 1f, 0.45f, 0.9f, 0.55f).forEachIndexed { i, mult ->
                            val h = (6 + 16 * (if (i % 2 == 0) barPhase else 1.25f - barPhase) * mult).coerceIn(5f, 22f)
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .height(h.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (isRecording) Color(0xFFFCA5A5) else GoldChampagne)
                            )
                        }
                    }
                }

                if (hasRecording && !isRecording) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { togglePlayback() },
                            modifier = Modifier.testTag("tajweed_playback_btn")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(if (isPlaying) Color(0xFFDC2626) else GoldChampagne),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                                    contentDescription = if (isPlaying) "Stop Playback" else "Play Recording",
                                    tint = if (isPlaying) Color.White else DeepTealHeroStart,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        IconButton(
                            onClick = {
                                releasePlayer()
                                runCatching { audioFile.delete() }
                                hasRecording = false
                                recordedDurationSec = 0
                            },
                            modifier = Modifier.testTag("tajweed_delete_rec_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = "Delete Recording",
                                tint = Color(0xFFFECACA),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                } else if (!isRecording) {
                    Icon(
                        imageVector = Icons.Default.GraphicEq,
                        contentDescription = null,
                        tint = GoldChampagne.copy(alpha = 0.6f),
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .size(20.dp)
                    )
                }
            }

            if (permissionDenied) {
                Text(
                    text = "Microphone permission is needed to record your Tajweed recitation. Please allow it when prompted.",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFFECACA)
                )
            }
        }
    }
}
