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

// Firelight kit: the sounds. Not a drawing part. Same file in all five apps and checked like the kit, see FireSpec.kt;
// the rules are in docs/FIRELIGHT.md, "Sounds". The listening page is the artifact "Firelight sounds":
// https://claude.ai/artifact/TrjTxRMD94F94g3YR1mUu2 (opens for its owner).
//
// The menu sounds are small, dark snaps, pops and ticks, in the spirit of a console's menu: the ones you hear all the time
// are the shortest, and starting something and power off are A's and B's sound with one short note behind them. All of them
// are equally loud (see "How loud" below). Up for forward (A), down for back (B). Each app's
// splash, Cauldron's handover and Ember's keys keep their own voice: a soft, dark marimba in D major. Everything shares one
// small, close room. They are made here in code when the app starts, so no app ships audio files, and they play through the
// media volume (USAGE_GAME), so the volume keys change them, as on a console; many handhelds have no separate volume for
// system sounds. Silent mode doesn't mute them: the app's own sounds setting does.
//
// The kit only makes and plays the sounds. Each app decides when to play which one and whether sounds are on, as today.

/**
 * Every Firelight sound. Nine menu sounds; several actions share one, as on a console. See docs/FIRELIGHT.md, "Sounds".
 * [ToggleOn], [ToggleOff], [Open], [Close] and [Error] are kept so existing calls still work: they play the same as
 * [Select], [Back] and [Notify].
 */
enum class FireSound(val file: String) {
    /** Focus moves, in lists, grids, menus and sliders: the smallest tick. */
    Move("move"),
    /** Focus can't go further: a soft double bump, just high enough for small speakers. */
    Edge("edge"),
    /** L1/R1, switching tabs, pages or systems: two quick ticks, the second higher. */
    Tab("tab"),
    /** A: open, confirm, switch on or off, open a menu or dialog. A rounded pop upwards. */
    Select("select"),
    /** B: back, cancel, close; also removing something. The same pop, downwards. */
    Back("back"),
    /** A game becomes a favourite: a pop, then two small glints. Removing it plays [Back]. */
    Favorite("favorite"),
    /** Plays the same as [Select]. */
    ToggleOn("toggle_on"),
    /** Plays the same as [Back]. */
    ToggleOff("toggle_off"),
    /** Plays the same as [Select]. */
    Open("open"),
    /** Plays the same as [Back]. */
    Close("close"),
    /** The app's own message, something finished, or something that didn't work: a soft two-tone chime. */
    Notify("notify"),
    /** Plays the same as [Notify]. */
    Error("error"),
    /** A game or app starts: A's pop with one short note behind it. Also Hearth's part of the handover. */
    Launch("launch"),
    /** Power off or reboot: B's pop with one short, low note behind it. */
    Power("power"),
    /** Ember: a key typed. */
    Key("key"),
    /** Ember: delete. */
    KeyDelete("key_delete"),
    /** Ember: space. */
    KeySpace("key_space"),
    /** Ember: enter. */
    KeyEnter("key_enter"),

    // Each app's splash and Cauldron's part of the handover: one sound each, played when the animation starts, its notes
    // timed to the picture. Same voice and key as the rest, each with the app's own character.
    /** Hearth's splash after the setup: five low, even taps as the stones are set, a deep warm chord as the flame lights. */
    SplashHearth("splash_hearth"),
    /** Wildfire's splash: an open fifth for each of the two pines and for the spark between them, a wide sweep up as the fire opens, three embers drifting away. */
    SplashWildfire("splash_wildfire"),
    /** Cauldron's splash after the setup: bubbles that pop with a little lift, a bubbling run into a bright chord at the flare. */
    SplashCauldron("splash_cauldron"),
    /** Cauldron's short splash each time it opens: two bubbles. */
    OpenCauldron("open_cauldron"),
    /** The handover: Cauldron answers Hearth's launch with three soft bubbles, the first as its pot lands (0.95 s). Play it when the animation starts. */
    AnswerCauldron("answer_cauldron"),
}

