package com.dayarc.journal.ui.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.tanh

/**
 * DayarcAudio — a procedural soundscape that is deliberately NOT tonal or looped.
 *
 * How it avoids sounding robotic / machine-made:
 *  - Breath is filtered *noise* (pink, Paul Kellet), never an oscillator. A resonant
 *    bandpass sweeps like a changing airway: brighter on the inhale (~900–1400 Hz),
 *    darker on the exhale (~500–800 Hz), so in and out are timbrally different.
 *  - Amplitude follows a raised-cosine shape across each phase (loudest mid-breath,
 *    feathering at the turnarounds) with separate attack/release smoothing — no
 *    linear ramps, no clicks, no hard gates. Holds keep a faint room tone instead
 *    of digital silence.
 *  - Micro-variation: slow random-walk LFOs (0.05–0.2 Hz) drift filter cutoff ±15%,
 *    amplitude ±10% and stereo width, so no two breaths are ever identical.
 *  - Stereo is decorrelated noise per ear; the image narrows on the inhale and
 *    widens on the exhale, like air moving through a body.
 *  - The bowl uses inharmonic partials (1, 2.74, 5.43, 8.21) in slightly detuned
 *    pairs, so it beats and shimmers like struck metal, with a soft noise strike.
 *  - The pad is detuned soft-harmonic oscillators whose levels wander independently
 *    (strings breathing), with the 9th slowly morphing in and out over ~30 s.
 *  - Everything is mixed sample-accurately on one engine thread into one AudioTrack,
 *    soft-clipped with tanh, faded in/out — no start/stop clicks, no assets, offline.
 */
object DayarcAudio {

    // ---- public state -------------------------------------------------------

    @Volatile
    var muted: Boolean = false
        private set

    fun setMuted(muted: Boolean) {
        this.muted = muted
    }

    // Phase: 0=IN 1=HOLD_IN 2=OUT 3=HOLD_OUT. Written from UI ~20x/sec.
    @Volatile private var breathPhase: Int = 3
    @Volatile private var breathProgress: Float = 0f
    @Volatile private var breathLevel: Float = 0f

    @Volatile private var breathOn: Boolean = false
    @Volatile private var padOn: Boolean = false

    fun startBreath() {
        breathOn = true
        ensureEngine()
    }

    fun setBreath(phase: Int, progress: Float, level: Float) {
        breathPhase = phase.coerceIn(0, 3)
        breathProgress = progress.coerceIn(0f, 1f)
        breathLevel = level.coerceIn(0f, 1f)
    }

    fun stopBreath() {
        breathOn = false
    }

    fun startPad() {
        padOn = true
        ensureEngine()
    }

    fun stopPad() {
        padOn = false
    }

    /** Fire-and-forget singing bowl. Strikes are spaced ~1.6 s apart. */
    fun bowl(strikes: Int = 1) {
        val n = strikes.coerceIn(1, 8)
        val now = sampleClock
        for (i in 0 until n) {
            bowlVoices.add(BowlVoice(startSample = now + (i * 1.6 * SAMPLE_RATE).toLong()))
        }
        ensureEngine()
    }

    // ---- engine -------------------------------------------------------------

    private const val SAMPLE_RATE = 44100
    private const val CHUNK_FRAMES = 1024

    @Volatile private var engineRunning: Boolean = false
    @Volatile private var sampleClock: Long = 0L
    private val engineLock = Any()
    private val bowlVoices = CopyOnWriteArrayList<BowlVoice>()

    private fun ensureEngine() {
        synchronized(engineLock) {
            if (engineRunning) return
            engineRunning = true
            try {
                Thread({ runEngine() }, "dayarc-audio").apply {
                    isDaemon = true
                    priority = Thread.MAX_PRIORITY - 1
                    start()
                }
            } catch (t: Throwable) {
                engineRunning = false
            }
        }
    }

    private class BowlVoice(val startSample: Long) {
        // Per-partial phase for the two detuned oscillators of each partial.
        val phases = DoubleArray(PARTIALS.size * 2)
        var noiseLp: Float = 0f
        var done: Boolean = false
    }

    // Inharmonic bowl partials: ratio, gain, decay time-constant (seconds).
    private class Partial(val ratio: Double, val gain: Float, val tau: Double)
    private val PARTIALS = arrayOf(
        Partial(1.00, 1.00f, 6.0),
        Partial(2.74, 0.55f, 3.2),
        Partial(5.43, 0.28f, 1.6),
        Partial(8.21, 0.13f, 0.8),
    )
    private const val BOWL_FUNDAMENTAL = 196.0 // G3
    private const val BOWL_LENGTH_SEC = 9.0

