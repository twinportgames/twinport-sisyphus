package io.github.twinportgames.sisyphus.core

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.InputDevice
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * The boulder's sound and rumble (user, 22 Dec: "i want it to feel heavy when it drops too ... maybe sound, maybe
 * vibration? a little sound at summit could be good too"). Both sounds are made here in code, no sound files: a low
 * thud for the landing and a short two-note chime at the flag. Rumble goes to the handheld's vibrator and to the
 * gamepad's, where it has one. Each is switched in launcher Settings.
 */
class BoulderFx(private val context: Context) {
    private val thud by lazy { track(thudPcm()) }
    private val chime by lazy { track(chimePcm()) }

    fun land(sound: Boolean, rumble: Boolean) {
        if (sound) play(thud)
        if (rumble) rumble(60, 140)
    }

    fun summit(sound: Boolean) { if (sound) play(chime) }

    fun release() {
        listOf(thud, chime).forEach { runCatching { it?.release() } }
    }

    private fun play(t: AudioTrack?) {
        t ?: return
        runCatching { t.stop(); t.reloadStaticData(); t.play() }
    }

    private fun rumble(ms: Long, amplitude: Int) {
        val effect = VibrationEffect.createOneShot(ms, amplitude)
        if (Build.VERSION.SDK_INT < 31) {
            @Suppress("DEPRECATION")
            runCatching { (context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator).vibrate(effect) }
            return
        }
        runCatching { (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator.vibrate(effect) }
        for (id in InputDevice.getDeviceIds()) {
            val d: InputDevice = InputDevice.getDevice(id) ?: continue
            if (d.isVirtual || d.sources and InputDevice.SOURCE_GAMEPAD != InputDevice.SOURCE_GAMEPAD) continue
            runCatching {
                val v: Vibrator = d.vibratorManager.defaultVibrator
                if (v.hasVibrator()) v.vibrate(effect)
            }
        }
    }

    private fun track(pcm: ShortArray): AudioTrack? = runCatching {
        AudioTrack.Builder()
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
            .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(RATE).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
            .setBufferSizeInBytes(pcm.size * 2)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build().also { it.write(pcm, 0, pcm.size) }
    }.getOrNull()

    companion object {
        const val RATE = 22050

        /** A low, short thud: a falling 70 to 40 Hz tone with a little grit, gone in about 0.2 s. */
        fun thudPcm(): ShortArray {
            val n = RATE * 22 / 100
            val rnd = Random(7)
            var phase = 0.0
            return ShortArray(n) { i ->
                val t = i.toDouble() / RATE
                phase += 2 * PI * (40 + 30 * exp(-t * 18)) / RATE
                val body = sin(phase) * exp(-t * 16)
                val grit = (rnd.nextDouble() * 2 - 1) * exp(-t * 60) * 0.35
                (((body + grit) * 0.45).coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
            }
        }

        /** Two quick soft notes, a fifth apart, about 0.3 s in all. */
        fun chimePcm(): ShortArray {
            val note = RATE * 15 / 100
            return ShortArray(note * 2) { i ->
                val f = if (i < note) 880.0 else 1318.5
                val t = (i % note).toDouble() / RATE
                val env = (1 - exp(-t * 400)) * exp(-t * 14)
                ((sin(2 * PI * f * t) * env * 0.22) * Short.MAX_VALUE).toInt().toShort()
            }
        }
    }
}