/**
 * One note of a sound: start in ms, pitch in Hz, length in ms, loudness, how fast it fades. [rise] above 1 makes it
 * Cauldron's bubble: the same note, its pitch lifting by that much as it pops.
 */
private class FireNote(val at: Int, val hz: Double, val ms: Int, val gain: Double, val decay: Double, val rise: Double = 1.0)

/*
 * How loud. Every sound is about equally loud to the ear on a handheld's small speakers, not equally high: a tiny tick needs a much
 * higher peak than a note that rings. The number behind each sound is its peak, measured so that all of them come out the same, and
 * never above 0.85: a sound that would need more stays a little softer, because pushing it further only makes it rough. A new or
 * changed sound has to be measured again.
 */

/** The notes and loudness of the marimba sounds: the splashes, Cauldron's handover and Ember's keys. */
private object FireScore {
    const val D3 = 146.83; const val A3 = 220.0; const val B3 = 246.94; const val D4 = 293.66; const val E4 = 329.63
    const val Fs4 = 369.99; const val A4 = 440.0; const val B4 = 493.88; const val D5 = 587.33; const val E5 = 659.26
    const val Fs5 = 739.99; const val A5 = 880.0; const val B5 = 987.77; const val D6 = 1174.66

    private fun n(at: Int, hz: Double, ms: Int, gain: Double, decay: Double) = FireNote(at, hz, ms, gain, decay)
    private fun bubble(at: Int, hz: Double, ms: Int, gain: Double, decay: Double, rise: Double = 1.19) = FireNote(at, hz, ms, gain, decay, rise)
    /** A splash's time in percent of FireSplashSpec.TOTAL_MS (52 ms per percent), as the apps' splash code counts it. */
    private fun pc(p: Double) = (p * FireSplashSpec.TOTAL_MS / 100).toInt()

    /** When a sound fades out by itself at the end, in ms from its start, or null. */
    fun fadeOut(s: FireSound): Pair<Int, Int>? = when (s) {
        FireSound.SplashHearth, FireSound.SplashWildfire -> 4400 to 5200
        FireSound.SplashCauldron -> 4600 to 5200
        else -> null
    }

    fun of(s: FireSound): Pair<List<FireNote>, Double> = when (s) {
        FireSound.Key -> listOf(n(0, A4, 80, 1.0, 22.0)) to 0.62
        FireSound.KeyDelete -> listOf(n(0, Fs4, 70, 1.0, 24.0)) to 0.85
        FireSound.KeySpace -> listOf(n(0, D4, 110, 1.0, 18.0)) to 0.85
        FireSound.KeyEnter -> listOf(n(0, A4, 90, 1.0, 18.0), n(45, D5, 160, 1.0, 14.0)) to 0.44
        FireSound.SplashHearth -> (
            listOf(A3, B3, D4, E4, Fs4).mapIndexed { k, f -> n(pc((4 + 7 * k) * 0.8 + 1), f, 170, 0.55 + 0.08 * k, 12.0) } +
                listOf(D3 to 0.9, A3 to 0.8, D4 to 0.7, Fs4 to 0.45).map { (f, g) -> n(pc(29.0), f, 2600, g * 0.9, 1.6) } +
                n(pc(29.0) + 180, A4, 2400, 0.35 * 0.9, 1.7)
            ) to 0.85
        FireSound.SplashWildfire -> (
            listOf(11.0 to (D4 to A4), 19.0 to (A3 to E4), 27.0 to (A4 to E5)).flatMap { (p, fifth) ->
                listOf(n(pc(p), fifth.first, 260, 0.6, 9.0), n(pc(p), fifth.second, 260, 0.6, 9.0))
            } +
                listOf(D4, A4, E5, Fs5, A5).mapIndexed { i, f -> if (i >= 3) n(pc(30.0) + i * 70, f, 1800, 0.55, 2.2) else n(pc(30.0) + i * 70, f, 600, 0.55, 5.0) } +
                listOf(n(pc(52.0), A5, 500, 0.22, 6.0), n(pc(55.0), B5, 500, 0.17, 6.0), n(pc(58.0), D6, 500, 0.13, 6.0))
            ) to 0.31
        FireSound.SplashCauldron -> (
            listOf(1240 to A4, 1540 to D5, 1840 to B4).map { (t, f) -> bubble(t, f, 170, 0.7, 15.0) } +
                listOf(D4, Fs4, A4, D5).mapIndexed { i, f -> bubble(1600 + i * 55, f, 240, 0.6, 11.0, 1.12) } +
                listOf(D4 to 0.8, A4 to 0.6, Fs5 to 0.35).map { (f, g) -> n(1830, f, 1600, g * 0.75, 2.4) } +
                listOf(bubble(3490, Fs5, 120, 0.22, 20.0), bubble(4290, D5, 120, 0.22, 20.0))
            ) to 0.54
        FireSound.OpenCauldron -> listOf(bubble(710, A4, 170, 0.7, 15.0), bubble(860, D5, 220, 0.75, 13.0)) to 0.30
        FireSound.AnswerCauldron -> listOf(950 to A4, 1150 to D5, 1350 to B4).map { (t, f) -> bubble(t, f, 160, 1.0, 16.0) } to 0.33
        else -> error("$s is a menu sound, made by FireSnaps")
    }
}

