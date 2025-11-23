package org.example.project.platform

import androidx.compose.runtime.Composable

/**
 * An expect interface for a Composable that provides camera functionality.
 */
@Composable
expect fun rememberCameraManager(onResult: (String?) -> Unit): CameraManager

/**
 * Interface for a camera manager that can launch the device camera.
 */
interface CameraManager {
    fun launch()
}
