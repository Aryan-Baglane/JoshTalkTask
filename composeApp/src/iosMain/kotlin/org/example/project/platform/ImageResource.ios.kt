package org.example.project.platform

import platform.Foundation.NSURL

/**
 * iOS implementation that creates an `NSURL` object from the path string.
 */
actual fun imageResource(path: String): Any {
    return NSURL.fileURLWithPath(path)
}