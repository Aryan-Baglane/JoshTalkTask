package org.example.project

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import org.example.project.navigation.Screen
import org.example.project.ui.ImageDescriptionTaskScreen
import org.example.project.ui.StartScreen
import org.example.project.ui.NoiseTestScreen
import org.example.project.ui.PhotoCaptureTaskScreen
import org.example.project.ui.TaskHistoryScreen
import org.example.project.ui.TaskSelectionScreen
import org.example.project.ui.TextReadingTaskScreen

@Composable
fun App(onBack: () -> Unit = {}) {
    MaterialTheme {
        // Simple state to track the current screen
        var currentScreen by remember { mutableStateOf<Screen>(Screen.Start) }

        when (currentScreen) {
            Screen.Start -> StartScreen(
                onNavigate = { screen -> currentScreen = screen },

            )

            Screen.NoiseTest -> NoiseTestScreen(
                onPass = {
                    currentScreen = Screen.TaskSelection
                },
                onBack = {
                    currentScreen = Screen.Start
                }
            )

            // --- Task Selection Screen Implementation ---
            Screen.TaskSelection -> TaskSelectionScreen(
                onNavigate = { screen -> currentScreen = screen },
                onHistory = { currentScreen = Screen.TaskHistory },
                onBack = { currentScreen = Screen.NoiseTest }
            )

            // --- Task Screens (Placeholders for now) ---
            Screen.TextReading -> TextReadingTaskScreen(
                onComplete = {
                    currentScreen = Screen.TaskHistory
                },
                onBack = {
                    currentScreen = Screen.TaskSelection
                }
            )
            Screen.ImageDescription -> ImageDescriptionTaskScreen(
                onComplete = {
                    currentScreen = Screen.TaskHistory
                },
                onBack = { currentScreen = Screen.TaskSelection }

            )
            Screen.PhotoCapture -> PhotoCaptureTaskScreen(
                onComplete = {
                    currentScreen = Screen.TaskHistory
                },
                onBack = {
                    currentScreen = Screen.TaskSelection
                }
            )
            Screen.TaskHistory -> TaskHistoryScreen(onBack = {
                currentScreen = Screen.TaskSelection
            })


            else -> Text("Navigation Error: Screen not found")
        }
    }
}