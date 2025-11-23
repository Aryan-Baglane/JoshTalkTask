package org.example.project.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.icerock.moko.mvvm.compose.getViewModel
import dev.icerock.moko.mvvm.compose.viewModelFactory
import org.example.project.TaskRepository
import org.example.project.data.Task
import org.example.project.data.TaskType
import org.example.project.platform.rememberPlatformSpecifics
import org.example.project.storage.getFileStorage
import org.example.project.viewmodel.TaskHistoryViewModel
import kotlin.time.Duration.Companion.seconds
import kotlin.time.ExperimentalTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskHistoryScreen(onBack: () -> Unit) {
    val specifics = rememberPlatformSpecifics()
    val fileStorage = getFileStorage()
    val repository = remember { TaskRepository(fileStorage) }

    val viewModel = getViewModel(
        TaskHistoryViewModel::class,
        viewModelFactory { TaskHistoryViewModel(repository, specifics) }
    )
    val state by viewModel.state.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.loadHistory()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Task History") },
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
                .padding(horizontal = 16.dp)
        ) {
            HistorySummaryHeader(
                totalTasks = state.totalTasks,
                totalDuration = state.totalDurationSeconds
            )

            Text("Tap on the Task Card to review recorded audio", style = MaterialTheme.typography.labelLarge)

            if (state.isLoading) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            } else if (state.error != null) {
                Text(state.error!!, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(16.dp))
            } else if (state.tasks.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No tasks recorded yet.", style = MaterialTheme.typography.titleMedium)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {                    items(state.tasks) { task ->
                        TaskHistoryItem(task, state, viewModel::playTask, viewModel::deleteTask)
                        HorizontalDivider()
                    }
                }
            }
        }
    }
}

@Composable
private fun HistorySummaryHeader(totalTasks: Int, totalDuration: Int) {
    val durationText = totalDuration.seconds.toComponents { hours, minutes, seconds, _ ->
        when {
            hours > 0 -> "${hours}h ${minutes}m ${seconds}s"
            minutes > 0 -> "${minutes}m ${seconds}s"
            else -> "${seconds}s"
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("Total Tasks", style = MaterialTheme.typography.labelMedium)
                Text("$totalTasks", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("Total Duration", style = MaterialTheme.typography.labelMedium)
                Text(durationText, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@OptIn(ExperimentalTime::class)
@Composable
private fun TaskHistoryItem(task: Task, state: TaskHistoryViewModel.TaskHistoryState, onPlay: (String) -> Unit, onDelete: (String) -> Unit) {
    val icon: ImageVector
    val taskName: String
    val previewContent: String

    when (task.taskType) {
        TaskType.TEXT_READING -> {
            icon = Icons.Filled.TextFields
            taskName = "Text Reading"
            previewContent = task.text?.let { if (it.length > 40) it.substring(0, 40) + "..." else it } ?: "No passage recorded"
        }
        TaskType.IMAGE_DESCRIPTION -> {
            icon = Icons.Filled.Description
            taskName = "Image Description"
            previewContent = task.imageUrl?.let { if (it.length > 20) it.substring(0, 20) + "..." else it } ?: "N/A"
        }
        TaskType.PHOTO_CAPTURE -> {
            icon = Icons.Filled.PhotoCamera
            taskName = "Photo Capture"
            previewContent = task.text?.let { if (it.length > 40) "Description: " + it.substring(0, 40) + "..." else "Description: $it" } ?: "Audio description recorded"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onPlay(task.id.toString()) }
            .padding(vertical = 8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = taskName, modifier = Modifier.size(36.dp), tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = "$taskName (ID: ${task.id})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(text = previewContent, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(text = "${task.durationSec}s", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(8.dp))
                    Text(text = "• Submitted: ${task.timestamp?.toString() ?: "N/A"}", style = MaterialTheme.typography.labelSmall)
                }
            }
            IconButton(onClick = { onDelete(task.id.toString()) }) {
                Icon(Icons.Filled.Delete, contentDescription = "Delete Task")
            }
        }

        AnimatedVisibility(visible = state.playingTaskId == task.id.toString()) {
            TaskPlaybackControls(state, onPlay)
        }
    }
}

@Composable
fun TaskPlaybackControls(state: TaskHistoryViewModel.TaskHistoryState, onPlay: (String) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        IconButton(onClick = { onPlay(state.playingTaskId!!) }) {
            Icon(
                imageVector = if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                contentDescription = if (state.isPlaying) "Pause" else "Play"
            )
        }
        Spacer(Modifier.width(8.dp))
        LinearProgressIndicator(progress = { state.playbackProgress }, modifier = Modifier.weight(1f))
    }
}
