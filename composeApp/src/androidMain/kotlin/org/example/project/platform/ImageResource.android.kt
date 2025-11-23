package org.example.project.platform

import java.io.File

/**
 * Android implementation that creates a `java.io.File` object from the path string.
 */
actual fun imageResource(path: String): Any {
    return File(path)
}