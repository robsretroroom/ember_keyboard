package app.hearth.ember.firelight

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import java.io.File
import java.io.RandomAccessFile
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.sin

// Firelight kit: the sounds. Not a drawing part. Same file in all four apps and checked like the kit, see FireSpec.kt;
// the rules are in docs/FIRELIGHT.md, "Sounds". The listening page is the artifact "Firelight sounds":
// https://claude.ai/artifact/TrjTxRMD94F94g3YR1mUu2 (opens for its owner).
//
// One voice for everything: a soft, dark marimba in D major, in a small, close room. The sounds differ only in pitch,
// direction, how many notes and how long: up for forward, open and on; down for back, close and off; single quick taps
// for moving. They are made here in code when the app starts, so no app ships audio files, and they play through the
// interface-sound volume (USAGE_ASSISTANCE_SONIFICATION): silent mode and the volume keys apply as for any other app.
//
// The kit only makes and plays the sounds. Each app decides when to play which one and whether sounds are on, as today.

/** Every Firelight sound. Several actions share one sound, as on a console; see docs/FIRELIGHT.md, "Sounds". */
enum class FireSound(val file: String) {
    /** Focus moves; also each step of a slider. */
    Move("move"),
    /** Focus can't go further: the same tap, lower. */
    Edge("edge"),
    /** L1/R1, switching tabs or pages: two quick notes. */
    Tab("tab"),
    /** Open, confirm, A; also a new favourite: up. */
    Select("select"),
    /** Back, cancel, B; also removing something: down. */
    Back("back"),
    /** A switch turns on: one step up. */
    ToggleOn("toggle_on"),
    /** A switch turns off: one step down. */
    ToggleOff("toggle_off"),
    /** A menu, the quick menu or a dialog opens: three up. */
    Open("open"),
    /** It closes again: three down. */
    Close("close"),
    /** A message or notification; also something finished. */
    Notify("notify"),
    /** Not possible, or it didn't work: the same low note twice. */
    Error("error"),
    /** A game starts; also the fire opening in every splash. */
    Launch("launch"),
    /** Power off: falling slowly to the lowest note. */
    Power("power"),
    /** Ember: a key typed. */
    Key("key"),
    /** Ember: delete. */
    KeyDelete("key_delete"),
    /** Ember: space. */
    KeySpace("key_space"),
    /** Ember: enter. */
    KeyEnter("key_enter"),
}

/** One note of a sound: start in ms, pitch in Hz, length in ms, loudness, how fast it fades. */
private class FireNote(val at: Int, val hz: Double, val ms: Int, val gain: Double, val decay: Double)

/** The notes of every sound and its loudness. */
private object FireScore {
    const val A3 = 220.0; const val D4 = 293.66; const val Fs4 = 369.99; const val A4 = 440.0
    const val B4 = 493.88; const val D5 = 587.33; const val Fs5 = 739.99

    private fun n(at: Int, hz: Double, ms: Int, gain: Double, decay: Double) = FireNote(at, hz, ms, gain, decay)

