package com.example.game

import android.annotation.SuppressLint
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.media.audiofx.AcousticEchoCanceler
import android.media.audiofx.NoiseSuppressor
import android.util.Base64
import android.util.Log
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.sqrt

/**
 * Pure-Android room voice engine using 8kHz mono G.711 mu-law compression.
 * Zero external SDKs or TURN servers required; works across NATs via Firestore.
 */
class VoiceChatManager {

    private val isCapturing = AtomicBoolean(false)
    private var captureThread: Thread? = null
    private var activeRecorder: AudioRecord? = null
    private var echoCanceler: AcousticEchoCanceler? = null
    private var noiseSuppressor: NoiseSuppressor? = null

    private val playbackExecutor = Executors.newSingleThreadExecutor()
    private val speakerTracks = ConcurrentHashMap<String, SpeakerTrackHolder>()
    @Volatile
    var isSpeakerMuted: Boolean = false
        set(value) {
            field = value
            if (value) {
                playbackExecutor.execute {
                    speakerTracks.values.forEach { holder ->
                        try {
                            holder.track.pause()
                            holder.track.flush()
                            holder.track.play()
                        } catch (_: Exception) {
                        }
                    }
                }
            }
        }

    private class SpeakerTrackHolder(
        val track: AudioTrack,
        @Volatile var lastUsedMs: Long
    )

    @SuppressLint("MissingPermission")
    fun startCapture(
        onPacket: (audioB64: String, talking: Boolean) -> Unit,
        onLocalLevel: (Float) -> Unit = {},
        onError: (String) -> Unit = {}
    ): Boolean {
        if (isCapturing.get()) return true

        val minBuf = AudioRecord.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        if (minBuf == AudioRecord.ERROR || minBuf == AudioRecord.ERROR_BAD_VALUE) {
            onError("Tu dispositivo no admite captura de micrófono a 8 kHz.")
            return false
        }
        val bufSizeBytes = maxOf(minBuf * 2, CHUNK_SAMPLES * 4)

        val recorder = try {
            val primary = AudioRecord(
                MediaRecorder.AudioSource.VOICE_COMMUNICATION,
                SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                bufSizeBytes
            )
            if (primary.state == AudioRecord.STATE_INITIALIZED) {
                primary
            } else {
                primary.release()
                AudioRecord(
                    MediaRecorder.AudioSource.MIC,
                    SAMPLE_RATE,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    bufSizeBytes
                )
            }
        } catch (e: SecurityException) {
            onError("Concede permiso de micrófono para usar el chat de voz.")
            return false
        } catch (e: Exception) {
            Log.w(TAG, "AudioRecord creation failed", e)
            onError("No se pudo iniciar el micrófono.")
            return false
        }

        if (recorder.state != AudioRecord.STATE_INITIALIZED) {
            recorder.release()
            onError("No se pudo inicializar el micrófono.")
            return false
        }

        try {
            val sessionId = recorder.audioSessionId
            if (AcousticEchoCanceler.isAvailable()) {
                echoCanceler = AcousticEchoCanceler.create(sessionId)?.apply { enabled = true }
            }
            if (NoiseSuppressor.isAvailable()) {
                noiseSuppressor = NoiseSuppressor.create(sessionId)?.apply { enabled = true }
            }
        } catch (_: Exception) {
        }

        try {
            recorder.startRecording()
        } catch (e: Exception) {
            recorder.release()
            onError("Otro programa está usando el micrófono.")
            return false
        }

        activeRecorder = recorder
        isCapturing.set(true)

        captureThread = Thread({
            val pcmBuf = ShortArray(CHUNK_SAMPLES)
            val ulawBuf = ByteArray(CHUNK_SAMPLES)
            var hangoverChunks = 0
            var wasTalking = false

            while (isCapturing.get()) {
                var filled = 0
                while (filled < CHUNK_SAMPLES && isCapturing.get()) {
                    val read = recorder.read(pcmBuf, filled, CHUNK_SAMPLES - filled)
                    if (read > 0) {
                        filled += read
                    } else if (read < 0) {
                        break
                    }
                }
                if (!isCapturing.get() || filled <= 0) break

                // Compute RMS energy for Voice Activity Detection (VAD)
                var sumSq = 0.0
                for (i in 0 until filled) {
                    val s = pcmBuf[i].toDouble()
                    sumSq += s * s
                }
                val rms = sqrt(sumSq / filled.coerceAtLeast(1))
                val level = ((rms - 120.0) / 3800.0).toFloat().coerceIn(0f, 1f)
                onLocalLevel(level)

                val detectedSpeech = rms >= VAD_RMS_THRESHOLD
                if (detectedSpeech) {
                    hangoverChunks = VAD_HANGOVER_CHUNKS
                } else if (hangoverChunks > 0) {
                    hangoverChunks--
                }

                val shouldSend = detectedSpeech || hangoverChunks > 0
                if (shouldSend) {
                    for (i in 0 until filled) {
                        ulawBuf[i] = linearToMuLaw(pcmBuf[i])
                    }
                    val b64 = Base64.encodeToString(ulawBuf, 0, filled, Base64.NO_WRAP)
                    wasTalking = true
                    onPacket(b64, true)
                } else if (wasTalking) {
                    wasTalking = false
                    onPacket("", false)
                }
            }
        }, "FuriaVoiceCapture").apply {
            isDaemon = true
            start()
        }

        return true
    }

