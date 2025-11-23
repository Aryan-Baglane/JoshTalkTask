package org.example.project.navigation

sealed class Screen(val route: String) {
    data object Start : Screen("start_screen")
    data object NoiseTest : Screen("noise_test_screen")
    data object TaskSelection : Screen("task_selection_screen")
    data object TextReading : Screen("text_reading_screen")
    data object ImageDescription : Screen("image_description_screen")
    data object PhotoCapture : Screen("photo_capture_screen")
    data object TaskHistory : Screen("task_history_screen")
}