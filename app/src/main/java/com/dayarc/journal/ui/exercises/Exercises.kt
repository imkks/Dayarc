package com.dayarc.journal.ui.exercises

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.SystemClock
import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dayarc.journal.ui.audio.DayarcAudio
import com.dayarc.journal.ui.audio.VoiceGuide
import com.dayarc.journal.ui.Clay
import com.dayarc.journal.ui.Cream
import com.dayarc.journal.ui.DayarcIcons
import com.dayarc.journal.ui.PosterDark
import com.dayarc.journal.ui.PrimaryButton
import com.dayarc.journal.ui.Sage
import com.dayarc.journal.ui.Serif
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin

/* ---------------- shared dark chrome (matches Breathing) ---------------- */

@Composable
private fun darkChipColors() = FilterChipDefaults.filterChipColors(
    containerColor = Color.Transparent,
    labelColor = Cream.copy(alpha = 0.7f),
    selectedContainerColor = Cream.copy(alpha = 0.16f),
    selectedLabelColor = Cream,
)

@Composable
private fun darkChipBorder() = FilterChipDefaults.filterChipBorder(
    enabled = true, selected = false,
    borderColor = Cream.copy(alpha = 0.3f),
    selectedBorderColor = Cream,
)

@Composable
private fun ExerciseHeader(title: String, onBack: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
            Icon(DayarcIcons.ArrowBack, "Back", tint = Cream)
        }
        Spacer(Modifier.weight(1f))
        Text(title, style = MaterialTheme.typography.labelMedium, color = Cream.copy(alpha = 0.72f))
        Spacer(Modifier.weight(1f))
        Spacer(Modifier.size(48.dp))
    }
}

/* ---------------- chime: synthesized, no audio assets ---------------- */

/**
 * One soft bowl strike: 432 Hz fundamental + quieter octave, exponential
 * decay, short fade-in so there is no click. Rendered to PCM and played
 * through AudioTrack; failures (no audio route, silent policy) are swallowed
 * so the timer never depends on sound.
 */
private fun playChime(strikes: Int = 1) {
    runCatching {
        val sampleRate = 44_100
        val strikeSeconds = 2.4
        val gapSeconds = 0.9
        val totalSeconds = strikeSeconds + (strikes - 1) * gapSeconds
        val frames = (sampleRate * totalSeconds).toInt()
        val pcm = ShortArray(frames)
        for (s in 0 until strikes) {
            val start = (s * gapSeconds * sampleRate).toInt()
            val strikeFrames = (strikeSeconds * sampleRate).toInt()
            for (i in 0 until strikeFrames) {
                val idx = start + i
                if (idx >= frames) break
                val t = i.toDouble() / sampleRate
                val fadeIn = minOf(1.0, t / 0.01)
                val envelope = fadeIn * exp(-2.6 * t)
                val wave = sin(2 * PI * 432.0 * t) + 0.35 * sin(2 * PI * 864.0 * t) +
                    0.12 * sin(2 * PI * 1296.0 * t)
                val sample = (wave / 1.47 * envelope * 0.55 * Short.MAX_VALUE)
                pcm[idx] = (pcm[idx] + sample.toInt()).coerceIn(
                    Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()
                ).toShort()
            }
        }
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(frames * 2)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        track.write(pcm, 0, frames)
        track.play()
        // Release after playback finishes; static mode plays the whole buffer.
        Thread {
            runCatching {
                Thread.sleep((totalSeconds * 1000).toLong() + 200)
                track.stop()
                track.release()
            }
        }.start()
    }
}

/* ---------------- Meditation ---------------- */

private val MeditationDurations = listOf(3, 5, 10, 15, 20)

