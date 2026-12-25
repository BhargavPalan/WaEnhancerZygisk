package com.wmods.wppenhacer.xposed.bridge.service

import java.io.File
import java.io.IOException

/**
 * Restricts bridge file operations to canonical paths inside module-owned roots.
 *
 * Paths are always resolved with [File.getCanonicalFile] before the prefix check so `..`
 * segments and symlinks cannot escape an allowed directory.
 */
internal class BridgePathPolicy(
    roots: Collection<File>,
    private val readOnlyFiles: Collection<File> = emptyList()
) {
    private val rootPaths: List<String> = roots.mapNotNull { canonicalPath(it) }
    private val readOnlyPaths: Set<String> =
        readOnlyFiles.mapNotNull { canonicalPath(it) }.toSet()

    fun resolve(path: String, allowWrite: Boolean): File? {
        if (path.isBlank() || path.indexOf('\u0000') >= 0) return null
        val canonical = runCatching { File(path).canonicalFile }.getOrNull() ?: return null

        if (rootPaths.any { isWithin(canonical.path, it) }) {
            return canonical
        }
        if (!allowWrite && canonical.path in readOnlyPaths) {
            return canonical
        }
        return null
    }

    private fun canonicalPath(file: File): String? =
        try {
            file.canonicalPath
        } catch (_: IOException) {
            null
        }

    private fun isWithin(path: String, root: String): Boolean =
        path == root || path.startsWith(root + File.separator)
}
