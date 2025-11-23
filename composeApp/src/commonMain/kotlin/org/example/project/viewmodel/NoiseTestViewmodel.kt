package org.example.project.viewmodel

import dev.icerock.moko.mvvm.viewmodel.ViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.example.project.platform.PlatformSpecifics

import kotlin.time.Duration.Companion.seconds

data class NoiseTestState(
    val currentDb: Int = 0,
    val isTesting: Boolean = false,
    val testStatus: String = "Press 'Start Test' to check ambient noise.",
    val canProceed: Boolean = false,
    val averageDb: Int = 0
)

class NoiseTestViewModel(private val specifics: PlatformSpecifics) : ViewModel() {
    private val _state = MutableStateFlow(NoiseTestState())
    val state: StateFlow<NoiseTestState> = _state.asStateFlow()

    private var noiseJob: Job? = null
    private val readings = mutableListOf<Int>()
    private val REQUIRED_PASS_TIME = 3.seconds
    private val MAX_DB_ALLOWED = 40

    fun startTest() {
        if (_state.value.isTesting) return

        readings.clear()
        _state.update { it.copy(isTesting = true, canProceed = false) }

        noiseJob = viewModelScope.launch {
            var passTimeElapsed = 0.seconds

            // Collect decibel readings from the platform flow
            specifics.getDecibelFlow().collect { db ->
                // Ensure the ViewModel is active before updating UI state
                if (!state.value.isTesting) return@collect

                _state.update { it.copy(currentDb = db) }
                readings.add(db)

                // Calculate average over the last 10 readings for stability
                val average = readings.takeLast(10).average().toInt()
                _state.update { it.copy(averageDb = average) }

                if (db < MAX_DB_ALLOWED) {
                    passTimeElapsed += 0.5.seconds // Increment time below threshold
                } else {
                    passTimeElapsed = 0.seconds // Reset if threshold exceeded
                }

                val status = if (average < MAX_DB_ALLOWED) {
                    "Good to proceed"
                } else {
                    "Please move to a quieter place (Average: ${average} dB)"
                }

                _state.update { it.copy(testStatus = status) }

                if (passTimeElapsed >= REQUIRED_PASS_TIME) {
                    // Success condition met
                    _state.update { it.copy(canProceed = true, isTesting = false) }
                    noiseJob?.cancel()
                }
                delay(500) // Sample rate control
            }
        }
    }

    override fun onCleared() {
        noiseJob?.cancel()
        super.onCleared()
    }
}