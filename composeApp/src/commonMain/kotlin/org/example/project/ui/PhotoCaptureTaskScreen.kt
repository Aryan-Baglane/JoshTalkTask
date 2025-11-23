package org.example.project.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.animation.core.*
import dev.icerock.moko.mvvm.compose.getViewModel
import dev.icerock.moko.mvvm.compose.viewModelFactory
import io.kamel.image.KamelImage
import io.kamel.image.asyncPainterResource
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.example.project.TaskRepository
import org.example.project.platform.imageResource
import org.example.project.platform.rememberCameraManager
import org.example.project.platform.rememberPlatformSpecifics
import org.example.project.storage.getFileStorage
import org.example.project.viewmodel.PhotoCaptureViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotoCaptureTaskScreen(
    onComplete: () -> Unit,
    onBack: () -> Unit
) {
    val specifics = rememberPlatformSpecifics()
    val fileStorage = getFileStorage()
    val repository = remember { TaskRepository(fileStorage) }

    val viewModel = getViewModel(
        PhotoCaptureViewModel::class,
        viewModelFactory { PhotoCaptureViewModel(specifics, repository) }
    )

    val state by viewModel.state.collectAsState()
    val coroutineScope = rememberCoroutineScope()
    val cameraManager = rememberCameraManager(onResult = viewModel::onPhotoCaptured)

    var shortRecordingMessage by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Photo Task") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            when (state.currentStep) {
                PhotoCaptureViewModel.PhotoCaptureState.Step.CAPTURE -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Capture a photo for the task", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(24.dp))
                        Button(
                            onClick = { cameraManager.launch() },
                            modifier = Modifier.fillMaxWidth(0.6f)
                        ) {
                            Text("Take Photo")
                        }
                        state.error?.let {
                            Spacer(Modifier.height(12.dp))
                            Text(it, color = MaterialTheme.colorScheme.error)
                        }
                    }
                }

                PhotoCaptureViewModel.PhotoCaptureState.Step.DESCRIBE -> {
                    state.imagePath?.let { path ->
                        var kamelError by remember { mutableStateOf<String?>(null) }

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(300.dp),
                            shape = MaterialTheme.shapes.medium,
                            elevation = CardDefaults.cardElevation(8.dp)
                        ) {
                            val resource = asyncPainterResource(data = imageResource(path))
                            KamelImage(
                                resource = resource,
                                contentDescription = "Captured Photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                                onLoading = { Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() } },
                                onFailure = { exception -> kamelError = "Failed to load: ${exception.message}" }
                            )
                        }

                        kamelError?.let {
                            Spacer(Modifier.height(8.dp))
                            Text(it, color = MaterialTheme.colorScheme.error)
                        }

                        Spacer(Modifier.height(16.dp))

                        Button(onClick = { viewModel.retakePhoto() }) {
                            Text("Retake Photo")
                        }
                    }

                    Spacer(Modifier.height(24.dp))


                    // --- Hold-to-Record Mic Feature ---
                    HoldToRecordMic(
                        isRecording = state.isRecording,
                        onStartRecording = viewModel::startRecording,
                        onStopRecording = viewModel::stopRecording,
                        onTooShort = { shortRecordingMessage = "Recording too short" }
                    )

                    shortRecordingMessage?.let {
                        Spacer(Modifier.height(8.dp))
                        Text(it, color = MaterialTheme.colorScheme.error)
                    }

                    AnimatedVisibility(visible = state.durationMs > 0 && !state.isRecording) {
                        PlaybackControls(
                            isPlaying = state.isPlaying,
                            playbackProgress = state.playbackProgress,
                            durationMs = state.durationMs,
                            onPlay = viewModel::playRecording,
                            onPause = viewModel::pauseRecording
                        )
                    }

                    Spacer(Modifier.height(24.dp))

                    // --- Submit Button ---
                    Button(
                        onClick = {
                            coroutineScope.launch {
                                viewModel.submitTask()
                                onComplete()
                            }
                        },
                        enabled = state.isSubmitEnabled,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Submit Task")
                    }

                    Spacer(Modifier.height(12.dp))

                    Text(
                        text = state.error ?: "",
                        color = if (state.error != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
fun HoldToRecordMic(
    isRecording: Boolean,
    onStartRecording: () -> Unit,
    onStopRecording: () -> Unit,
    onTooShort: () -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    val maxDuration = 20f
    val minDuration = 2f

    var recordingSeconds by remember { mutableStateOf(0f) }
    var isHeld by remember { mutableStateOf(false) }
    var job by remember { mutableStateOf<Job?>(null) }

    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(140.dp)) { // Increased container size

        // Circular progress behind mic
        if (isHeld || isRecording) {
            CircularProgressIndicator(
                progress = (recordingSeconds / maxDuration).coerceIn(0f, 1f),
                strokeWidth = 6.dp,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Invisible touch area slightly bigger than mic
        Box(
            modifier = Modifier
                .size(120.dp) // Bigger tap area
                .pointerInput(Unit) {
                    detectTapGestures(
                        onPress = {
                            isHeld = true
                            recordingSeconds = 0f
                            onStartRecording()

                            // Start increment coroutine
                            job = coroutineScope.launch {
                                while (recordingSeconds < maxDuration && isHeld) {
                                    delay(50)
                                    recordingSeconds += 0.05f
                                }
                                if (recordingSeconds >= maxDuration && isHeld) {
                                    isHeld = false
                                    onStopRecording()
                                }
                            }

                            // Wait for finger release
                            tryAwaitRelease()
                            if (isHeld) {
                                isHeld = false
                                job?.cancel()
                                onStopRecording()
                                if (recordingSeconds < minDuration) {
                                    onTooShort()
                                }
                            }
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            // Mic button (fixed size)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(72.dp)
                    .background(MaterialTheme.colorScheme.primary, CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Filled.Mic,
                    contentDescription = "Mic",
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(56.dp)
                )
            }
        }

        // Timer text above mic
        if (isHeld || isRecording) {
            Text(
                text = "${recordingSeconds.toInt()} s",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.align(Alignment.TopCenter)
            )
        }
    }
}