/**
 * Makes and plays the Firelight sounds. Call [init] once when the app starts (it makes the sounds on a background thread),
 * then [play]. With [enabled] false nothing plays.
 */
object FireSounds {
    /** Raise when a sound changes, so the files made by an older version are made again. */
    const val VERSION = 5
    private const val RATE = 44100

    @Volatile var enabled = true

    /**
     * How loud the sounds are, from 0 to 1, on top of the media volume the volume keys set. The app's "Sound volume"
     * setting; [DEFAULT_VOLUME] at first. Menu sounds sit quieter than the games, as on a console.
     */
    @Volatile var volume = DEFAULT_VOLUME
    const val DEFAULT_VOLUME = 0.6f
    @Volatile private var pool: SoundPool? = null
    private val ids = ConcurrentHashMap<FireSound, Int>()
    private val last = ConcurrentHashMap<FireSound, Long>()
    private val streams = ConcurrentHashMap<FireSound, Int>()

    /** Sounds that go with a picture and may be asked for before they are loaded, when the app has only just started. */
    private val waiting = ConcurrentHashMap<FireSound, Long>()
    private fun waits(s: FireSound) = when (s) {
        FireSound.SplashHearth, FireSound.SplashWildfire, FireSound.SplashCauldron, FireSound.OpenCauldron, FireSound.AnswerCauldron -> true
        else -> false
    }

