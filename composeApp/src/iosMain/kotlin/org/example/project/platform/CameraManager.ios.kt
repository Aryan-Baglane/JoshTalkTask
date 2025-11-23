package org.example.project.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

/**
 * iOS implementation of CameraManager. This is a placeholder.
 * In a real app, you would use a UIViewControllerRepresentable to wrap a UIImagePickerController.
 */
class IOSCameraManager(private val onResult: (String?) -> Unit) : CameraManager {
    override fun launch() {
        // This is a placeholder. In a real app, you would launch the camera here.
        // For now, we'll just return a null result to indicate failure.
        onResult(null)
    }
}

@Composable
actual fun rememberCameraManager(onResult: (String?) -> Unit): CameraManager {
    return remember { IOSCameraManager(onResult) }
}