package org.example.project.viewmodel

import dev.icerock.moko.mvvm.viewmodel.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.example.project.TaskRepository
import org.example.project.data.Task
import org.example.project.platform.PlatformSpecifics

class TaskHistoryViewModel(
    private val repository: TaskRepository,
    private val specifics: PlatformSpecifics
) : ViewModel() {

    private val _state = MutableStateFlow(TaskHistoryState())
    val state: StateFlow<TaskHistoryState> = _state.asStateFlow()

    data class TaskHistoryState(
        val tasks: List<Task> = emptyList(),
        val totalDurationSeconds: Int = 0,
        val totalTasks: Int = 0,
        val isLoading: Boolean = false,
        val error: String? = null,
        // Playback state
        val playingTaskId: String? = null,
        val isPlaying: Boolean = false,
        val playbackProgress: Float = 0f
    )

    init {
        loadHistory()
        specifics.getPlaybackProgress()
            .onEach { progress ->
                _state.update { it.copy(playbackProgress = progress) }
            }
            .launchIn(viewModelScope)
    }

    fun loadHistory() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }

            try {
                val tasks = repository.getAllTasks()
                val duration = tasks.sumOf { it.durationSec }

                _state.update {
                    it.copy(
                        tasks = tasks,
                        totalTasks = tasks.size,
                        totalDurationSeconds = duration,
                        isLoading = false
                    )
                }
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        error = "Failed to load history: ${e.message}",
                        isLoading = false
                    )
                }
            }
        }
    }

    fun playTask(taskId: String) {
        if (_state.value.playingTaskId == taskId) {
            if (_state.value.isPlaying) {
                pausePlayback()
            } else {
                specifics.resumePlayback()
                _state.update { it.copy(isPlaying = true) }
            }
            return
        }

        viewModelScope.launch {
            repository.getAudioFilePath(taskId)?.let { path ->
                stopPlayback() // Stop any previous playback
                specifics.startPlayback(path) {
                    stopPlayback() // Playback finished
                }
                _state.update { it.copy(playingTaskId = taskId, isPlaying = true, playbackProgress = 0f) }
            }
        }
    }

    fun pausePlayback() {
        specifics.pausePlayback()
        _state.update { it.copy(isPlaying = false) }
    }

    private fun stopPlayback() {
        specifics.stopPlayback()
        _state.update { it.copy(playingTaskId = null, isPlaying = false, playbackProgress = 0f) }
    }

    fun deleteTask(taskId: String) {
        viewModelScope.launch {
            repository.deleteTask(taskId)
            loadHistory()
        }
    }

    override fun onCleared() {
        specifics.stopPlayback()
        super.onCleared()
    }
}