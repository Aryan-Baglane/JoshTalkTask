package org.example.project.data

import kotlinx.datetime.Instant // Changed from kotlin.time.Instant
import kotlinx.serialization.Contextual
import kotlinx.serialization.Serializable
import org.example.project.KotlinTimeInstantSerializer
import kotlin.time.ExperimentalTime

// --- Task History Model ---
// This is the model saved locally using JSON serialization

@Serializable
data class Task @OptIn(ExperimentalTime::class) constructor(
    val id: Long?,
    val taskType: TaskType,
    val text: String?,      // For Text Reading Task (The passage)
    val imageUrl: String?,  // For Image Description Task (URL)
    val imagePath: String?, // For Photo Capture Task (Local Path)
    val audioPath: String?, // Local path to the recorded audio file
    val durationSec: Int,
    @Serializable(with = KotlinTimeInstantSerializer::class)
    val timestamp: kotlin.time.Instant   // ISO 8601 formatted timestamp
)

@Serializable
enum class TaskType {
    TEXT_READING,
    IMAGE_DESCRIPTION,
    PHOTO_CAPTURE
}

// --- API Response Models (Ktor/Serialization) ---
@Serializable
data class ProductResponse(
    val id: Int,
    val title: String,
    val description: String, // This will be the reading passage
    val price: Double,
    val images: List<String>    // Used later for Image Description Task
)