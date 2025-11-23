package org.example.project.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import dev.icerock.moko.mvvm.compose.getViewModel
import dev.icerock.moko.mvvm.compose.viewModelFactory
import io.kamel.image.KamelImage
import io.kamel.image.asyncPainterResource
import kotlinx.coroutines.launch
import org.example.project.TaskRepository
import org.example.project.data.ApiService
import org.example.project.platform.rememberPlatformSpecifics
import org.example.project.storage.getFileStorage
import org.example.project.viewmodel.ImageDescriptionViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImageDescriptionTaskScreen(
    onComplete: () -> Unit,
    onBack: () -> Unit
) {
    val specifics = rememberPlatformSpecifics()
    val fileStorage = getFileStorage()
    val apiService = remember { ApiService() }
    val repository = remember { TaskRepository(fileStorage) }

    val viewModel = getViewModel(
        ImageDescriptionViewModel::class,
        viewModelFactory { ImageDescriptionViewModel(specifics, apiService, repository) }
    )
    val state by viewModel.state.collectAsState()
    val coroutineScope = rememberCoroutineScope()
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Image Description Task") },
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
                "Describe what you see in your native language.",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(vertical = 16.dp)
            )

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.3f)
                    .padding(bottom = 8.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxSize()
                ) {
                    if (state.isLoading) {
                        CircularProgressIndicator()
                    } else if (state.imageUrl != null) {
                        val imageResource = asyncPainterResource(data = state.imageUrl!!)
                        KamelImage(
                            resource = imageResource,
                            contentDescription = "Image to describe",
                            modifier = Modifier.scale(0.6f)
                        )
                    } else {
                        Text(state.error ?: "Failed to load image.", color = MaterialTheme.colorScheme.error)
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // --- Hold-to-Record Mic ---
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .wrapContentSize(Alignment.Center),
                contentAlignment = Alignment.Center
            ) {
                // Progress bar above mic while recording
                if (state.isRecording) {
                    LinearProgressIndicator(
                        progress = state.recordingProgress,
                        modifier = Modifier
                            .fillMaxWidth(0.8f)
                            .height(4.dp)
                            .align(Alignment.TopCenter)
                    )
                }

                // Mic button (always visible)
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onPress = {
                                    errorMessage = null
                                    viewModel.startRecording()
                                    val released = tryAwaitRelease()
                                    viewModel.stopRecording()

                                    val durationSec = state.durationMs / 1000
                                    when {
                                        durationSec < 10 -> {
                                            errorMessage = "Recording too short (min 10 s)."
                                            viewModel.resetRecording()
                                        }
                                        durationSec > 20 -> {
                                            errorMessage = "Recording too long (max 20 s)."
                                            viewModel.resetRecording()
                                        }
                                    }
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Mic,
                        contentDescription = "Hold to record",
                        tint = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            errorMessage?.let {
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            // --- Playback & Submit ---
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

                    Row {
                        Button(onClick = viewModel::recordAgain) {
                            Text("Record Again")
                        }
                        Spacer(Modifier.width(16.dp))
                        Button(
                            onClick = {
                                coroutineScope.launch {
                                    viewModel.submitTask()
                                    onComplete()
                                }
                            },
                            enabled = state.isSubmitEnabled
                        ) {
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
