package org.example.project

import kotlinx.datetime.Instant
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.contextual
import org.example.project.data.Task
import org.example.project.storage.FileStorage
import kotlin.time.ExperimentalTime

/**
 * Repository for handling local persistence of tasks using JSON file storage.
 */
class TaskRepository(private val fileStorage: FileStorage) {

    @OptIn(ExperimentalTime::class)
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        serializersModule = SerializersModule {

        }
    }

    /**
     * Saves a new task to the local history file.
     */
    @OptIn(ExperimentalTime::class)
    fun saveTask(newTask: Task) {
        val currentTasks = getAllTasks().toMutableList()
        // Simple way to auto-increment ID for history display purposes
        val newId = (currentTasks.maxOfOrNull { it.id ?: 0 } ?: 0) + 1

        val taskToSave = newTask.copy(id = newId)
        currentTasks.add(0, taskToSave) // Add new task to the start of the list

        val content = json.encodeToString(currentTasks)
        fileStorage.saveFile(content)
    }

    /**
     * Loads all tasks from the local history file.
     */
    fun getAllTasks(): List<Task> {
        val jsonString = fileStorage.loadFile()
        return if (jsonString != null) {
            try {
                json.decodeFromString<List<Task>>(jsonString)
            } catch (e: Exception) {
                // File corruption or empty file
                emptyList()
            }
        } else {
            emptyList()
        }
    }

    /**
     * Gets the audio file path for a given task ID.
     */
    fun getAudioFilePath(taskId: String): String? {
        val tasks = getAllTasks()
        val task = tasks.find { it.id.toString() == taskId }
        return task?.audioPath
    }

    /**
     * Deletes a task from the local history file.
     */
    fun deleteTask(taskId: String) {
        val currentTasks = getAllTasks().toMutableList()
        currentTasks.removeAll { it.id.toString() == taskId }
        val content = json.encodeToString(currentTasks)
        fileStorage.saveFile(content)
    }
}