    fun of(s: FireSound): Pair<List<FireNote>, Double> = when (s) {
        FireSound.Move -> listOf(n(0, A4, 130, 1.0, 14.0)) to 0.16
        FireSound.Edge -> listOf(n(0, D4, 140, 1.0, 14.0)) to 0.17
        FireSound.Key -> listOf(n(0, A4, 80, 1.0, 22.0)) to 0.11
        FireSound.Tab -> listOf(n(0, Fs4, 110, 1.0, 16.0), n(55, A4, 140, 1.0, 14.0)) to 0.18
        FireSound.Select -> listOf(n(0, A4, 200, 1.0, 10.0), n(80, D5, 420, 1.0, 8.0)) to 0.32
        FireSound.Back -> listOf(n(0, D5, 200, 0.9, 10.0), n(80, A4, 420, 1.0, 8.0)) to 0.28
        FireSound.ToggleOn -> listOf(n(0, Fs4, 160, 1.0, 12.0), n(70, A4, 300, 1.0, 10.0)) to 0.24
        FireSound.ToggleOff -> listOf(n(0, A4, 160, 1.0, 12.0), n(70, Fs4, 300, 1.0, 10.0)) to 0.22
        FireSound.Open -> listOf(n(0, Fs4, 180, 1.0, 10.0), n(70, A4, 180, 1.0, 10.0), n(140, D5, 450, 1.0, 7.0)) to 0.28
        FireSound.Close -> listOf(n(0, D5, 180, 0.9, 10.0), n(70, A4, 180, 1.0, 10.0), n(140, Fs4, 450, 1.0, 7.0)) to 0.25
        FireSound.Notify -> listOf(n(0, D5, 700, 1.0, 4.5), n(160, Fs5, 800, 0.55, 4.5)) to 0.26
        FireSound.Error -> listOf(n(0, A3, 180, 1.0, 12.0), n(160, A3, 260, 1.0, 10.0)) to 0.26
        FireSound.Launch -> listOf(
            n(0, D4, 500, 1.0, 5.0), n(110, Fs4, 500, 1.0, 5.0), n(220, A4, 600, 1.0, 4.0),
            n(330, D5, 1600, 1.0, 2.2), n(330, A4, 1600, 0.5, 2.2), n(330, Fs4, 1600, 0.4, 2.2),
        ) to 0.36
        FireSound.Power -> listOf(n(0, D5, 500, 0.9, 5.0), n(140, A4, 500, 1.0, 5.0), n(280, Fs4, 600, 1.0, 4.0), n(420, D4, 1700, 1.0, 2.0)) to 0.30
        FireSound.KeyDelete -> listOf(n(0, Fs4, 70, 1.0, 24.0)) to 0.10
        FireSound.KeySpace -> listOf(n(0, D4, 110, 1.0, 18.0)) to 0.12
        FireSound.KeyEnter -> listOf(n(0, A4, 90, 1.0, 18.0), n(45, D5, 160, 1.0, 14.0)) to 0.15
    }
}

/** The sounds of a splash: when, in ms from its start, which sound plays. The same for every app. */
object FireSplashSounds {
    /** The 5.2 second splash after the setup: three soft taps while the logo is built, launch as the fire opens. */
    val FULL: List<Pair<Int, FireSound>> = listOf(500 to FireSound.Move, 900 to FireSound.Move, 1300 to FireSound.Move, 1600 to FireSound.Launch)
    /** The beats the logo lands on, in ms: each tap of [FULL]. */
    val BEATS: List<Int> = listOf(500, 900, 1300)
    /** When the fire opens, in ms. */
    const val FIRE_MS = 1600
    /** A short splash each time an app opens (Cauldron's, 1.15 s): one select as the logo settles. */
    val SHORT: List<Pair<Int, FireSound>> = listOf(450 to FireSound.Select)
}

/**
 * Makes and plays the Firelight sounds. Call [init] once when the app starts (it makes the sounds on a background thread),
 * then [play]. With [enabled] false nothing plays.
 */
object FireSounds {
    /** Raise when a sound changes, so the files made by an older version are made again. */
    const val VERSION = 1
    private const val RATE = 44100

    @Volatile var enabled = true
    @Volatile private var pool: SoundPool? = null
    private val ids = ConcurrentHashMap<FireSound, Int>()
    private val last = ConcurrentHashMap<FireSound, Long>()

