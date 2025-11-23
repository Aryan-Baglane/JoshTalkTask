package org.example.project.platform

import androidx.compose.runtime.Composable
import kotlinx.coroutines.flow.StateFlow

/**
 * Interface defining all platform-dependent actions, crucial for KMM's expect/actual mechanism.
 */
interface PlatformSpecifics {

    // Noise Test
    fun getDecibelFlow(): StateFlow<Int>
    fun startNoiseMonitoring()
    fun stopNoiseMonitoring()

    // Audio Recording
    fun startAudioRecording(): String?
    fun stopAudioRecording(): Long

    // Audio Playback
    fun startPlayback(path: String, onCompletion: () -> Unit)
    fun pausePlayback()
    fun resumePlayback()
    fun stopPlayback()
    fun getPlaybackProgress(): StateFlow<Float>

    // Camera/File
    fun requestCameraPermission()
    fun capturePhoto(): String?
}

// expect declaration that takes Android's application context as an argument
@Deprecated("Use rememberPlatformSpecifics() instead", ReplaceWith("rememberPlatformSpecifics()"))
expect fun getPlatformSpecifics(context: Any): PlatformSpecifics

@Composable
expect fun rememberPlatformSpecifics(): PlatformSpecifics
