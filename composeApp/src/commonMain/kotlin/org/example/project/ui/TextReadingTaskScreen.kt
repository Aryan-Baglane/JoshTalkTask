package org.example.project.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.icerock.moko.mvvm.compose.getViewModel
import dev.icerock.moko.mvvm.compose.viewModelFactory
import kotlinx.coroutines.launch
import org.example.project.TaskRepository
import org.example.project.data.ApiService
import org.example.project.platform.rememberPlatformSpecifics
import org.example.project.storage.getFileStorage
import org.example.project.viewmodel.TextReadingViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TextReadingTaskScreen(
    onComplete: () -> Unit,
    onBack: () -> Unit
) {
    val specifics = rememberPlatformSpecifics()
    val fileStorage = getFileStorage()
    val apiService = remember { ApiService() }
    val repository = remember { TaskRepository(fileStorage) }

    val viewModel = getViewModel(
        TextReadingViewModel::class,
        viewModelFactory { TextReadingViewModel(specifics, apiService, repository) }
    )
    val state by viewModel.state.collectAsState()
    val coroutineScope = rememberCoroutineScope()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Text Reading Task") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "Read the passage aloud in your native language.",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(vertical = 16.dp)
            )

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.5f)
                    .padding(bottom = 8.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Box(
                    Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(8.dp)
                ) {
                    if (state.isLoading) {
                        CircularProgressIndicator(Modifier.align(Alignment.Center))
                    } else {
                        Text(state.taskText)
                    }
                }
            }

            // --- Hold-to-Record Mic (same as PhotoCaptureTaskScreen) ---
            HoldToRecordMic(
                isRecording = state.isRecording,
                onStartRecording = viewModel::startRecording,
                onStopRecording = viewModel::stopRecording,
                onTooShort = { /* optional: show error or toast */ }
            )

            // --- Playback Controls ---
            AnimatedVisibility(visible = state.durationMs > 0 && !state.isRecording) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    PlaybackControls(
                        isPlaying = state.isPlaying,
                        playbackProgress = state.playbackProgress,
                        durationMs = state.durationMs,
                        onPlay = viewModel::playRecording,
                        onPause = viewModel::pauseRecording
                    )

                    Spacer(Modifier.height(16.dp))

                    Column(horizontalAlignment = Alignment.Start, modifier = Modifier.fillMaxWidth()) {
                        TaskCheckbox("No background noise", state.isNoiseChecked, viewModel::setNoiseChecked)
                        TaskCheckbox("No mistakes while reading", state.isMistakeChecked, viewModel::setMistakeChecked)
                        TaskCheckbox("Beech me koi galti nahi hai", state.isGaltiChecked, viewModel::setGaltiChecked)
                    }

                    Spacer(Modifier.height(16.dp))

                    Row {
                        Button(onClick = viewModel::recordAgain) {
                            Text("Record Again")
                        }
                        Spacer(Modifier.width(16.dp))
                        Button(onClick = {
                            coroutineScope.launch {
                                viewModel.submitTask()
                                onComplete()
                            }
                        }, enabled = state.isSubmitEnabled) {
                            Text("Submit")
                        }
                    }
                }
            }

            state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
fun TaskCheckbox(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable { onCheckedChange(!checked) }.padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = checked, onCheckedChange = onCheckedChange)
        Spacer(Modifier.width(8.dp))
        Text(label)
    }
}