    fun stopCapture() {
        val wasActive = isCapturing.getAndSet(false)
        captureThread?.interrupt()
        captureThread = null
        try {
            echoCanceler?.release()
        } catch (_: Exception) {
        }
        echoCanceler = null
        try {
            noiseSuppressor?.release()
        } catch (_: Exception) {
        }
        noiseSuppressor = null
        val rec = activeRecorder
        activeRecorder = null
        if (rec != null) {
            try {
                if (wasActive && rec.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                    rec.stop()
                }
            } catch (_: Exception) {
            }
            try {
                rec.release()
            } catch (_: Exception) {
            }
        }
    }

    fun playRemoteChunk(speakerId: String, audioB64: String) {
        if (isSpeakerMuted || audioB64.isBlank()) return
        playbackExecutor.execute {
            try {
                pruneIdleTracks()
                val ulaw = Base64.decode(audioB64, Base64.DEFAULT)
                if (ulaw.isEmpty()) return@execute
                val pcm = ShortArray(ulaw.size)
                for (i in ulaw.indices) {
                    pcm[i] = muLawToLinear(ulaw[i])
                }
                val holder = getOrCreateTrack(speakerId) ?: return@execute
                holder.lastUsedMs = System.currentTimeMillis()
                holder.track.write(pcm, 0, pcm.size)
            } catch (e: Exception) {
                Log.w(TAG, "Voice playback error for $speakerId", e)
            }
        }
    }

    private fun getOrCreateTrack(speakerId: String): SpeakerTrackHolder? {
        speakerTracks[speakerId]?.let { return it }
        if (speakerTracks.size >= MAX_CONCURRENT_SPEAKERS) {
            val oldest = speakerTracks.entries.minByOrNull { it.value.lastUsedMs }
            if (oldest != null) {
                speakerTracks.remove(oldest.key)
                try {
                    oldest.value.track.stop()
                    oldest.value.track.release()
                } catch (_: Exception) {
                }
            }
        }
        val minBuf = AudioTrack.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        if (minBuf <= 0) return null
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(SAMPLE_RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(maxOf(minBuf * 2, CHUNK_SAMPLES * 4))
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()
        track.play()
        val holder = SpeakerTrackHolder(track, System.currentTimeMillis())
        speakerTracks[speakerId] = holder
        return holder
    }

    private fun pruneIdleTracks() {
        val cutoff = System.currentTimeMillis() - TRACK_IDLE_MS
        val iter = speakerTracks.entries.iterator()
        while (iter.hasNext()) {
            val entry = iter.next()
            if (entry.value.lastUsedMs < cutoff) {
                iter.remove()
                try {
                    entry.value.track.stop()
                    entry.value.track.release()
                } catch (_: Exception) {
                }
            }
        }
    }

    fun releaseAll() {
        stopCapture()
        playbackExecutor.execute {
            speakerTracks.values.forEach { holder ->
                try {
                    holder.track.stop()
                    holder.track.release()
                } catch (_: Exception) {
                }
            }
            speakerTracks.clear()
        }
    }

    companion object {
        private const val TAG = "VoiceChatManager"
        const val SAMPLE_RATE = 8000
        const val CHUNK_SAMPLES = 3600 // 0.45s per packet (~4.8KB Base64 mu-law)
        private const val VAD_RMS_THRESHOLD = 420.0
        private const val VAD_HANGOVER_CHUNKS = 2
        private const val MAX_CONCURRENT_SPEAKERS = 6
        private const val TRACK_IDLE_MS = 18_000L

        private const val BIAS = 0x84
        private const val CLIP = 32635

        fun linearToMuLaw(sampleInput: Short): Byte {
            var sample = sampleInput.toInt()
            val sign = if (sample < 0) {
                sample = -sample
                0x80
            } else {
                0
            }
            if (sample > CLIP) sample = CLIP
            sample += BIAS

            var exponent = 7
            var expMask = 0x4000
            while (exponent > 0 && (sample and expMask) == 0) {
                exponent--
                expMask = expMask shr 1
            }
            val mantissa = (sample shr (exponent + 3)) and 0x0F
            val muLawByte = (sign or (exponent shl 4) or mantissa).inv()
            return muLawByte.toByte()
        }

        fun muLawToLinear(muLawByte: Byte): Short {
            val u = muLawByte.toInt().inv() and 0xFF
            val sign = u and 0x80
            val exponent = (u shr 4) and 0x07
            val mantissa = u and 0x0F
            var sample = ((mantissa shl 3) + BIAS) shl exponent
            sample -= BIAS
            if (sign != 0) sample = -sample
            return sample.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }
}
