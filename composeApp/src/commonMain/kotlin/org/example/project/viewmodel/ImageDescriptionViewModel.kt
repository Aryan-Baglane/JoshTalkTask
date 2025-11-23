package org.example.project.viewmodel

import dev.icerock.moko.mvvm.viewmodel.ViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.example.project.TaskRepository
import org.example.project.data.ApiService
import org.example.project.data.Task
import org.example.project.data.TaskType
import org.example.project.platform.PlatformSpecifics
import kotlin.random.Random
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

class ImageDescriptionViewModel(
    private val specifics: PlatformSpecifics,
    private val apiService: ApiService,
    private val repository: TaskRepository
) : ViewModel() {

    private val _state = MutableStateFlow(ImageDescriptionState())
    val state: StateFlow<ImageDescriptionState> = _state.asStateFlow()
    private var recordingJob: Job? = null

    // --- State Model ---
    data class ImageDescriptionState(
        val imageUrl: String? = null,
        val isRecording: Boolean = false,
        val recordingPath: String? = null,
        val durationMs: Long = 0L,
        val recordingProgress: Float = 0f,
        val isPlaying: Boolean = false,
        val playbackProgress: Float = 0f,
        val error: String? = null,
        val isLoading: Boolean = true
    ) {
        val isSubmitEnabled: Boolean
            get() = recordingPath != null && error == null
    }

    init {
        loadImage()
        viewModelScope.launch {
            specifics.getPlaybackProgress().collect { progress ->
                _state.update { it.copy(playbackProgress = progress) }
            }
        }
    }

    private fun loadImage() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            try {
                val productId = Random.nextInt(1, 30)
                val product = apiService.fetchProduct(productId)
                _state.update {
                    it.copy(imageUrl = product.images.firstOrNull(), isLoading = false)
                }
            } catch (e: Exception) {
                _state.update { it.copy(error = "Failed to load image: ${e.message}", isLoading = false) }
            }
        }
    }

    // --- Recording Logic ---
    @OptIn(ExperimentalTime::class)
    fun startRecording() {
        if (_state.value.isRecording) return

        stopPlayback()
        _state.update { it.copy(recordingPath = null, durationMs = 0L) }

        val path = specifics.startAudioRecording()
        _state.update { it.copy(isRecording = true, recordingPath = path, error = null) }

        recordingJob = viewModelScope.launch {
            val recordingStartTime = Clock.System.now().toEpochMilliseconds()
            val maxDuration = 20_000L // 20 seconds as a Long

            // Correctly use System.currentTimeMillis() for consistent time calculation
            while (Clock.System.now().toEpochMilliseconds() - recordingStartTime < maxDuration) {
                val progress = (Clock.System.now().toEpochMilliseconds() - recordingStartTime) / maxDuration.toFloat()
                _state.update { it.copy(recordingProgress = progress) }
                delay(100)
            }

            if (_state.value.isRecording) {
                stopRecording()
            }
        }
    }

    fun resetRecording() {
        stopPlayback()
        recordingJob?.cancel()
        _state.update {
            it.copy(
                isRecording = false,
                recordingPath = null,
                durationMs = 0L,
                recordingProgress = 0f,
                error = null
            )
        }
    }

    fun stopRecording() {
        recordingJob?.cancel()
        val duration = specifics.stopAudioRecording()
        val error = if (_state.value.recordingPath != null && duration < 2000) "Recording too short (min 2s)." else null

        _state.update { it.copy(isRecording = false, durationMs = duration, recordingProgress = 0f, error = error) }
    }

    fun recordAgain() {
        stopPlayback()
        _state.update { it.copy(recordingPath = null, durationMs = 0L, error = null) }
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
        if (!currentState.isSubmitEnabled || currentState.imageUrl == null) return

        val task = Task(
            id = null, taskType = TaskType.IMAGE_DESCRIPTION,
            text = "Image Description", imageUrl = currentState.imageUrl,
            imagePath = null, audioPath = currentState.recordingPath,
            durationSec = (currentState.durationMs / 1000).toInt(),
            timestamp = Clock.System.now()
        )

        repository.saveTask(task)
    }
}