    fun init(context: Context) {
        if (pool != null) return
        val sp = SoundPool.Builder()
            .setMaxStreams(4)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
            )
            .build()
        pool = sp
        val dir = File(context.cacheDir, "firelight-sounds-$VERSION")
        Thread {
            runCatching {
                dir.mkdirs()
                for (s in FireSound.entries) {
                    val f = File(dir, "${s.file}.wav")
                    if (!f.exists() || f.length() < 64) {
                        val tmp = File(dir, "${s.file}.tmp")
                        writeWav(tmp, render(s))
                        tmp.renameTo(f)
                    }
                    ids[s] = sp.load(f.path, 1)
                }
            }
        }.apply { name = "FireSounds"; isDaemon = true }.start()
    }

    /** Plays [sound]. The same sound again within [minGapMs] is skipped, so holding a direction doesn't pile taps up. */
    fun play(sound: FireSound, minGapMs: Long = defaultGap(sound)) {
        if (!enabled) return
        val now = System.currentTimeMillis()
        if (now - (last[sound] ?: 0L) < minGapMs) return
        last[sound] = now
        val id = ids[sound] ?: return
        pool?.play(id, 1f, 1f, 1, 0, 1f)
    }

    private fun defaultGap(s: FireSound): Long = when (s) {
        FireSound.Move, FireSound.Edge, FireSound.Key, FireSound.KeyDelete, FireSound.KeySpace -> 40
        else -> 70
    }

    /** The samples of [sound], from -1 to 1, mono at 44.1 kHz. */
    fun render(sound: FireSound): FloatArray {
        val (notes, level) = FireScore.of(sound)
        val len = notes.maxOf { it.at + it.ms } * RATE / 1000 + 10
        var y = DoubleArray(len)
        for (n in notes) {
            val x = note(n)
            val s = n.at * RATE / 1000
            for (i in x.indices) if (s + i < y.size) y[s + i] += x[i]
        }
        y = room(y)
        var peak = 0.0
        for (v in y) peak = max(peak, abs(v))
        if (peak > 0) for (i in y.indices) y[i] = y[i] / peak * level
        // cut the silent tail, with a short fade
        var end = y.size - 1
        while (end > 0 && abs(y[end]) <= 0.001) end--
        end = (end + RATE / 100).coerceAtMost(y.size)
        val out = FloatArray(end) { y[it].toFloat() }
        val k = (0.012 * RATE).toInt().coerceAtMost(out.size)
        for (i in 0 until k) out[out.size - k + i] *= 1f - i.toFloat() / k
        return out
    }

    /** One note of the voice: the tone, a quiet high partial that fades fast, a warm low layer; a soft mallet; dark on top. */
    private fun note(n: FireNote): DoubleArray {
        val len = n.ms * RATE / 1000
        val x = DoubleArray(len)
        val att = (0.006 * RATE).toInt()
        val fade = (0.012 * RATE).toInt()
        for (i in 0 until len) {
            val t = i.toDouble() / RATE
            var v = sin(2 * PI * n.hz * t) +
                0.18 * sin(2 * PI * n.hz * 3.93 * t) * exp(-t * n.decay * 4) +
                0.12 * sin(2 * PI * n.hz * 0.5 * t) * exp(-t * n.decay * 1.2)
            var e = exp(-t * n.decay)
            if (i < att) { val q = sin(i.toDouble() / att * PI / 2); e *= q * q }
            if (i >= len - fade) e *= (len - i).toDouble() / fade
            v *= e
            x[i] = v
        }
        lowPass(x, 1700.0)
        lowPass(x, 2400.0)
        for (i in x.indices) x[i] *= n.gain
        return x
    }

    /** The small, close room every sound shares: three soft early reflections and 0.2 s of tail. */
    private fun room(dry: DoubleArray): DoubleArray {
        val z = dry.copyOf(dry.size + RATE / 5)
        for ((d, g) in listOf(0.023 to 0.12, 0.041 to 0.08, 0.067 to 0.05)) {
            val k = (d * RATE).toInt()
            val echo = z.copyOfRange(0, z.size - k)
            lowPass(echo, 1400.0)
            for (i in echo.indices) z[i + k] += echo[i] * g
        }
        return z
    }

    private fun lowPass(x: DoubleArray, hz: Double) {
        val a = exp(-2 * PI * hz / RATE)
        var s = 0.0
        for (i in x.indices) { s = (1 - a) * x[i] + a * s; x[i] = s }
    }

    private fun writeWav(f: File, samples: FloatArray) {
        val pcm = ByteArray(samples.size * 2)
        for (i in samples.indices) {
            val v = (samples[i] * 32767).toInt().coerceIn(-32768, 32767)
            pcm[2 * i] = (v and 0xFF).toByte(); pcm[2 * i + 1] = ((v shr 8) and 0xFF).toByte()
        }
        fun le(x: Int) = byteArrayOf(x.toByte(), (x shr 8).toByte(), (x shr 16).toByte(), (x shr 24).toByte())
        RandomAccessFile(f, "rw").use { w ->
            w.setLength(0)
            w.writeBytes("RIFF"); w.write(le(36 + pcm.size)); w.writeBytes("WAVEfmt "); w.write(le(16))
            w.write(byteArrayOf(1, 0, 1, 0)); w.write(le(RATE)); w.write(le(RATE * 2)); w.write(byteArrayOf(2, 0, 16, 0))
            w.writeBytes("data"); w.write(le(pcm.size)); w.write(pcm)
        }
    }
}
