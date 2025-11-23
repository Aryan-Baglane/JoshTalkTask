package org.example.project.platform

import android.Manifest
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import java.io.File

@Composable
actual fun rememberCameraManager(onResult: (String?) -> Unit): CameraManager {
    val context = LocalContext.current
    var tempUri by remember { mutableStateOf<Uri?>(null) }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
        onResult = { success ->
            if (success) {
                tempUri?.let { uri ->
                    // The camera wrote the image to the temporary content URI.
                    // We now copy that image to a permanent file in our app's cache.
                    val destinationFile = File.createTempFile("captured_photo_", ".jpg", context.cacheDir)
                    context.contentResolver.openInputStream(uri)?.use { inputStream ->
                        destinationFile.outputStream().use { outputStream ->
                            inputStream.copyTo(outputStream)
                        }
                    }
                    // We pass the simple, absolute path to our new file. Kamel will recognize this as a local file.
                    onResult(destinationFile.absolutePath)
                } ?: onResult(null)
            } else {
                onResult(null)
            }
        }
    )

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { isGranted ->
            if (isGranted) {
                // Create a temporary file and get a content URI for it.
                val tempFile = File.createTempFile("photo_", ".jpg", context.cacheDir)
                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.provider",
                    tempFile
                )
                tempUri = uri
                // Launch the camera, telling it to write to our content URI.
                cameraLauncher.launch(uri)
            } else {
                onResult(null) // Permission denied
            }
        }
    )

    return remember(permissionLauncher) {
        object : CameraManager {
            override fun launch() {
                permissionLauncher.launch(Manifest.permission.CAMERA)
            }
        }
    }
}