/**
 * Quiet timer meditation. Pick a duration, Begin, one chime; the clay arc
 * fills and the sun dot travels it; three chimes at the end.
 *
 * Timing is anchored to [SystemClock.elapsedRealtime]: remaining time is
 * always recomputed from the segment start, never tick-counted, so frame
 * drops and backgrounding cannot drift it. Pause folds the current segment
 * into the accumulated total; resume starts a fresh segment.
 *
 * [onSessionDone] receives whole minutes sat: the chosen duration on natural
 * completion, elapsed whole minutes (may be 0) on early Finish. The caller
 * owns navigation after the callback, as with BreathingScreen's Finish the
 * screen also calls [onBack] after reporting.
 */
@Composable
fun MeditationScreen(onBack: () -> Unit, onSessionDone: (minutes: Int) -> Unit) {
    var minutes by remember { mutableStateOf(10) }
    var started by remember { mutableStateOf(false) }
    var running by remember { mutableStateOf(false) }
    var finished by remember { mutableStateOf(false) }
    // Elapsed before the current running segment; segment start on the
    // monotonic clock. remainingMs is derived, refreshed by the effect below.
    var accumulatedMs by remember { mutableLongStateOf(0L) }
    var segmentStartMs by remember { mutableLongStateOf(0L) }
    var remainingMs by remember { mutableLongStateOf(minutes * 60_000L) }
    val scope = rememberCoroutineScope()
    val view = LocalView.current
    val voiceContext = LocalContext.current

    // A meditation screen that sleeps mid-session is a broken promise.
    DisposableEffect(Unit) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false; DayarcAudio.stopPad() }
    }
    LaunchedEffect(running, finished) {
        if (finished) DayarcAudio.stopPad()
        else if (running) DayarcAudio.startPad() else DayarcAudio.stopPad()
    }

    val totalMs = minutes * 60_000L

    fun elapsedMs(): Long =
        accumulatedMs + if (running) SystemClock.elapsedRealtime() - segmentStartMs else 0L

    LaunchedEffect(running, started) {
        if (!started) {
            remainingMs = totalMs
            return@LaunchedEffect
        }
        while (running && !finished) {
            val left = (totalMs - elapsedMs()).coerceAtLeast(0L)
            remainingMs = left
            if (left <= 0L) {
                running = false
                finished = true
                accumulatedMs = totalMs
                view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                scope.launch(Dispatchers.Default) { DayarcAudio.bowl(strikes = 3); VoiceGuide.meditationEnd(voiceContext) }
                break
            }
            delay(200)
        }
        if (!running && started && !finished) {
            remainingMs = (totalMs - elapsedMs()).coerceAtLeast(0L)
        }
    }

    val progress = if (totalMs > 0) {
        (1f - remainingMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val animatedProgress by animateFloatAsState(
        progress, tween(300, easing = LinearEasing), label = "meditation"
    )
    val remainingSeconds = ((remainingMs + 999) / 1000).toInt()
    val clock = "%d:%02d".format(remainingSeconds / 60, remainingSeconds % 60)

    Column(
        Modifier.fillMaxSize().background(PosterDark).padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        ExerciseHeader("Meditation", onBack)

        if (!started) {
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MeditationDurations.forEach { m ->
                    FilterChip(
                        selected = minutes == m,
                        onClick = { minutes = m; remainingMs = m * 60_000L },
                        label = { Text("$m min") },
                        modifier = Modifier.heightIn(min = 48.dp),
                        colors = darkChipColors(), border = darkChipBorder(), leadingIcon = null
                    )
                }
            }
        }

        Spacer(Modifier.weight(1f))

        Box(
            Modifier.sizeIn(maxWidth = 288.dp, maxHeight = 288.dp)
                .fillMaxWidth(0.84f).aspectRatio(1f)
                .semantics {
                    contentDescription = when {
                        finished -> "Meditation complete"
                        !started -> "$minutes minute meditation, not started"
                        running -> "$clock remaining"
                        else -> "Paused, $clock remaining"
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val stroke = size.minDimension * 0.014f
                val inset = stroke * 2f
                val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
                val topLeft = Offset(inset, inset)
                // Hairline track, clay progress, sage horizon tick at the base.
                drawArc(
                    Cream.copy(alpha = 0.18f), -90f, 360f, false, topLeft, arcSize,
                    style = Stroke(stroke, cap = StrokeCap.Round)
                )
                if (animatedProgress > 0f) {
                    drawArc(
                        Clay, -90f, 360f * animatedProgress, false, topLeft, arcSize,
                        style = Stroke(stroke * 1.8f, cap = StrokeCap.Round)
                    )
                }
                val angle = (-90.0 + 360.0 * animatedProgress) * PI / 180.0
                val cx = size.width / 2 + (arcSize.width / 2) * cos(angle).toFloat()
                val cy = size.height / 2 + (arcSize.height / 2) * sin(angle).toFloat()
                drawCircle(Clay, radius = size.minDimension * 0.026f, center = Offset(cx, cy))
                drawLine(
                    Sage.copy(alpha = 0.7f),
                    Offset(size.width * 0.42f, size.height - inset / 2),
                    Offset(size.width * 0.58f, size.height - inset / 2),
                    strokeWidth = stroke, cap = StrokeCap.Round
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    if (finished) "Done" else clock,
                    style = TextStyle(
                        fontFamily = Serif, fontWeight = FontWeight.SemiBold,
                        fontSize = 56.sp, lineHeight = 56.sp, fontFeatureSettings = "tnum"
                    ),
                    color = Cream
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    when {
                        finished -> "$minutes min sat"
                        !started -> "Sit, breathe, begin"
                        running -> "remaining"
                        else -> "paused"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = Cream.copy(alpha = 0.72f)
                )
            }
        }

        Spacer(Modifier.weight(1f))

        when {
            finished -> PrimaryButton(
                "Done",
                { onSessionDone(minutes); onBack() },
                Modifier.fillMaxWidth(), icon = DayarcIcons.Check
            )
            !started -> PrimaryButton(
                "Begin",
                {
                    started = true
                    running = true
                    accumulatedMs = 0L
                    segmentStartMs = SystemClock.elapsedRealtime()
                    remainingMs = totalMs
                    scope.launch(Dispatchers.Default) { DayarcAudio.bowl(strikes = 1); DayarcAudio.startPad(); VoiceGuide.meditationIntro(voiceContext) }
                },
                Modifier.fillMaxWidth(), icon = DayarcIcons.Play
            )
            else -> Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                OutlinedButton(
                    onClick = {
                        if (running) {
                            accumulatedMs = elapsedMs()
                            running = false
                        } else {
                            segmentStartMs = SystemClock.elapsedRealtime()
                            running = true
                        }
                    },
                    modifier = Modifier.heightIn(min = 56.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Cream)
                ) {
                    Icon(if (running) DayarcIcons.Pause else DayarcIcons.Play, null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (running) "Pause" else "Resume")
                }
                PrimaryButton(
                    "Finish",
                    {
                        val satMinutes = (elapsedMs() / 60_000L).toInt()
                        running = false
                        onSessionDone(satMinutes)
                        onBack()
                    },
                    icon = DayarcIcons.Check
                )
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}

/* ---------------- Grounding 5-4-3-2-1 ---------------- */

private data class GroundingStep(val count: Int, val sense: String, val line: String)

private val GroundingSteps = listOf(
    GroundingStep(5, "See", "Five things around you. Name them slowly."),
    GroundingStep(4, "Touch", "Four things you can feel. The chair, the air, your hands."),
    GroundingStep(3, "Hear", "Three sounds, near or far."),
    GroundingStep(2, "Smell", "Two scents, however faint."),
    GroundingStep(1, "Taste", "One taste, or one slow breath."),
)

/**
 * 5-4-3-2-1 senses walk. One step at a time: big number, sense, one short
 * line. Tap the step area or Next to advance; five segments show progress.
 * No text field on purpose — naming silently is the exercise, and a keyboard
 * would break the calm. [onDone] fires from the finish state's Done button;
 * the caller owns navigation after it.
 */
@Composable
fun GroundingScreen(onBack: () -> Unit, onDone: () -> Unit) {
    val voiceContext = LocalContext.current
    LaunchedEffect(Unit) { VoiceGuide.groundingIntro(voiceContext) }
    var step by remember { mutableStateOf(0) }
    val done = step >= GroundingSteps.size
    val view = LocalView.current

    fun advance() {
        if (!done) {
            step += 1
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        }
    }

    Column(
        Modifier.fillMaxSize().background(PosterDark).padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        ExerciseHeader("Grounding", onBack)
        Spacer(Modifier.height(24.dp))

        // Five segments: filled clay up to the current step.
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GroundingSteps.indices.forEach { i ->
                Box(
                    Modifier.weight(1f).height(4.dp).clip(RoundedCornerShape(2.dp))
                        .background(
                            when {
                                done || i < step -> Clay
                                i == step -> Clay.copy(alpha = 0.55f)
                                else -> Cream.copy(alpha = 0.18f)
                            }
                        )
                        .semantics {
                            contentDescription =
                                "Step ${i + 1} of ${GroundingSteps.size}" +
                                    if (i == step && !done) ", current" else ""
                        }
                )
            }
        }

        Spacer(Modifier.weight(1f))

        if (!done) {
            val current = GroundingSteps[step]
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
                    .clickable { advance() }
                    .padding(horizontal = 16.dp, vertical = 24.dp)
                    .semantics {
                        contentDescription =
                            "${current.count} things you can ${current.sense.lowercase()}. Tap to continue."
                    },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    "${current.count}",
                    style = TextStyle(
                        fontFamily = Serif, fontWeight = FontWeight.SemiBold,
                        fontSize = 84.sp, lineHeight = 84.sp, fontFeatureSettings = "tnum"
                    ),
                    color = Clay
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    current.sense,
                    fontFamily = Serif, fontWeight = FontWeight.SemiBold,
                    fontSize = 32.sp, lineHeight = 36.sp, color = Cream
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    current.line,
                    style = MaterialTheme.typography.bodyLarge,
                    color = Cream.copy(alpha = 0.72f),
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(24.dp))
                // Remaining counts as quiet dots: data without words.
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    repeat(current.count) {
                        Box(
                            Modifier.size(8.dp).clip(CircleShape)
                                .background(Sage.copy(alpha = 0.8f))
                        )
                    }
                }
            }
        } else {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Canvas(Modifier.size(width = 96.dp, height = 48.dp)) {
                    val stroke = 2.4.dp.toPx()
                    drawArc(
                        Clay, 180f, 180f, false,
                        Offset(size.width * 0.08f, size.height * 0.18f),
                        Size(size.width * 0.84f, size.height * 1.5f),
                        style = Stroke(stroke, cap = StrokeCap.Round)
                    )
                    drawCircle(
                        Clay, radius = 4.dp.toPx(),
                        center = Offset(size.width / 2, size.height * 0.18f)
                    )
                    drawLine(
                        Sage.copy(alpha = 0.8f),
                        Offset(0f, size.height - 2f),
                        Offset(size.width, size.height - 2f),
                        strokeWidth = stroke, cap = StrokeCap.Round
                    )
                }
                Spacer(Modifier.height(24.dp))
                Text(
                    "Here, now",
                    fontFamily = Serif, fontWeight = FontWeight.SemiBold,
                    fontSize = 32.sp, lineHeight = 36.sp, color = Cream,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    "You are in this room, in this moment.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = Cream.copy(alpha = 0.72f),
                    textAlign = TextAlign.Center
                )
            }
        }

        Spacer(Modifier.weight(1f))

        if (!done) {
            PrimaryButton(
                if (step == GroundingSteps.lastIndex) "Finish" else "Next",
                { advance() },
                Modifier.fillMaxWidth(),
                icon = if (step == GroundingSteps.lastIndex) DayarcIcons.Check
                else DayarcIcons.ArrowRight
            )
        } else {
            PrimaryButton("Done", onDone, Modifier.fillMaxWidth(), icon = DayarcIcons.Check)
        }
        Spacer(Modifier.height(12.dp))
    }
}
