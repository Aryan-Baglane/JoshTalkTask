package org.example.project.platform

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.io.File
import java.util.*
import kotlin.math.log10

// Deprecated function, the new composable pattern is preferred.
actual fun getPlatformSpecifics(context: Any): PlatformSpecifics {
    return AndroidPlatformSpecifics(context as Context)
}

class AndroidPlatformSpecifics(private val context: Context) : PlatformSpecifics {

    // --- Recording ---
    private var recorder: MediaRecorder? = null
    private var isRecording = false
    private var audioFilePath: String? = null
    private var startTime: Long = 0L

    // --- Playback ---
    private var player: MediaPlayer? = null
    private val _playbackProgress = MutableStateFlow(0f)
    private var playbackTimer: Timer? = null

    // --- Decibel Meter ---
    private val _decibelFlow = MutableStateFlow(0)
    private val noiseHandler = Handler(Looper.getMainLooper())
    private var noiseJob: Timer? = null

    // ----------------------------------------------------------------------
    // MediaRecorder Setup
    // ----------------------------------------------------------------------
    private fun createMediaRecorder(path: String) {
        recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }

        recorder?.apply {
            setAudioSource(MediaRecorder.AudioSource.MIC)
            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            setAudioEncodingBitRate(128000)
            setAudioSamplingRate(44100)
            setOutputFile(path)
        }

        try {
            recorder?.prepare()
        } catch (e: Exception) {
            Log.e("KMM_TASK", "MediaRecorder preparation failed: ${e.message}")
            recorder = null
        }
    }

    // ----------------------------------------------------------------------
    // Noise Monitoring
    // ----------------------------------------------------------------------
    override fun getDecibelFlow(): StateFlow<Int> = _decibelFlow

    override fun startNoiseMonitoring() {
        val tempFile = File(context.cacheDir, "noise_temp.mp4")
        createMediaRecorder(tempFile.absolutePath)
        try {
            recorder?.start()
        } catch (e: IllegalStateException) {
            Log.e("KMM_TASK", "Failed to start noise monitoring: ${e.message}")
            return
        }

        noiseJob = Timer()
        noiseJob?.schedule(object : TimerTask() {
            override fun run() {
                try {
                    val maxAmplitude = recorder?.maxAmplitude ?: 0
                    val dB = if (maxAmplitude > 0) (20 * log10(maxAmplitude.toDouble())).toInt() else 0
                    val cappedDb = dB.coerceIn(0, 60)
                    noiseHandler.post { _decibelFlow.value = cappedDb }
                } catch (_: IllegalStateException) {
                } catch (e: Exception) {
                    Log.e("KMM_TASK", "Decibel measurement error: ${e.message}")
                }
            }
        }, 0, 500)
    }

    override fun stopNoiseMonitoring() {
        noiseJob?.cancel()
        noiseJob = null
        try {
            recorder?.stop()
        } catch (_: Exception) {
        }
        recorder?.release()
        recorder = null
    }

    // ----------------------------------------------------------------------
    // Audio Recording
    // ----------------------------------------------------------------------
    override fun startAudioRecording(): String? {
        stopNoiseMonitoring()
        val tempFileName = "task_audio_${System.currentTimeMillis()}.mp4"
        audioFilePath = File(context.cacheDir, tempFileName).absolutePath
        createMediaRecorder(audioFilePath!!)

        return try {
            recorder?.start()
            isRecording = true
            startTime = System.currentTimeMillis()
            audioFilePath
        } catch (e: Exception) {
            Log.e("KMM_TASK", "Failed to start recording: ${e.message}")
            isRecording = false
            null
        }
    }

    override fun stopAudioRecording(): Long {
        val durationMs = if (isRecording) System.currentTimeMillis() - startTime else 0L
        try {
            if (isRecording) {
                recorder?.stop()
                recorder?.release()
                recorder = null
                isRecording = false
            }
        } catch (e: Exception) {
            Log.e("KMM_TASK", "Failed to stop recording: ${e.message}")
            return 0L
        } finally {
            startNoiseMonitoring()
        }
        return durationMs
    }

    // ----------------------------------------------------------------------
    // Audio Playback
    // ----------------------------------------------------------------------
    override fun getPlaybackProgress(): StateFlow<Float> = _playbackProgress

    override fun startPlayback(path: String, onCompletion: () -> Unit) {
        stopPlayback() // Stop any existing playback
        player = MediaPlayer().apply {
            try {
                setDataSource(path)
                prepareAsync()
                setOnPreparedListener {
                    start()
                    // Start a timer to update progress
                    playbackTimer = Timer().apply {
                        schedule(object : TimerTask() {
                            override fun run() {
                                if (isPlaying) {
                                    _playbackProgress.value = currentPosition / duration.toFloat()
                                }
                            }
                        }, 0, 100) // Update every 100ms
                    }
                }
                setOnCompletionListener {
                    stopPlayback()
                    onCompletion()
                }
            } catch (e: Exception) {
                Log.e("KMM_TASK", "Playback failed for path: $path", e)
                stopPlayback()
                onCompletion()
            }
        }
    }

    override fun pausePlayback() {
        player?.pause()
    }

    override fun resumePlayback() {
        player?.start()
    }

    override fun stopPlayback() {
        playbackTimer?.cancel()
        playbackTimer = null
        player?.release()
        player = null
        _playbackProgress.value = 0f
    }

    // ----------------------------------------------------------------------
    // Camera & Permission
    // ----------------------------------------------------------------------
    override fun requestCameraPermission() {
        Log.d("KMM_TASK", "Request camera permission in Compose/Activity layer. This should be handled by a dedicated permission handler.")
    }

    override fun capturePhoto(): String? {
        Log.e("KMM_TASK", "capturePhoto on Android requires a proper Composable handler to work correctly. This implementation is a placeholder and will not function.")
        return null
    }
}
