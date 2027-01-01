package pl.catandroid.cybercat

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.SystemClock
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/**
 * Local synthetic cat-like vocal cues. No recording, microphone or network is used.
 * Audio is generated as short PCM chirps and played off the UI thread.
 */
object CatVoiceEngine {
    private const val PREFS = "cyber_cat_voice"
    private const val DEFAULT_NAME = "Kotek"
    private const val SAMPLE_RATE = 22_050

    private enum class Cue(
        val startHz: Double,
        val endHz: Double,
        val durationMs: Int,
        val brightness: Double,
        val purr: Boolean = false
    ) {
        SOFT_MIAU(720.0, 430.0, 470, 0.75),
        HAPPY_MIAU(850.0, 520.0, 520, 0.95),
        QUESTION_MIAU(560.0, 760.0, 410, 0.72),
        SHORT_MIAU(780.0, 560.0, 300, 0.80),
        TRILL(980.0, 690.0, 360, 1.0),
        // 2.4.0: warmer greeting trill unlocked at bond level 4 (Bliska więź).
        BOND_TRILL(880.0, 620.0, 620, 1.0),
        PURR(96.0, 92.0, 540, 0.45, true)
    }

    private val worker = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "CyberCat-Voice").apply { isDaemon = true }
    }
    private val playing = AtomicBoolean(false)
    @Volatile private var lastSoundAt = 0L
    @Volatile private var lastManualAt = 0L
    @Volatile private var nextAmbientAt = 0L

    fun catName(context: Context): String =
        prefs(context).getString("cat_name", DEFAULT_NAME).orEmpty().ifBlank { DEFAULT_NAME }

    fun setCatName(context: Context, value: String): String {
        val safe = value
            .filter { it.isLetterOrDigit() || it == ' ' || it == '-' }
            .trim()
            .replace(Regex("\\s+"), " ")
            .take(16)
            .ifBlank { DEFAULT_NAME }
        prefs(context).edit().putString("cat_name", safe).apply()
        return safe
    }

    fun isMuted(context: Context): Boolean =
        prefs(context).getBoolean("muted", false)

    fun setMuted(context: Context, muted: Boolean) {
        prefs(context).edit().putBoolean("muted", muted).apply()
    }

    fun reactToAction(context: Context, action: String) {
        if (isMuted(context) || action == "sleep") return
        val now = SystemClock.uptimeMillis()
        if (now - lastManualAt < 1_600L) return
        lastManualAt = now
        val cue = when (action) {
            "feed" -> Cue.HAPPY_MIAU
            "pet", "cheek", "back", "quiet", "rest" -> Cue.PURR
            "greet", "praise" ->
                if (CatBondMemory.levelNumber(context) >= 4) Cue.BOND_TRILL
                else Cue.SHORT_MIAU
            "play", "tickle", "chase", "hide_seek" -> Cue.TRILL
            "ear", "boop", "sniff" -> Cue.QUESTION_MIAU
            "tail", "belly" -> Cue.SOFT_MIAU
            else -> null
        }
        if (cue != null) playCue(context.applicationContext, cue)
    }

    /** Called by the overlay frame loop; internal cooldowns keep vocalizations sparse. */
    fun maybeVocalize(
        context: Context,
        mood: CatMood,
        behavior: CatBehavior,
        sleeping: Boolean,
        hunger: Int,
        energy: Int,
        now: Long = SystemClock.uptimeMillis()
    ) {
        if (nextAmbientAt == 0L) {
            nextAmbientAt = now + Random.nextLong(55_000L, 95_000L)
            return
        }
        if (now < nextAmbientAt) return
        nextAmbientAt = now + Random.nextLong(75_000L, 145_000L)
        if (sleeping || isMuted(context) || now - lastSoundAt < 28_000L) return

        val cue = when {
            hunger >= 76 -> Cue.SOFT_MIAU
            energy <= 20 -> Cue.PURR
            behavior == CatBehavior.PLAY || behavior == CatBehavior.CHASE ||
                mood == CatMood.EXCITED || mood == CatMood.JOY -> Cue.TRILL
            mood == CatMood.CURIOUS || mood == CatMood.SURPRISED ||
                mood == CatMood.AMAZED -> Cue.QUESTION_MIAU
            mood == CatMood.LOVE || mood == CatMood.CALM -> Cue.PURR
            else -> null
        }
        if (cue != null && Random.nextInt(100) < 58) {
            playCue(context.applicationContext, cue)
        }
    }

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun playCue(context: Context, cue: Cue) {
        if (isMuted(context) || !playing.compareAndSet(false, true)) return
        worker.execute {
            var track: AudioTrack? = null
            try {
                if (isMuted(context)) return@execute
                val pcm = synthesize(cue)
                val attributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                val format = AudioFormat.Builder()
                    .setSampleRate(SAMPLE_RATE)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
                track = AudioTrack.Builder()
                    .setAudioAttributes(attributes)
                    .setAudioFormat(format)
                    .setBufferSizeInBytes(pcm.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                val written = track.write(pcm, 0, pcm.size)
                if (written > 0) {
                    track.setVolume(0.58f)
                    track.play()
                    lastSoundAt = SystemClock.uptimeMillis()
                    Thread.sleep(cue.durationMs.toLong() + 70L)
                }
            } catch (_: Exception) {
                // Audio output is optional; the pet's interaction remains available without it.
            } finally {
                try { track?.stop() } catch (_: Exception) { }
                try { track?.release() } catch (_: Exception) { }
                playing.set(false)
            }
        }
    }

    private fun synthesize(cue: Cue): ShortArray {
        val count = SAMPLE_RATE * cue.durationMs / 1_000
        val result = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count.toDouble()
            val envelope = (t / 0.075).coerceIn(0.0, 1.0) *
                ((1.0 - t) / 0.22).coerceIn(0.0, 1.0)
            val frequency = if (cue.purr) {
                cue.startHz + 5.0 * sin(2.0 * PI * 23.0 * t)
            } else {
                val arch = sin(PI * t)
                cue.startHz + (cue.endHz - cue.startHz) * t + 105.0 * arch
            }
            phase += 2.0 * PI * frequency / SAMPLE_RATE
            val vibrato = 1.0 + 0.012 * sin(2.0 * PI * 5.2 * t)
            val harmonic = sin(phase) +
                cue.brightness * 0.30 * sin(2.0 * phase) +
                cue.brightness * 0.12 * sin(3.0 * phase) +
                cue.brightness * 0.045 * sin(4.0 * phase)
            val pulse = if (cue.purr) 0.66 + 0.34 * sin(2.0 * PI * 23.0 * t) else 1.0
            val sample = (harmonic * envelope * pulse * vibrato * 0.30)
                .coerceIn(-0.88, 0.88)
            result[i] = (sample * Short.MAX_VALUE).toInt().toShort()
        }
        return result
    }
}
