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

class TextReadingViewModel(
    private val specifics: PlatformSpecifics,
    private val apiService: ApiService,
    private val repository: TaskRepository
) : ViewModel() {

    private val _state = MutableStateFlow(TextReadingState())
    val state: StateFlow<TextReadingState> = _state.asStateFlow()
    private var recordingJob: Job? = null

    data class TextReadingState(
        val taskText: String = "Loading passage...",
        val isRecording: Boolean = false,
        val recordingPath: String? = null,
        val durationMs: Long = 0L,
        val recordingProgress: Float = 0f,
        val isPlaying: Boolean = false,
        val playbackProgress: Float = 0f,
        val error: String? = null,
        val isNoiseChecked: Boolean = false,
        val isMistakeChecked: Boolean = false,
        val isGaltiChecked: Boolean = false,
        val isLoading: Boolean = true
    ) {
        val isSubmitEnabled: Boolean
            get() = recordingPath != null && error == null && isNoiseChecked && isMistakeChecked && isGaltiChecked
    }

    init {
        loadReadingPassage()
        viewModelScope.launch {
            specifics.getPlaybackProgress().collect { progress ->
                _state.update { it.copy(playbackProgress = progress) }
            }
        }
    }

    private fun loadReadingPassage() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            try {
                val productId = Random.nextInt(1, 30)
                val product = apiService.fetchProduct(productId)
                _state.update { it.copy(taskText = product.description, isLoading = false) }
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        taskText = "Failed to load reading passage. Please try again later.",
                        error = "Network error: ${e.message}",
                        isLoading = false
                    )
                }
            }
        }
    }

    @OptIn(ExperimentalTime::class)
    fun startRecording() {
        if (_state.value.isRecording) return

        stopPlayback()
        _state.update { it.copy(recordingPath = null, durationMs = 0L, isNoiseChecked = false, isMistakeChecked = false, isGaltiChecked = false) }

        val path = specifics.startAudioRecording()
        _state.update { it.copy(isRecording = true, recordingPath = path, error = null) }

        recordingJob = viewModelScope.launch {
            val recordingStartTime = Clock.System.now().toEpochMilliseconds()
            val maxDuration = 20_000L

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

    fun stopRecording() {
        recordingJob?.cancel()
        val duration = specifics.stopAudioRecording()
        val error = if (_state.value.recordingPath != null && duration < 2000) "Recording too short (min 2s)." else null

        _state.update {
            it.copy(isRecording = false, durationMs = duration, recordingProgress = 0f, error = error)
        }
    }

    fun recordAgain() {
        stopPlayback()
        _state.update {
            it.copy(
                recordingPath = null, durationMs = 0L, error = null,
                isNoiseChecked = false, isMistakeChecked = false, isGaltiChecked = false
            )
        }
    }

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

    fun setNoiseChecked(checked: Boolean) { _state.update { it.copy(isNoiseChecked = checked) } }
    fun setMistakeChecked(checked: Boolean) { _state.update { it.copy(isMistakeChecked = checked) } }
    fun setGaltiChecked(checked: Boolean) { _state.update { it.copy(isGaltiChecked = checked) } }

    @OptIn(ExperimentalTime::class)
    fun submitTask() {
        val currentState = _state.value
        if (!currentState.isSubmitEnabled) return

        val task = Task(
            id = null, taskType = TaskType.TEXT_READING,
            text = currentState.taskText, imageUrl = null, imagePath = null,
            audioPath = currentState.recordingPath, durationSec = (currentState.durationMs / 1000).toInt(),
            timestamp = kotlin.time.Clock.System.now(),
        )
        repository.saveTask(task)
    }
}