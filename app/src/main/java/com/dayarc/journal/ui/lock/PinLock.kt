package com.dayarc.journal.ui.lock

import android.content.Context
import android.util.Base64
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.keyframes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.dayarc.journal.ui.QuietButton
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.security.MessageDigest
import java.security.SecureRandom
import kotlin.math.roundToInt

/**
 * PIN storage. Only a salted, iterated SHA-256 hash is kept, in a private
 * SharedPreferences file — the PIN itself is never stored. A 4-digit PIN has
 * just 10,000 possibilities, so the real defences are the iteration count
 * (slows offline guessing if the file leaks) and the attempt lockout in
 * [verify] (5 wrong tries locks entry for 30s, doubling each further failure,
 * capped at 5 minutes). This is a privacy screen for a journal on a shared
 * phone, not a substitute for the device lock.
 */
object PinStore {
    private const val PREFS = "dayarc_pin_lock"
    private const val KEY_SALT = "salt"
    private const val KEY_HASH = "hash"
    private const val KEY_FAILURES = "failures"
    private const val KEY_LOCKED_UNTIL = "locked_until"
    private const val ITERATIONS = 10_000
    private const val FREE_FAILURES = 5

    fun isSet(context: Context): Boolean =
        prefs(context).getString(KEY_HASH, null) != null

    /** Stores [pin] (exactly 4 digits), replacing any existing PIN. */
    fun set(context: Context, pin: String) {
        require(pin.length == 4 && pin.all { it.isDigit() }) { "PIN must be 4 digits" }
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        prefs(context).edit()
            .putString(KEY_SALT, Base64.encodeToString(salt, Base64.NO_WRAP))
            .putString(KEY_HASH, Base64.encodeToString(hash(salt, pin), Base64.NO_WRAP))
            .remove(KEY_FAILURES)
            .remove(KEY_LOCKED_UNTIL)
            .apply()
    }

    /**
     * Constant-time comparison. Returns false while locked out, even for the
     * correct PIN; check [lockoutRemainingMs] to explain why in the UI.
     */
    fun verify(context: Context, pin: String): Boolean {
        val prefs = prefs(context)
        if (lockoutRemainingMs(context) > 0) return false
        val salt = prefs.getString(KEY_SALT, null)?.let { Base64.decode(it, Base64.NO_WRAP) }
        val expected = prefs.getString(KEY_HASH, null)?.let { Base64.decode(it, Base64.NO_WRAP) }
        if (salt == null || expected == null) return false
        val ok = MessageDigest.isEqual(expected, hash(salt, pin))
        if (ok) {
            prefs.edit().remove(KEY_FAILURES).remove(KEY_LOCKED_UNTIL).apply()
        } else {
            val failures = prefs.getInt(KEY_FAILURES, 0) + 1
            val editor = prefs.edit().putInt(KEY_FAILURES, failures)
            if (failures >= FREE_FAILURES) {
                val lockMs = minOf(30_000L shl minOf(failures - FREE_FAILURES, 4), 300_000L)
                editor.putLong(KEY_LOCKED_UNTIL, System.currentTimeMillis() + lockMs)
            }
            editor.apply()
        }
        return ok
    }

    fun lockoutRemainingMs(context: Context): Long =
        (prefs(context).getLong(KEY_LOCKED_UNTIL, 0L) - System.currentTimeMillis())
            .coerceAtLeast(0L)

    fun clear(context: Context) {
        prefs(context).edit().clear().apply()
    }

    private fun hash(salt: ByteArray, pin: String): ByteArray {
        val digest = MessageDigest.getInstance("SHA-256")
        var value = salt + pin.toByteArray(Charsets.UTF_8)
        repeat(ITERATIONS) { value = digest.digest(value) }
        return value
    }

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}

/** Unlock gate. Call [onUnlocked] once the stored PIN is entered correctly. */
@Composable
fun PinLockScreen(onUnlocked: () -> Unit) {
    val context = LocalContext.current
    var entered by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var lockSeconds by remember { mutableIntStateOf(0) }
    val shake = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current

    LaunchedEffect(Unit) {
        while (true) {
            lockSeconds = ((PinStore.lockoutRemainingMs(context) + 999) / 1000).toInt()
            if (lockSeconds <= 0) break
            delay(500)
        }
    }

    PinScaffold(
        title = "Welcome back",
        subtitle = when {
            lockSeconds > 0 -> "Too many tries. Wait ${lockSeconds}s"
            error != null -> error!!
            else -> "Enter your PIN"
        },
        subtitleIsError = error != null || lockSeconds > 0,
        entered = entered,
        shakeOffsetPx = shake.value,
        padEnabled = lockSeconds <= 0,
        onDigit = { digit ->
            if (entered.length < 4) {
                error = null
                entered += digit
                if (entered.length == 4) {
                    if (PinStore.verify(context, entered)) {
                        onUnlocked()
                    } else {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        error = "Wrong PIN"
                        entered = ""
                        scope.launch { shake.shake() }
                        scope.launch {
                            while (true) {
                                lockSeconds =
                                    ((PinStore.lockoutRemainingMs(context) + 999) / 1000).toInt()
                                if (lockSeconds <= 0) break
                                delay(500)
                            }
                        }
                    }
                }
            }
        },
        onDelete = { if (entered.isNotEmpty()) entered = entered.dropLast(1) },
    )
}

