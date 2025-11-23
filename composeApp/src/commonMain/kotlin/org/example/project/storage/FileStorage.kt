package org.example.project.storage

import androidx.compose.runtime.Composable

/**
 * Interface defining platform-specific file reading and writing.
 * This will be used to persist the serialized JSON list of tasks.
 */
interface FileStorage {
    /**
     * Loads the entire content of the storage file as a string.
     * Returns null if the file does not exist.
     */
    fun loadFile(): String?

    /**
     * Saves the provided content string to the storage file, overwriting existing data.
     */
    fun saveFile(content: String)
}

// Helper to resolve the FileStorage dependency in Composables
@Composable
expect fun getFileStorage(): FileStorage