    /** Call once when the app starts. [first] is loaded before the others: the sound a start needs at once, for Cauldron [FireSound.AnswerCauldron] when Hearth starts a game. */
    fun init(context: Context, first: FireSound? = null) {
        if (pool != null) return
        val sp = SoundPool.Builder()
            .setMaxStreams(5)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
            )
            .build()
        pool = sp
        sp.setOnLoadCompleteListener { _, id, status ->
            val s = synchronized(ids) { ids.entries.find { it.value == id }?.key } ?: return@setOnLoadCompleteListener
            val asked = waiting.remove(s) ?: return@setOnLoadCompleteListener
            // later than this it would no longer fit its picture
            if (status == 0 && System.currentTimeMillis() - asked < 400) start(s)
        }
        val dir = File(context.cacheDir, "firelight-sounds-$VERSION")
        Thread {
            runCatching {
                dir.mkdirs()
                for (s in listOfNotNull(first) + (FireSound.entries - setOfNotNull(first))) {
                    val f = File(dir, "${s.file}.wav")
                    if (!f.exists() || f.length() < 64) {
                        val tmp = File(dir, "${s.file}.tmp")
                        writeWav(tmp, render(s))
                        tmp.renameTo(f)
                    }
                    synchronized(ids) { ids[s] = sp.load(f.path, 1) }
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
        if (waits(sound)) waiting[sound] = now
        if (start(sound)) waiting.remove(sound)
    }

    /** False when it isn't loaded yet. */
    private fun start(sound: FireSound): Boolean {
        val v = volume.coerceIn(0f, 1f)
        if (!enabled || v <= 0f) return true
        val id = ids[sound] ?: return false
        val stream = pool?.play(id, v, v, 1, 0, 1f) ?: 0
        if (stream != 0) streams[sound] = stream
        return stream != 0
    }

    /** Stops [sound] if it is still playing, for example a splash's sound when the splash is skipped. */
    fun stop(sound: FireSound) {
        waiting.remove(sound)
        val stream = streams.remove(sound) ?: return
        pool?.stop(stream)
    }

    /** Stops every sound that is still playing. */
    fun stopAll() {
        waiting.clear()
        for (s in streams.keys.toList()) stop(s)
    }

    private fun defaultGap(s: FireSound): Long = when (s) {
        FireSound.Move, FireSound.Edge, FireSound.Key, FireSound.KeyDelete, FireSound.KeySpace -> 40
        FireSound.SplashHearth, FireSound.SplashWildfire, FireSound.SplashCauldron, FireSound.OpenCauldron, FireSound.AnswerCauldron -> 0
        else -> 70
    }

    /** The samples of [sound], from -1 to 1, mono at 44.1 kHz. */
    fun render(sound: FireSound): FloatArray {
        FireSnaps.render(sound)?.let { return it }
        val (notes, level) = FireScore.of(sound)
        val len = notes.maxOf { it.at + it.ms } * RATE / 1000 + 10
        var y = DoubleArray(len)
        for (n in notes) {
            val x = note(n)
            val s = n.at * RATE / 1000
            for (i in x.indices) if (s + i < y.size) y[s + i] += x[i]
        }
        y = room(y)
        FireScore.fadeOut(sound)?.let { (from, to) ->
            val a = from * RATE / 1000
            val b = to * RATE / 1000
            for (i in a until y.size) y[i] *= if (i >= b) 0.0 else Math.pow((b - i).toDouble() / (b - a), 1.5)
        }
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

    /**
     * One note of the voice: the tone, a quiet high partial that fades fast, a warm low layer; a soft mallet; dark on top.
     * A bubble ([FireNote.rise] above 1) has a slightly quicker mallet and lifts its pitch as it pops.
     */
    private fun note(n: FireNote): DoubleArray {
        val len = n.ms * RATE / 1000
        val x = DoubleArray(len)
        val bubble = n.rise != 1.0
        val att = ((if (bubble) 0.004 else 0.006) * RATE).toInt()
        val fade = (0.012 * RATE).toInt()
        var ph = 0.0
        for (i in 0 until len) {
            val t = i.toDouble() / RATE
            val hz = if (bubble) n.hz * (1 + (n.rise - 1) * (1 - exp(-t * 45))) else n.hz
            ph += 2 * PI * hz / RATE
            val p = if (bubble) ph else 2 * PI * n.hz * t
            var v = sin(p) +
                0.18 * sin(p * 3.93) * exp(-t * n.decay * 4) +
                0.12 * sin(p * 0.5) * exp(-t * n.decay * 1.2)
            var e = exp(-t * n.decay)
            if (i < att) { val q = sin(i.toDouble() / att * PI / 2); e *= q * q }
            if (i >= len - fade) e *= (len - i).toDouble() / fade
            v *= e
            x[i] = v
        }
        lowPass(x, if (bubble) 3610.0 else 3230.0)
        lowPass(x, if (bubble) 4940.0 else 4560.0)
        for (i in x.indices) x[i] *= n.gain
        return x
    }

    /** The small, close room every sound shares: three soft early reflections and 0.2 s of tail. */
    private fun room(dry: DoubleArray): DoubleArray {
        val z = dry.copyOf(dry.size + RATE / 5)
        for ((d, g) in listOf(0.023 to 0.072, 0.041 to 0.048, 0.067 to 0.03)) {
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

/**
 * The nine menu sounds: small, dark snaps, pops and ticks instead of notes. Made from three parts: a tick (a fingertip on a
 * wooden button), a pop (a sine whose pitch glides quickly, like the soft snap of a lid) and a chime (a round, dark tone
 * that rings). The listening page is the artifact "Firelight sounds: the smaller set", voice F:
 * https://claude.ai/artifact/3JKvognY7ACNNQuhrCXgTo (opens for its owner).
 */
private object FireSnaps {
    private const val R = 44100
    private const val D4 = 293.66
    private const val Fs4 = 369.99; private const val A4 = 440.0; private const val D5 = 587.33; private const val Fs5 = 739.99

    /** The samples of a menu sound, or null for the marimba sounds. */
    fun render(s: FireSound): FloatArray? = when (s) {
        FireSound.Move -> finish(dark(tick(500.0, 26), 2850.0), 0.85)
        FireSound.Edge -> finish(dark(mix(0 to pop(520.0, 390.0, 90, 45.0, 0.012, 0.35), 60 to scaled(pop(440.0, 330.0, 85, 50.0, 0.012, 0.35), 0.7)), 3040.0), 0.85)
        FireSound.Select, FireSound.ToggleOn, FireSound.Open ->
            finish(dark(mix(0 to pop(330.0, 660.0, 110, 32.0), 0 to scaled(tick(900.0, 18), 0.25))), 0.60)
        FireSound.Back, FireSound.ToggleOff, FireSound.Close ->
            finish(dark(mix(0 to pop(620.0, 330.0, 110, 32.0), 0 to scaled(tick(700.0, 18), 0.2))), 0.84)
        FireSound.Tab -> finish(dark(mix(0 to tick(440.0, 30), 45 to scaled(tick(580.0, 34), 0.9)), 3040.0), 0.69)
        FireSound.Favorite -> finish(dark(mix(0 to pop(400.0, 800.0, 100, 32.0), 70 to scaled(chime(D5, 380, 9.0), 0.45), 140 to scaled(chime(Fs5, 500, 8.0), 0.35))), 0.36)
        FireSound.Notify, FireSound.Error -> finish(dark(mix(0 to chime(A4, 700, 5.0), 130 to scaled(chime(D5, 900, 4.5), 0.75)), 3800.0), 0.31)
        FireSound.Launch -> finish(dark(mix(0 to pop(330.0, 660.0, 110, 32.0), 0 to scaled(tick(900.0, 18), 0.25), 60 to scaled(chime(D5, 420, 9.0), 0.5))), 0.49)
        FireSound.Power -> finish(dark(mix(0 to pop(620.0, 330.0, 110, 32.0), 0 to scaled(tick(700.0, 18), 0.2), 60 to scaled(chime(D4, 420, 9.0), 0.6))), 0.77)
        else -> null
    }

    /** A soft start over [att] seconds, then fading by [dec] per second. */
    private fun env(n: Int, att: Double, dec: Double): DoubleArray {
        val k = max(1, (att * R).toInt())
        return DoubleArray(n) { i ->
            var e = exp(-i.toDouble() / R * dec)
            if (i < k) { val q = sin((if (k > 1) i.toDouble() / (k - 1) else 0.0) * PI / 2); e *= q * q }
            e
        }
    }

    /** The smallest sound: a short pitched click, a fingertip on a wooden button. */
    private fun tick(f: Double, ms: Int, dec: Double = 120.0): DoubleArray {
        val n = R * ms / 1000
        val e = env(n, 0.0008, dec)
        var ph = 0.0
        return DoubleArray(n) { i ->
            val t = i.toDouble() / R
            ph += 2 * PI * f * (1 + 0.5 * exp(-t * 900)) / R
            (sin(ph) + 0.3 * sin(1.5 * ph) * exp(-t * 400)) * e[i]
        }
    }

    /** A rounded pop: a sine whose pitch glides quickly from [f0] to [f1], like the soft snap of a lid. */
    private fun pop(f0: Double, f1: Double, ms: Int, dec: Double = 40.0, sweep: Double = 0.022, body: Double = 0.0): DoubleArray {
        val n = R * ms / 1000
        val e = env(n, 0.0015, dec)
        var ph = 0.0
        return DoubleArray(n) { i ->
            val t = i.toDouble() / R
            ph += 2 * PI * (f1 + (f0 - f1) * exp(-t / sweep * 3)) / R
            (sin(ph) + 0.15 * sin(2 * ph) * exp(-t * dec * 2) + body * sin(0.5 * ph)) * e[i]
        }
    }

    /** A round, dark tone that rings. */
    private fun chime(f: Double, ms: Int, dec: Double): DoubleArray {
        val n = R * ms / 1000
        val e = env(n, 0.004, dec)
        return DoubleArray(n) { i ->
            val t = i.toDouble() / R
            (sin(2 * PI * f * t) + 0.25 * sin(2 * PI * 2 * f * t) * exp(-t * dec * 3) + 0.08 * sin(2 * PI * 3.01 * f * t) * exp(-t * dec * 5)) * e[i]
        }
    }

    private fun scaled(x: DoubleArray, g: Double) = DoubleArray(x.size) { x[it] * g }

    /** The parts laid over each other, each at its start in ms. */
    private fun mix(vararg parts: Pair<Int, DoubleArray>): DoubleArray {
        val y = DoubleArray(parts.maxOf { it.first * R / 1000 + it.second.size } + 10)
        for ((at, p) in parts) { val s = at * R / 1000; for (i in p.indices) y[s + i] += p[i] }
        return y
    }

    /** A little dark on top: two soft low-passes. */
    private fun dark(x: DoubleArray, hz: Double = 4180.0): DoubleArray { lowPass(x, hz); lowPass(x, hz * 1.3); return x }

    private fun lowPass(x: DoubleArray, hz: Double) {
        val a = exp(-2 * PI * hz / R)
        var s = 0.0
        for (i in x.indices) { s = (1 - a) * x[i] + a * s; x[i] = s }
    }

    /** The shared small room, then loudness [level], the silent tail cut, and a short fade. */
    private fun finish(dry: DoubleArray, level: Double): FloatArray {
        val z = dry.copyOf(dry.size + (0.15 * R).toInt())
        for ((d, g) in listOf(0.019 to 0.06, 0.033 to 0.042, 0.051 to 0.024)) {
            val k = (d * R).toInt()
            val echo = z.copyOfRange(0, z.size - k)
            lowPass(echo, 1500.0)
            for (i in echo.indices) z[i + k] += echo[i] * g
        }
        var peak = 0.0
        for (v in z) peak = max(peak, abs(v))
        var last = 0
        for (i in z.indices) { z[i] = z[i] / peak * level; if (abs(z[i]) > 0.0008) last = i }
        val n = (last + (0.008 * R).toInt()).coerceAtMost(z.size)
        val out = FloatArray(n) { z[it].toFloat() }
        val k = minOf((0.01 * R).toInt(), n / 4)
        for (j in 0 until k) out[n - k + j] *= (1.0 - (if (k > 1) j.toDouble() / (k - 1) else 0.0)).toFloat()
        return out
    }
}