    /** Fast xorshift RNG — white noise source, no allocation, no locking. */
    private class Rng(seed: Long) {
        private var state: Long = if (seed == 0L) 0x2545F4914F6CDD1DL else seed
        fun nextFloat(): Float { // -1..1
            var x = state
            x = x xor (x shl 13)
            x = x xor (x ushr 7)
            x = x xor (x shl 17)
            state = x
            return ((x ushr 40).toFloat() / (1 shl 23).toFloat()) - 1f
        }
        fun nextUnit(): Float = (nextFloat() + 1f) * 0.5f // 0..1
    }

    /** Paul Kellet pink-noise filter state, one per ear. */
    private class PinkNoise {
        private var b0 = 0f; private var b1 = 0f; private var b2 = 0f
        private var b3 = 0f; private var b4 = 0f; private var b5 = 0f; private var b6 = 0f
        fun next(white: Float): Float {
            b0 = 0.99886f * b0 + white * 0.0555179f
            b1 = 0.99332f * b1 + white * 0.0750759f
            b2 = 0.96900f * b2 + white * 0.1538520f
            b3 = 0.86650f * b3 + white * 0.3104856f
            b4 = 0.55000f * b4 + white * 0.5329522f
            b5 = -0.7616f * b5 - white * 0.0168980f
            val pink = b0 + b1 + b2 + b3 + b4 + b5 + b6 + white * 0.5362f
            b6 = white * 0.115926f
            return pink * 0.11f // ~unit scale
        }
    }

    /** State-variable filter giving a resonant bandpass (the "airway"). */
    private class Svf {
        var low: Float = 0f
        var band: Float = 0f
        fun process(input: Float, f: Float, q: Float): Float {
            // f = 2*sin(pi*fc/sr), q = 1/Q-ish damping. Clamped for stability.
            low += f * band
            val high = input - low - q * band
            band += f * high
            return band
        }
    }