/** Two-step setup: enter, then confirm. Stores the PIN only on a match. */
@Composable
fun PinSetupScreen(onDone: () -> Unit, onCancel: () -> Unit) {
    val context = LocalContext.current
    var first by remember { mutableStateOf<String?>(null) }
    var entered by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val shake = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current

    PinScaffold(
        title = if (first == null) "Set a PIN" else "Once more",
        subtitle = error ?: if (first == null) {
            "4 digits. Stored only on this phone"
        } else {
            "Same PIN again to confirm"
        },
        subtitleIsError = error != null,
        entered = entered,
        shakeOffsetPx = shake.value,
        padEnabled = true,
        onDigit = { digit ->
            if (entered.length < 4) {
                error = null
                entered += digit
                if (entered.length == 4) {
                    when {
                        first == null -> {
                            first = entered
                            entered = ""
                        }
                        entered == first -> {
                            PinStore.set(context, entered)
                            onDone()
                        }
                        else -> {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            error = "Didn't match. Start again"
                            first = null
                            entered = ""
                            scope.launch { shake.shake() }
                        }
                    }
                }
            }
        },
        onDelete = { if (entered.isNotEmpty()) entered = entered.dropLast(1) },
        footer = { QuietButton("Cancel", onCancel) },
    )
}

private suspend fun Animatable<Float, *>.shake() {
    animateTo(
        targetValue = 0f,
        animationSpec = keyframes {
            durationMillis = 320
            0f at 0
            -14f at 60
            12f at 130
            -8f at 200
            5f at 260
            0f at 320
        },
    )
}

@Composable
private fun PinScaffold(
    title: String,
    subtitle: String,
    subtitleIsError: Boolean,
    entered: String,
    shakeOffsetPx: Float,
    padEnabled: Boolean,
    onDigit: (Char) -> Unit,
    onDelete: () -> Unit,
    footer: @Composable () -> Unit = {},
) {
    val clay = MaterialTheme.colorScheme.primary
    val hairline = MaterialTheme.colorScheme.outline
    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        // Sun-arc signature, same geometry as the quote poster mark.
        Canvas(Modifier.size(width = 56.dp, height = 28.dp)) {
            drawArc(
                clay, 180f, 180f, false, Offset(2f, 2f),
                Size(size.width - 4f, size.height * 1.7f),
                style = Stroke(2.5f, cap = StrokeCap.Round),
            )
            drawLine(
                hairline, Offset(0f, size.height - 2f),
                Offset(size.width, size.height - 2f), 2.5f, StrokeCap.Round,
            )
            drawCircle(clay, 4f, Offset(size.width / 2, size.height - 8f))
        }
        Spacer(Modifier.height(24.dp))
        Text(
            title,
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = if (subtitleIsError) {
                MaterialTheme.colorScheme.error
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
        Spacer(Modifier.height(32.dp))
        Row(
            Modifier
                .offset { IntOffset(shakeOffsetPx.roundToInt(), 0) }
                .semantics { contentDescription = "${entered.length} of 4 digits entered" },
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            repeat(4) { i ->
                val filled = i < entered.length
                Box(
                    Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(if (filled) clay else MaterialTheme.colorScheme.background)
                        .border(1.4.dp, if (filled) clay else hairline, CircleShape),
                )
            }
        }
        Spacer(Modifier.height(40.dp))
        val rows = listOf("123", "456", "789", " 0D")
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                row.forEach { key ->
                    when (key) {
                        ' ' -> Spacer(Modifier.size(72.dp))
                        'D' -> PinKey("Del", enabled = padEnabled, onClick = onDelete)
                        else -> PinKey(
                            key.toString(),
                            enabled = padEnabled,
                            onClick = { onDigit(key) },
                        )
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
        Spacer(Modifier.height(8.dp))
        footer()
    }
}

@Composable
private fun PinKey(label: String, enabled: Boolean, onClick: () -> Unit) {
    val isDigit = label.length == 1 && label[0].isDigit()
    Box(
        Modifier
            .size(72.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onClick)
            .semantics {
                role = Role.Button
                contentDescription = if (isDigit) label else "Delete last digit"
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            style = if (isDigit) {
                MaterialTheme.typography.headlineMedium
            } else {
                MaterialTheme.typography.labelLarge
            },
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = if (enabled) 1f else 0.4f),
        )
    }
}
