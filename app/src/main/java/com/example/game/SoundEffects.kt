package com.example.game

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

enum class MusicMood {
    LOBBY,
    HUNT
}

class SoundEffects {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var musicJob: Job? = null
    @Volatile
    private var currentMood: MusicMood = MusicMood.LOBBY
    @Volatile
    private var musicPaused: Boolean = false

    @Volatile
    var isMuted: Boolean = false
        set(value) {
            field = value
            if (value) {
                stopMusic()
            } else {
                startMusic(currentMood)
            }
        }

    @Volatile
    var isMusicMuted: Boolean = false
        set(value) {
            field = value
            if (value) stopMusic() else startMusic(currentMood)
        }

    private val sampleRate = 22050

    fun startMusic(mood: MusicMood) {
        currentMood = mood
        musicPaused = false
        if (isMuted || isMusicMuted) return
        musicJob?.cancel()
        musicJob = scope.launch {
            val bufferSamples = 2048
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(bufferSamples * 2)

            val track = try {
                AudioTrack.Builder()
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
                    .setBufferSizeInBytes(minBuf * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            } catch (_: Exception) {
                return@launch
            }

            try {
                track.play()
                val buf = ShortArray(bufferSamples)
                var sampleIndex = 0L

                // Musical scales (D minor / Dorian cinematic ocean vibe)
                val lobbyBass = doubleArrayOf(73.42, 73.42, 58.27, 65.41) // D2, D2, Bb1, C2
                val lobbyArp = doubleArrayOf(
                    293.66, 349.23, 440.00, 523.25,
                    440.00, 349.23, 392.00, 493.88,
                    233.08, 293.66, 349.23, 440.00,
                    261.63, 329.63, 392.00, 523.25
                )

                val huntBass = doubleArrayOf(73.42, 73.42, 87.31, 65.41, 73.42, 58.27, 65.41, 82.41)
                val huntLead = doubleArrayOf(
                    293.66, 0.0, 349.23, 392.00, 440.00, 0.0, 523.25, 440.00,
                    392.00, 349.23, 329.63, 0.0, 293.66, 440.00, 587.33, 523.25
                )

                var phaseBass = 0.0
                var phasePad = 0.0
                var phaseArp = 0.0
                var phaseSub = 0.0

                while (isActive && !isMuted && !isMusicMuted) {
                    if (musicPaused) {
                        buf.fill(0)
                        track.write(buf, 0, buf.size)
                        continue
                    }

                    val mode = currentMood
                    for (i in 0 until bufferSamples) {
                        val tSec = sampleIndex.toDouble() / sampleRate
                        val s = if (mode == MusicMood.LOBBY) {
                            // Atmospheric ocean adventure theme (~92 BPM)
                            val beatLen = 0.65
                            val beat = (tSec / beatLen).toInt()
                            val beatFrac = (tSec % beatLen) / beatLen
                            val bar = (beat / 4) % lobbyBass.size
                            val arpIdx = beat % lobbyArp.size
                            val bFreq = lobbyBass[bar]
                            val aFreq = lobbyArp[arpIdx]

                            phaseBass += 2.0 * PI * bFreq / sampleRate
                            phasePad += 2.0 * PI * (bFreq * 2.0) / sampleRate
                            phaseArp += 2.0 * PI * aFreq / sampleRate
                            phaseSub += 2.0 * PI * (bFreq * 1.498) / sampleRate // fifth shimmer

                            val bassEnv = 0.65 + 0.35 * sin(tSec * 1.5)
                            val arpEnv = exp(-4.8 * beatFrac)
                            val bass = (sin(phaseBass) * 0.6 + sin(phasePad) * 0.25 + sin(phaseSub) * 0.15) * bassEnv * 0.20
                            val arp = sin(phaseArp) * arpEnv * 0.11
                            val waterAir = (Random.nextDouble() * 2.0 - 1.0) * 0.008 * (0.5 + 0.5 * sin(tSec * 0.7))
                            (bass + arp + waterAir).coerceIn(-0.9, 0.9)
                        } else {
                            // Energetic shark chase theme (~132 BPM)
                            val stepLen = 0.227 // 16th/8th feel
                            val step = (tSec / stepLen).toInt()
                            val stepFrac = (tSec % stepLen) / stepLen
                            val bFreq = huntBass[(step / 4) % huntBass.size]
                            val lFreq = huntLead[step % huntLead.size]

                            // Driving octave pumping bass
                            val pumpFreq = if (step % 2 == 0) bFreq else bFreq * 2.0
                            phaseBass += 2.0 * PI * pumpFreq / sampleRate
                            phaseSub += 2.0 * PI * (bFreq * 0.5) / sampleRate
                            if (lFreq > 0.0) {
                                phaseArp += 2.0 * PI * lFreq / sampleRate
                            }

                            val bassEnv = exp(-3.4 * stepFrac)
                            val bassRaw = (sin(phaseBass) + 0.4 * sin(phaseBass * 2.0)) * 0.55
                            val bass = bassRaw * bassEnv * 0.22

                            // Kick drum every 4 steps
                            val kickEnv = if (step % 4 == 0) exp(-18.0 * stepFrac) else 0.0
                            val kick = sin(2.0 * PI * (120.0 * exp(-10.0 * stepFrac) + 42.0) * stepFrac) * kickEnv * 0.26

                            // Crisp hi-hat offbeat
                            val hatEnv = if (step % 2 == 1) exp(-24.0 * stepFrac) else 0.0
                            val hat = (Random.nextDouble() * 2.0 - 1.0) * hatEnv * 0.065

                            // Heroic brassy lead
                            val leadEnv = if (lFreq > 0.0) exp(-5.0 * stepFrac) else 0.0
                            val lead = (sin(phaseArp) + 0.35 * sin(phaseArp * 3.0)) * 0.65 * leadEnv * 0.10

                            // Deep ocean tension drone
                            val drone = sin(phaseSub) * 0.06
                            (bass + kick + hat + lead + drone).coerceIn(-0.92, 0.92)
                        }
                        buf[i] = (s * Short.MAX_VALUE).toInt().toShort()
                        sampleIndex++
                    }
                    track.write(buf, 0, buf.size)
                }
            } catch (_: Exception) {
                // Safely ignore audio interruption
            } finally {
                try {
                    track.stop()
                    track.release()
                } catch (_: Exception) {
                }
            }
        }
    }

    fun setMusicPaused(paused: Boolean) {
        musicPaused = paused
    }

    fun stopMusic() {
        musicJob?.cancel()
        musicJob = null
    }

    /** Distinctive vocal roar / hydro-call per shark tier and species! */
    fun playSharkCall(spec: SharkSpec) {
        if (isMuted) return
        when (spec.silhouette) {
            SharkSilhouette.MEGALODON -> {
                playTone(durationMs = 420, startFreq = 125.0, endFreq = 38.0, noiseMix = 0.42, volume = 0.32)
            }
            SharkSilhouette.HAMMERHEAD -> {
                playTone(durationMs = 260, startFreq = 680.0, endFreq = 220.0, noiseMix = 0.30, volume = 0.24)
            }
            SharkSilhouette.CYBER_KRAKEN -> {
                playTone(durationMs = 340, startFreq = 520.0, endFreq = 95.0, noiseMix = 0.35, volume = 0.28)
            }
            SharkSilhouette.FROST_HYDRA -> {
                playTone(durationMs = 360, startFreq = 860.0, endFreq = 260.0, noiseMix = 0.22, volume = 0.24)
            }
            SharkSilhouette.COSMIC_DRAGON -> {
                playTone(durationMs = 480, startFreq = 440.0, endFreq = 62.0, noiseMix = 0.38, volume = 0.30)
            }
            SharkSilhouette.GHOST -> {
                playTone(durationMs = 380, startFreq = 720.0, endFreq = 340.0, noiseMix = 0.18, volume = 0.22)
            }
            else -> {
                val base = (240.0 - spec.tier * 14.0).coerceAtLeast(85.0)
                playTone(durationMs = 220, startFreq = base, endFreq = base * 0.45, noiseMix = 0.32, volume = 0.24)
            }
        }
    }

    /** Species-aware chomp audio! Larger/rarer sharks produce deeper jaw crunches. */
    fun playSharkBite(spec: SharkSpec, heavyPrey: Boolean = false) {
        if (isMuted) return
        val startF = (310.0 - spec.tier * 16.0).coerceAtLeast(110.0)
        val endF = (90.0 - spec.tier * 5.0).coerceAtLeast(38.0)
        val dur = if (heavyPrey) 165 else 95
        val vol = if (heavyPrey) 0.30 else 0.24
        playTone(durationMs = dur, startFreq = startF, endFreq = endF, noiseMix = if (heavyPrey) 0.55 else 0.42, volume = vol)
    }

    fun playBite() {
        if (isMuted) return
        playTone(durationMs = 85, startFreq = 260.0, endFreq = 75.0, noiseMix = 0.45, volume = 0.25)
    }

    fun playSplash() {
        if (isMuted) return
        playTone(durationMs = 190, startFreq = 320.0, endFreq = 90.0, noiseMix = 0.72, volume = 0.22)
    }

    fun playCoin() {
        if (isMuted) return
        playTone(durationMs = 110, startFreq = 980.0, endFreq = 1480.0, noiseMix = 0.0, volume = 0.16)
    }

    fun playGem() {
        if (isMuted) return
        playTone(durationMs = 180, startFreq = 1180.0, endFreq = 2100.0, noiseMix = 0.05, volume = 0.20)
    }

    fun playRewardFanfare() {
        if (isMuted) return
        scope.launch {
            playToneBlocking(110, 523.25, 523.25, 0.0, 0.20)
            playToneBlocking(110, 659.25, 659.25, 0.0, 0.20)
            playToneBlocking(130, 783.99, 783.99, 0.0, 0.22)
            playToneBlocking(280, 1046.50, 1046.50, 0.04, 0.24)
        }
    }

    fun playPower() {
        if (isMuted) return
        playTone(durationMs = 360, startFreq = 175.0, endFreq = 820.0, noiseMix = 0.28, volume = 0.28)
    }

    fun playHit() {
        if (isMuted) return
        playTone(durationMs = 160, startFreq = 150.0, endFreq = 42.0, noiseMix = 0.52, volume = 0.30)
    }

    fun playGoldRush() {
        if (isMuted) return
        playTone(durationMs = 380, startFreq = 523.0, endFreq = 1046.0, noiseMix = 0.05, volume = 0.24)
    }

    private fun playTone(
        durationMs: Int,
        startFreq: Double,
        endFreq: Double,
        noiseMix: Double,
        volume: Double
    ) {
        scope.launch {
            playToneBlocking(durationMs, startFreq, endFreq, noiseMix, volume)
        }
    }

    private fun playToneBlocking(
        durationMs: Int,
        startFreq: Double,
        endFreq: Double,
        noiseMix: Double,
        volume: Double
    ) {
        try {
            val count = (sampleRate * (durationMs / 1000.0)).toInt().coerceAtLeast(64)
            val samples = ShortArray(count)
            var phase = 0.0
            for (i in 0 until count) {
                val t = i.toDouble() / count
                val freq = startFreq + (endFreq - startFreq) * t
                phase += (2.0 * PI * freq) / sampleRate
                val env = exp(-3.4 * t)
                val tone = sin(phase)
                val noise = (Random.nextDouble() * 2.0 - 1.0)
                val mixed = (tone * (1.0 - noiseMix) + noise * noiseMix) * env * volume
                samples[i] = (mixed.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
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
                .setBufferSizeInBytes(samples.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(samples, 0, samples.size)
            track.play()
            Thread.sleep(durationMs.toLong() + 30L)
            track.release()
        } catch (_: Exception) {
            // Audio safely skipped if device audio queue is busy
        }
    }
}
