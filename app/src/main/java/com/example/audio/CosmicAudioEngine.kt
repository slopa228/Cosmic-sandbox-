package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.data.GameSettings
import com.example.data.ToolSoundType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * 100% offline procedural synthesizer for Cosmic Sandbox.
 * Generates ambient space pad music, UI chimes, and sci-fi tool SFX without external audio files.
 */
class CosmicAudioEngine {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var musicJob: Job? = null
    private var musicTrack: AudioTrack? = null
    @Volatile private var settings: GameSettings = GameSettings()
    @Volatile private var lastSfxTimeMs: Long = 0L

    private val sampleRate = 22050

    fun updateSettings(newSettings: GameSettings) {
        val prevMusicActive = !settings.allSoundMuted && !settings.musicMuted && settings.masterVolume > 0.01f && settings.musicVolume > 0.01f
        settings = newSettings
        val nextMusicActive = !newSettings.allSoundMuted && !newSettings.musicMuted && newSettings.masterVolume > 0.01f && newSettings.musicVolume > 0.01f
        if (nextMusicActive && !prevMusicActive) {
            startMusic()
        } else if (!nextMusicActive && prevMusicActive) {
            stopMusic()
        }
        runCatching {
            val vol = (newSettings.masterVolume * newSettings.musicVolume).coerceIn(0f, 1f)
            musicTrack?.setVolume(if (newSettings.allSoundMuted || newSettings.musicMuted) 0f else vol * 0.45f)
        }
    }

    fun startMusic() {
        if (musicJob?.isActive == true) return
        if (settings.allSoundMuted || settings.musicMuted) return

        musicJob = scope.launch {
            runCatching {
                val loopSamples = sampleRate * 8 // 8-second harmonic deep-space pad loop
                val pcm = ShortArray(loopSamples)
                val freqs = doubleArrayOf(55.0, 82.41, 110.0, 164.81, 220.0)
                val twoPi = 2.0 * PI
                for (i in 0 until loopSamples) {
                    val t = i.toDouble() / sampleRate
                    val env = 0.65 + 0.35 * sin(twoPi * t / 8.0)
                    var sample = 0.0
                    for (k in freqs.indices) {
                        val drift = sin(twoPi * (t * (0.125 + k * 0.05))) * 0.35
                        sample += sin(twoPi * freqs[k] * t + drift) * (1.0 / (k + 1.5))
                    }
                    // Soft fade across loop seam
                    val seam = when {
                        i < 400 -> i / 400.0
                        i > loopSamples - 400 -> (loopSamples - i) / 400.0
                        else -> 1.0
                    }
                    pcm[i] = (sample * env * seam * 9500.0).toInt().coerceIn(-32767, 32767).toShort()
                }

                val minBuf = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(loopSamples * 2)

                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setSampleRate(sampleRate)
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()

                musicTrack = track
                val vol = (settings.masterVolume * settings.musicVolume * 0.45f).coerceIn(0f, 1f)
                track.setVolume(vol)
                track.play()

                while (isActive) {
                    if (settings.allSoundMuted || settings.musicMuted) {
                        Thread.sleep(200)
                    } else {
                        track.write(pcm, 0, pcm.size)
                    }
                }
            }
        }
    }

    fun stopMusic() {
        musicJob?.cancel()
        musicJob = null
        runCatching {
            musicTrack?.pause()
            musicTrack?.flush()
            musicTrack?.release()
        }
        musicTrack = null
    }

    fun playUiClick() {
        val s = settings
        if (s.allSoundMuted || s.masterVolume <= 0.01f || s.uiVolume <= 0.01f) return
        val gain = (s.masterVolume * s.uiVolume * 0.35f).coerceIn(0f, 1f)
        playGeneratedBurst(durationMs = 55, gain = gain) { t, _ ->
            val f = 760.0 + 420.0 * t * 18.0
            sin(2.0 * PI * f * t) * exp(-t * 48.0)
        }
    }

