package com.dayarc.journal.ui.audio

import android.content.Context
import android.media.MediaPlayer
import android.util.Base64
import java.io.File

/**
 * Bundled AI voice guidance (generated once, cut and normalized).
 * Clips ship as base64 text in assets/voice so the repo stays text-only;
 * each is decoded once into cache and played over the procedural
 * DayarcAudio soundscape. One clip at a time; respects mute.
 */
object VoiceGuide {
    private var player: MediaPlayer? = null
    private val decoded = mutableMapOf<String, File>()

    private fun clipFile(context: Context, name: String): File? {
        decoded[name]?.let { if (it.exists()) return it }
        return try {
            val text = context.assets.open("voice/$name.b64")
                .bufferedReader().use { it.readText() }
            val bytes = Base64.decode(text, Base64.DEFAULT)
            val dir = File(context.cacheDir, "voice").apply { mkdirs() }
            val file = File(dir, "$name.mp3")
            file.writeBytes(bytes)
            decoded[name] = file
            file
        } catch (_: Exception) {
            null
        }
    }

    fun play(context: Context, name: String) {
        if (DayarcAudio.muted) return
        try {
            val file = clipFile(context.applicationContext, name) ?: return
            stop()
            player = MediaPlayer().apply {
                setDataSource(file.absolutePath)
                setVolume(0.9f, 0.9f)
                setOnCompletionListener { stop() }
                prepare()
                start()
            }
        } catch (_: Exception) {
            // Voice is guidance, never a crash path.
        }
    }

    fun intro(context: Context) = play(context, "voice_intro")
    fun breatheIn(context: Context) = play(context, "voice_breathe_in")
    fun hold(context: Context) = play(context, "voice_hold")
    fun letGo(context: Context) = play(context, "voice_let_go")
    fun rest(context: Context) = play(context, "voice_rest")
    fun again(context: Context) = play(context, "voice_again")
    fun wellDone(context: Context) = play(context, "voice_well_done")
    fun meditationIntro(context: Context) = play(context, "voice_meditation_intro")
    fun meditationEnd(context: Context) = play(context, "voice_meditation_end")
    fun groundingIntro(context: Context) = play(context, "voice_grounding_intro")

    fun stop() {
        try {
            player?.stop()
        } catch (_: Exception) {
        }
        try {
            player?.release()
        } catch (_: Exception) {
        }
        player = null
    }
}
