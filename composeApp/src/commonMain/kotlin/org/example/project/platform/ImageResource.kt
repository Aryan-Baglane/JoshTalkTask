package org.example.project.platform

/**
 * Creates a platform-specific resource object from a file path string that Kamel can understand.
 * On Android, this will be a `java.io.File`.
 * On iOS, this will be an `NSURL`.
 */
expect fun imageResource(path: String): Any