    fun playToolSfx(type: ToolSoundType) {
        val s = settings
        if (s.allSoundMuted || s.masterVolume <= 0.01f || s.toolVolume <= 0.01f) return
        val now = System.currentTimeMillis()
        if (now - lastSfxTimeMs < 95L) return
        lastSfxTimeMs = now

        val gain = (s.masterVolume * s.toolVolume * 0.48f).coerceIn(0f, 1f)
        when (type) {
            ToolSoundType.LASER -> playGeneratedBurst(140, gain) { t, _ ->
                sin(2.0 * PI * (1200.0 - 520.0 * t) * t) * exp(-t * 14.0)
            }
            ToolSoundType.BEAM -> playGeneratedBurst(180, gain) { t, r ->
                (sin(2.0 * PI * 320.0 * t) * 0.6 + sin(2.0 * PI * 640.0 * t) * 0.25 + (r.nextDouble() - 0.5) * 0.15) * exp(-t * 9.0)
            }
            ToolSoundType.PLASMA -> playGeneratedBurst(240, gain) { t, r ->
                (sin(2.0 * PI * (480.0 * exp(-t * 6.0) + 90.0) * t) * 0.7 + (r.nextDouble() - 0.5) * 0.25) * exp(-t * 8.0)
            }
            ToolSoundType.METEOR -> playGeneratedBurst(320, gain) { t, r ->
                val boom = sin(2.0 * PI * (110.0 - 60.0 * t) * t)
                val rumble = (r.nextDouble() - 0.5) * 1.1
                (boom * 0.55 + rumble * 0.45) * exp(-t * 6.5)
            }
            ToolSoundType.FREEZE -> playGeneratedBurst(220, gain) { t, _ ->
                (sin(2.0 * PI * 1480.0 * t) + 0.5 * sin(2.0 * PI * 2220.0 * t)) * 0.5 * exp(-t * 12.0)
            }
            ToolSoundType.HEAT -> playGeneratedBurst(200, gain) { t, r ->
                ((r.nextDouble() - 0.5) * 0.8 + sin(2.0 * PI * 180.0 * t) * 0.4) * exp(-t * 9.0)
            }
            ToolSoundType.STORM -> playGeneratedBurst(240, gain) { t, r ->
                ((r.nextDouble() - 0.5) * 0.9 + sin(2.0 * PI * (210.0 + 90.0 * sin(t * 25.0)) * t) * 0.35) * exp(-t * 7.5)
            }
            ToolSoundType.VORTEX -> playGeneratedBurst(260, gain) { t, _ ->
                sin(2.0 * PI * (180.0 + 260.0 * sin(t * 18.0)) * t) * exp(-t * 6.5)
            }
            ToolSoundType.CRACK -> playGeneratedBurst(180, gain) { t, r ->
                ((r.nextDouble() - 0.5) * 1.0 + sin(2.0 * PI * 95.0 * t) * 0.5) * exp(-t * 13.0)
            }
            ToolSoundType.EXPLOSION -> playGeneratedBurst(460, gain) { t, r ->
                val sub = sin(2.0 * PI * (80.0 * exp(-t * 3.0) + 28.0) * t)
                val noise = (r.nextDouble() - 0.5) * 1.2
                (sub * 0.6 + noise * 0.5) * exp(-t * 4.2)
            }
            ToolSoundType.REPAIR -> playGeneratedBurst(280, gain) { t, _ ->
                (sin(2.0 * PI * (440.0 + 320.0 * t) * t) + 0.5 * sin(2.0 * PI * 660.0 * t)) * 0.5 * exp(-t * 7.0)
            }
            ToolSoundType.RESET -> playGeneratedBurst(300, gain) { t, _ ->
                (sin(2.0 * PI * 523.25 * t) * 0.45 + sin(2.0 * PI * 783.99 * t) * 0.35 + sin(2.0 * PI * 1046.5 * t) * 0.25) * exp(-t * 6.0)
            }
        }
    }

    private fun playGeneratedBurst(
        durationMs: Int,
        gain: Float,
        generator: (t: Double, rng: Random) -> Double
    ) {
        scope.launch {
            runCatching {
                val count = (sampleRate * durationMs) / 1000
                val pcm = ShortArray(count)
                val rng = Random(System.nanoTime())
                for (i in 0 until count) {
                    val t = i.toDouble() / sampleRate
                    val v = generator(t, rng).coerceIn(-1.0, 1.0)
                    pcm[i] = (v * 26000.0 * gain).toInt().coerceIn(-32767, 32767).toShort()
                }
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setSampleRate(sampleRate)
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(pcm.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(pcm, 0, pcm.size)
                track.play()
                Thread.sleep(durationMs.toLong() + 40L)
                track.stop()
                track.release()
            }
        }
    }

    fun release() {
        stopMusic()
        scope.cancel()
    }
}
