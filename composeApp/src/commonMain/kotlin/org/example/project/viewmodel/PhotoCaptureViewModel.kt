package org.example.project.viewmodel

import org.example.project.TaskRepository
import org.example.project.platform.PlatformSpecifics
import dev.icerock.moko.mvvm.viewmodel.ViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.example.project.data.Task
import org.example.project.data.TaskType
import kotlin.time.ExperimentalTime
import kotlin.time.Clock

class PhotoCaptureViewModel(
    private val specifics: PlatformSpecifics,
    private val repository: TaskRepository
) : ViewModel() {

    private val _state = MutableStateFlow(PhotoCaptureState())
    val state: StateFlow<PhotoCaptureState> = _state.asStateFlow()

    private var recordingJob: Job? = null

    // --- State Model ---
    data class PhotoCaptureState(
        val imagePath: String? = null,
        val textDescription: String = "",
        val isRecording: Boolean = false,
        val recordingPath: String? = null,
        val durationMs: Long = 0L,
        val recordingProgress: Float = 0f,
        val isPlaying: Boolean = false,
        val playbackProgress: Float = 0f,
        val error: String? = null,
        val currentStep: Step = Step.CAPTURE
    ) {
        enum class Step { CAPTURE, DESCRIBE }

        val isSubmitEnabled: Boolean
            get() = imagePath != null && error == null &&
                    (textDescription.isNotBlank() || (recordingPath != null && durationMs > 0))
    }

    init {
        // Use inherited viewModelScope from MOKO ViewModel
        viewModelScope.launch {
            specifics.getPlaybackProgress().collect { progress ->
                _state.update { it.copy(playbackProgress = progress) }
            }
        }
    }

    // --- Photo Handling ---
    fun onPhotoCaptured(path: String?) {
        if (path != null) {
            _state.update {
                it.copy(
                    imagePath = path,
                    currentStep = PhotoCaptureState.Step.DESCRIBE,
                    error = null
                )
            }
        } else {
            _state.update { it.copy(error = "Photo capture failed.") }
        }
    }

    fun retakePhoto() {
        stopPlayback()
        recordingJob?.cancel()
        _state.update {
            it.copy(
                imagePath = null,
                textDescription = "",
                isRecording = false,
                recordingPath = null,
                durationMs = 0L,
                recordingProgress = 0f,
                isPlaying = false,
                playbackProgress = 0f,
                error = null,
                currentStep = PhotoCaptureState.Step.CAPTURE
            )
        }
    }

    fun updateTextDescription(text: String) {
        _state.update { it.copy(textDescription = text) }
    }

    // --- Recording Logic ---
    fun startRecording() {
        if (_state.value.isRecording) return

        stopPlayback()
        _state.update { it.copy(textDescription = "", recordingPath = null, durationMs = 0L, error = null) }

        val path = specifics.startAudioRecording()
        _state.update { it.copy(isRecording = true, recordingPath = path, error = null) }
    }

    /**
     * Stop recording and validate duration.
     * Returns true if recording is valid (>= 10s), false otherwise.
     */
    fun stopRecording(): Boolean {
        recordingJob?.cancel()
        val duration = specifics.stopAudioRecording()
        val error = if (duration < 10) "Recording too short" else null

        _state.update {
            it.copy(
                isRecording = false,
                durationMs = duration,
                recordingProgress = 0f,
                error = error
            )
        }

        return error == null
    }

    fun handleTooShortRecording() {
        _state.update { it.copy(error = "Recording too short") }
    }

    // --- Playback Logic ---
    fun playRecording() {
        val path = _state.value.recordingPath ?: return
        _state.update { it.copy(isPlaying = true) }
        specifics.startPlayback(path) {
            _state.update { it.copy(isPlaying = false, playbackProgress = 0f) }
        }
    }

    fun pauseRecording() {
        specifics.pausePlayback()
        _state.update { it.copy(isPlaying = false) }
    }

    private fun stopPlayback() {
        specifics.stopPlayback()
        _state.update { it.copy(isPlaying = false, playbackProgress = 0f) }
    }

    override fun onCleared() {
        super.onCleared()
        recordingJob?.cancel()
        stopPlayback()
    }

    // --- Submission ---
    @OptIn(ExperimentalTime::class)
    suspend fun submitTask() {
        val currentState = _state.value
        if (!currentState.isSubmitEnabled || currentState.imagePath == null) return

        val task = Task(
            id = null,
            taskType = TaskType.PHOTO_CAPTURE,
            text = if (currentState.textDescription.isNotBlank()) currentState.textDescription else "Audio Description Provided",
            imageUrl = null,
            imagePath = currentState.imagePath,
            audioPath = currentState.recordingPath,
            durationSec = (currentState.durationMs / 1000).toInt(),
            timestamp = Clock.System.now()
        )

        repository.saveTask(task)
    }
}