    private fun runEngine() {
        var track: AudioTrack? = null
        try {
            val minBuf = AudioTrack.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_STEREO,
                AudioFormat.ENCODING_PCM_16BIT,
            )
            track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setSampleRate(SAMPLE_RATE)
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                        .build()
                )
                .setBufferSizeInBytes(maxOf(minBuf, CHUNK_FRAMES * 4 * 4))
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
            track.play()
            renderLoop(track)
        } catch (t: Throwable) {
            // No audio route / route lost: swallow, engine simply stops.
        } finally {
            try { track?.pause(); track?.flush(); track?.release() } catch (t: Throwable) { }
            synchronized(engineLock) { engineRunning = false }
            // If work arrived while we were shutting down, restart.
            if (breathOn || padOn || bowlVoices.isNotEmpty()) ensureEngine()
        }
    }

    private fun renderLoop(track: AudioTrack) {
        val buffer = ShortArray(CHUNK_FRAMES * 2)
        val rngL = Rng(0x123456789L)
        val rngR = Rng(0x987654321L)
        val rngCtl = Rng(0xABCDEF123L)
        val pinkL = PinkNoise(); val pinkR = PinkNoise()
        val svfL = Svf(); val svfR = Svf()
        var lp1L = 0f; var lp2L = 0f; var lp1R = 0f; var lp2R = 0f
        var padLpL = 0f; var padLpR = 0f

        // Smoothed control values (one-pole per sample; coefficients precomputed).
        var masterGain = 0f          // fade in/out + mute, ~300 ms
        var breathEnv = 0f           // breath amplitude envelope
        var cutoffHz = 700f          // airway formant centre
        var width = 0.8f             // stereo width
        var padGain = 0f             // pad attack/release envelope

        // Random-walk LFOs: current value drifts toward a target, retargeted rarely.
        var lfoCut = 1f; var lfoCutTarget = 1f
        var lfoAmp = 1f; var lfoAmpTarget = 1f
        var lfoWidth = 1f; var lfoWidthTarget = 1f
        var lfoTimer = 0

        // Pad: Cmaj9 — C3 E3 G3 B3 D4. Two detuned oscillators per note.
        val padFreqs = doubleArrayOf(130.81, 164.81, 196.00, 246.94, 293.66)
        val padPan = floatArrayOf(-0.35f, 0.25f, 0f, 0.4f, -0.45f)
        val padPhases = DoubleArray(padFreqs.size * 2)
        val padAmps = FloatArray(padFreqs.size) { 0.7f }
        val padAmpTargets = FloatArray(padFreqs.size) { 0.7f }
        var padTimer = 0
        var morphPhase = 0.0 // 9th morph, ~30 s period

        val twoPi = 2.0 * PI
        var idleSamples = 0L

        while (true) {
            val wantSound = breathOn || padOn || bowlVoices.isNotEmpty()
            if (!wantSound && masterGain < 0.001f) {
                idleSamples += CHUNK_FRAMES
                if (idleSamples > SAMPLE_RATE / 2) break // fully faded: release track
            } else {
                idleSamples = 0L
            }

            for (frame in 0 until CHUNK_FRAMES) {
                // -- slow control updates (every ~6 ms) -----------------------
                if (++lfoTimer >= 256) {
                    lfoTimer = 0
                    // Retarget each LFO with low probability => 0.05–0.2 Hz wander.
                    if (rngCtl.nextUnit() < 0.06f) lfoCutTarget = 0.85f + rngCtl.nextUnit() * 0.30f
                    if (rngCtl.nextUnit() < 0.05f) lfoAmpTarget = 0.90f + rngCtl.nextUnit() * 0.20f
                    if (rngCtl.nextUnit() < 0.04f) lfoWidthTarget = 0.80f + rngCtl.nextUnit() * 0.40f
                    lfoCut += (lfoCutTarget - lfoCut) * 0.02f
                    lfoAmp += (lfoAmpTarget - lfoAmp) * 0.02f
                    lfoWidth += (lfoWidthTarget - lfoWidth) * 0.02f
                }
                if (++padTimer >= 2048) {
                    padTimer = 0
                    for (i in padAmpTargets.indices) {
                        if (rngCtl.nextUnit() < 0.10f) {
                            padAmpTargets[i] = 0.35f + rngCtl.nextUnit() * 0.65f
                        }
                    }
                }

                // -- master gain: fade + mute --------------------------------
                val masterTarget = if (wantSound && !muted) 1f else 0f
                masterGain += (masterTarget - masterGain) * 0.00008f // ~300 ms

                var outL = 0f
                var outR = 0f

                // -- breath ---------------------------------------------------
                if (breathOn || breathEnv > 0.0005f) {
                    val phase = breathPhase
                    val prog = breathProgress
                    val level = breathLevel

                    // Raised-cosine shape across the phase: soft at both ends.
                    val shape = sin(PI * prog).toFloat().let { it * it * (3f - 2f * it) }
                    val envTarget: Float
                    val cutoffTarget: Float
                    val widthTarget: Float
                    when (phase) {
                        0 -> { // IN: brighter airway, narrower image
                            envTarget = 0.16f + 0.84f * shape
                            cutoffTarget = 900f + 500f * prog
                            widthTarget = 0.55f
                        }
                        2 -> { // OUT: darker, wider, a touch softer
                            envTarget = (0.14f + 0.86f * shape) * 0.82f
                            cutoffTarget = 800f - 300f * prog
                            widthTarget = 1.05f
                        }
                        else -> { // holds: faint room tone, never digital zero
                            envTarget = 0.045f
                            cutoffTarget = 600f
                            widthTarget = 0.85f
                        }
                    }
                    val scaledEnv = if (breathOn) envTarget * (0.55f + 0.45f * level) else 0f
                    // Asymmetric smoothing: gentle attack, slower release.
                    val envCoeff = if (scaledEnv > breathEnv) 0.00045f else 0.00022f
                    breathEnv += (scaledEnv - breathEnv) * envCoeff
                    cutoffHz += (cutoffTarget * lfoCut - cutoffHz) * 0.0006f
                    width += (widthTarget * lfoWidth - width) * 0.0004f

                    // Pink noise -> 2 cascaded one-pole lowpass -> resonant bandpass.
                    var nL = pinkL.next(rngL.nextFloat())
                    var nR = pinkR.next(rngR.nextFloat())
                    lp1L += (nL - lp1L) * 0.32f; lp2L += (lp1L - lp2L) * 0.32f; nL = lp2L
                    lp1R += (nR - lp1R) * 0.32f; lp2R += (lp1R - lp2R) * 0.32f; nR = lp2R
                    val f = (2.0 * sin(PI * cutoffHz / SAMPLE_RATE)).toFloat().coerceIn(0.01f, 0.9f)
                    val bpL = svfL.process(nL, f, 0.85f)
                    val bpR = svfR.process(nR, f, 0.85f)
                    // Mix body (lowpass) + airway resonance (bandpass).
                    var bL = (nL * 0.85f + bpL * 1.6f) * breathEnv * lfoAmp * 0.35f
                    var bR = (nR * 0.85f + bpR * 1.6f) * breathEnv * lfoAmp * 0.35f
                    // Width: inhale narrows, exhale widens.
                    val mid = (bL + bR) * 0.5f
                    val side = (bL - bR) * 0.5f * width
                    bL = mid + side
                    bR = mid - side
                    outL += bL
                    outR += bR
                }

                // -- pad ------------------------------------------------------
                val padTarget = if (padOn) 1f else 0f
                // ~3 s attack, ~2 s release.
                padGain += (padTarget - padGain) * (if (padOn) 0.0000076f else 0.000011f)
                if (padGain > 0.0005f) {
                    morphPhase += twoPi / (SAMPLE_RATE * 30.0)
                    if (morphPhase > twoPi) morphPhase -= twoPi
                    val ninth = 0.35f + 0.65f * (0.5f + 0.5f * sin(morphPhase).toFloat())
                    var pL = 0f
                    var pR = 0f
                    for (i in padFreqs.indices) {
                        padAmps[i] += (padAmpTargets[i] - padAmps[i]) * 0.00001f
                        var amp = padAmps[i]
                        if (i == padFreqs.lastIndex) amp *= ninth // D4 morphs in/out
                        var note = 0f
                        for (osc in 0..1) {
                            val detune = if (osc == 0) 0.9994 else 1.0006
                            padPhases[i * 2 + osc] += twoPi * padFreqs[i] * detune / SAMPLE_RATE
                            if (padPhases[i * 2 + osc] > twoPi) padPhases[i * 2 + osc] -= twoPi
                            val ph = padPhases[i * 2 + osc]
                            // Soft triangle-ish: fundamental + gentle 2nd/3rd harmonics.
                            note += (sin(ph) + 0.28 * sin(2.0 * ph) + 0.09 * sin(3.0 * ph)).toFloat()
                        }
                        note *= amp * 0.5f
                        val pan = padPan[i]
                        pL += note * (1f - maxOf(pan, 0f))
                        pR += note * (1f + minOf(pan, 0f))
                    }
                    // Gentle lowpass keeps it warm, never buzzy.
                    padLpL += (pL - padLpL) * 0.055f
                    padLpR += (pR - padLpR) * 0.055f
                    outL += padLpL * padGain * 0.11f
                    outR += padLpR * padGain * 0.11f
                }

                // -- bowl voices ----------------------------------------------
                if (bowlVoices.isNotEmpty()) {
                    var bowlSample = 0f
                    val it = bowlVoices.iterator()
                    while (it.hasNext()) {
                        val voice = it.next()
                        val age = sampleClock - voice.startSample
                        if (age < 0) continue
                        val t = age.toDouble() / SAMPLE_RATE
                        if (t > BOWL_LENGTH_SEC) {
                            voice.done = true
                            continue
                        }
                        var v = 0f
                        for (p in PARTIALS.indices) {
                            val partial = PARTIALS[p]
                            val decay = exp(-t / partial.tau).toFloat()
                            if (decay < 0.0005f) continue
                            for (osc in 0..1) {
                                val detune = if (osc == 0) 0.9992 else 1.0008
                                val idx = p * 2 + osc
                                voice.phases[idx] +=
                                    twoPi * BOWL_FUNDAMENTAL * partial.ratio * detune / SAMPLE_RATE
                                if (voice.phases[idx] > twoPi) voice.phases[idx] -= twoPi
                                v += sin(voice.phases[idx]).toFloat() * partial.gain * decay * 0.5f
                            }
                        }
                        // Soft strike transient: 30 ms of lowpassed noise.
                        if (t < 0.03) {
                            val white = rngCtl.nextFloat()
                            voice.noiseLp += (white - voice.noiseLp) * 0.25f
                            v += voice.noiseLp * (1f - (t / 0.03).toFloat()) * 0.35f
                        }
                        // Feather the very start so the strike has no click edge.
                        val attack = minOf(1f, (t / 0.004).toFloat())
                        bowlSample += v * attack * 0.30f
                    }
                    // Slight stereo: bowl sits centre, a breath wider on the right.
                    outL += bowlSample * 0.92f
                    outR += bowlSample
                }

                // -- master: soft clip + gain ---------------------------------
                val sL = tanh(outL * 1.15f) * masterGain
                val sR = tanh(outR * 1.15f) * masterGain
                buffer[frame * 2] = (sL.coerceIn(-1f, 1f) * 32767f).toInt().toShort()
                buffer[frame * 2 + 1] = (sR.coerceIn(-1f, 1f) * 32767f).toInt().toShort()
                sampleClock++
            }

            // Retire finished bowl voices outside the sample loop.
            if (bowlVoices.isNotEmpty()) bowlVoices.removeAll { it.done }

            val written = track.write(buffer, 0, buffer.size)
            if (written < 0) break // route lost
        }
    }
}
