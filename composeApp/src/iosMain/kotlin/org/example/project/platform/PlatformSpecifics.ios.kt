package org.example.project.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import platform.AVFAudio.AVAudioRecorder
import platform.AVFAudio.AVAudioSession
import platform.AVFoundation.AVPlayer
import platform.AVFoundation.AVPlayerItem
import platform.AVFoundation.addPeriodicTimeObserverForInterval
import platform.AVFoundation.pause
import platform.AVFoundation.play
import platform.AVFoundation.replaceCurrentItemWithPlayerItem
import platform.CoreMedia.CMTimeMake

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import platform.AVFAudio.AVAudioSessionCategoryPlayback
import platform.AVFAudio.setActive
import platform.AVFoundation.AVPlayerItemDidPlayToEndTimeNotification
import platform.AVFoundation.currentItem
import platform.AVFoundation.duration
import platform.AVFoundation.removeTimeObserver
import platform.Foundation.*
import kotlin.random.Random
import kotlin.time.Duration.Companion.milliseconds

// ----------------------------------------------------------------------
// 1. Core Platform Resolver
// ----------------------------------------------------------------------

// The iOS target does not use the 'context' argument directly but satisfies the 'actual' signature.
actual fun getPlatformSpecifics(context: Any): PlatformSpecifics {
    // In a real iOS app, 'context' is often ignored, or could hold a reference
    // to a UIViewController if complex UI tasks were needed.
    return IosPlatformSpecifics()
}


// ----------------------------------------------------------------------
// 2. iOS Implementation Class (AVFoundation Logic)
// ----------------------------------------------------------------------



// ----------------------------------------------------------------------
// 2. iOS Implementation Class (AVFoundation Logic)
// ----------------------------------------------------------------------
@OptIn(ExperimentalForeignApi::class)
class IosPlatformSpecifics : PlatformSpecifics {

    // Decibel Metering
    private val _decibelFlow = MutableStateFlow(0)
    override fun getDecibelFlow(): StateFlow<Int> = _decibelFlow

    // Audio Recorder
    private var isRecording = false
    private var startTime: Long = 0L

    // Playback
    private var player: AVPlayer? = null
    private val _playbackProgress = MutableStateFlow(0f)
    private var playbackTimeObserver: Any? = null

    private val scope = CoroutineScope(Dispatchers.Default)

    init {
        startNoiseMonitoring()
        try {
            val session = AVAudioSession.sharedInstance()
            session.setCategory(AVAudioSessionCategoryPlayback, error = null)
            session.setActive(true, error = null)
        } catch (e: Exception) {
            println("iOS: Failed to configure AVAudioSession: ${e.message}")
        }
    }

    // ----------------------------------------------------------------------
    // Noise Monitoring
    // ----------------------------------------------------------------------
    override fun startNoiseMonitoring() {
        scope.launch {
            while (true) {
                _decibelFlow.value = Random.nextInt(20, 50)
                kotlinx.coroutines.delay(500.milliseconds)
            }
        }
    }

    override fun stopNoiseMonitoring() {
        // Real AVAudioRecorder stop logic goes here
    }

    // ----------------------------------------------------------------------
    // Audio Recording
    // ----------------------------------------------------------------------
    override fun startAudioRecording(): String? {
        stopNoiseMonitoring()

        val tempFileName = "task_audio_${NSUUID.UUID().UUIDString}.m4a"
        val audioFilePath = NSURL.fileURLWithPath(NSTemporaryDirectory() + tempFileName)

        return try {
            isRecording = true
            startTime = (NSDate().timeIntervalSince1970 * 1000).toLong()
            audioFilePath.path
        } catch (e: Exception) {
            println("iOS: Failed to start recording: ${e.message}")
            isRecording = false
            null
        }
    }

    override fun stopAudioRecording(): Long {
        val endTime = (NSDate().timeIntervalSince1970 * 1000).toLong()
        val durationMs = if (isRecording) endTime - startTime else 0L
        isRecording = false
        startNoiseMonitoring()
        return durationMs
    }

    // ----------------------------------------------------------------------
    // Audio Playback
    // ----------------------------------------------------------------------
    override fun getPlaybackProgress(): StateFlow<Float> = _playbackProgress

    @OptIn(ExperimentalForeignApi::class)
    override fun startPlayback(path: String, onCompletion: () -> Unit) {
        stopPlayback()
        try {
            val url = NSURL.fileURLWithPath(path)
            val playerItem = AVPlayerItem(uRL = url)
            player = AVPlayer(playerItem = playerItem)

            // The interval for updates
            val interval = CMTimeMake(value = 1, timescale = 10) // 100ms interval

            // **FIXED LAMBDA and SAFER DURATION HANDLING**
            playbackTimeObserver = player?.addPeriodicTimeObserverForInterval(interval, null) { time ->
                val currentItem = player?.currentItem
                val duration = currentItem?.duration

                // Check if duration is valid and not zero
                if (duration != null && duration.size > 0) {
                    val durationSeconds = duration.size.toDouble() / duration.size
                    val currentTimeSeconds = time.size / time.size

                    // Calculate progress and ensure it's between 0 and 1
                    _playbackProgress.value = (currentTimeSeconds / durationSeconds).toFloat().coerceIn(0f, 1f)
                }
            }

            // Observer for when the playback finishes
            NSNotificationCenter.defaultCenter.addObserverForName(
                name = AVPlayerItemDidPlayToEndTimeNotification,
                `object` = player?.currentItem, // Observe the specific item
                queue = NSOperationQueue.mainQueue,
                usingBlock = { _ ->
                    // This block is called on the main thread when playback ends
                    stopPlayback()
                    onCompletion()
                }
            )

            player?.play()

        } catch (e: Exception) {
            println("iOS: Playback failed for path: $path, error: ${e.message}")
            stopPlayback()
            onCompletion()
        }
    }


    override fun pausePlayback() { player?.pause() }
    override fun resumePlayback() { player?.play() }

    override fun stopPlayback() {
        player?.pause()
        playbackTimeObserver?.let { player?.removeTimeObserver(it) }
        playbackTimeObserver = null
        player?.replaceCurrentItemWithPlayerItem(null)
        player = null
        _playbackProgress.value = 0f
    }

    // ----------------------------------------------------------------------
    // Camera & Permissions (Simulated)
    // ----------------------------------------------------------------------
    override fun requestCameraPermission() {
        println("iOS: Requesting camera permission (Placeholder)")
    }

    override fun capturePhoto(): String? {
        val photoFileName = "captured_photo_${NSUUID.UUID().UUIDString}.jpg"
        val photoFilePath = NSURL.fileURLWithPath(NSTemporaryDirectory() + photoFileName)
        println("iOS: Simulated photo capture path: ${photoFilePath.path}")
        return photoFilePath.path
    }
}

@Composable
actual fun rememberPlatformSpecifics(): PlatformSpecifics {
    return remember { IosPlatformSpecifics() }
}
