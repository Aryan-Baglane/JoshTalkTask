package org.example.project.storage

import androidx.compose.runtime.Composable



import android.content.Context

import androidx.compose.ui.platform.LocalContext
import java.io.File
import java.io.IOException

// ----------------------------------------------------------------------
// 1. Composable Dependency Resolver
// ----------------------------------------------------------------------

@Composable
actual fun getFileStorage(): FileStorage {
    val context = LocalContext.current
    return AndroidFileStorage(context)
}

// ----------------------------------------------------------------------
// 2. Android Implementation Class
// ----------------------------------------------------------------------

private const val TASK_FILE_NAME = "task_history.json"

class AndroidFileStorage(private val context: Context) : FileStorage {

    private fun getFile(): File {
        return File(context.filesDir, TASK_FILE_NAME)
    }

    override fun loadFile(): String? {
        val file = getFile()
        return if (file.exists()) {
            try {
                file.readText()
            } catch (e: IOException) {
                null
            }
        } else {
            null
        }
    }

    override fun saveFile(content: String) {
        val file = getFile()
        try {
            file.writeText(content)
        } catch (e: IOException) {
            e.printStackTrace()
            // Handle error logging
        }
    }
}