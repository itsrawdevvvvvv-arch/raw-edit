package com.rawedit.core.plugins

import android.os.Environment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class DiscoveredPackageFile(
    val file: File,
    val extension: String,
    val sourceFolder: String
)

/**
 * Scans standard Android Download, Documents/RawEdit, Documents/Keyflaw, and Telegram folders
 * for .kfpack, .kfplug, .rawplug, and .kfpreset packages.
 */
object PluginStorageScanner {
    private val supportedExts = setOf("kfpack", "kfplug", "rawplug", "kfpreset")

    suspend fun scanDeviceStorage(extraDirs: List<File> = emptyList()): List<DiscoveredPackageFile> =
        withContext(Dispatchers.IO) {
            val candidates = linkedSetOf<File>()
            runCatching {
                val extRoot = Environment.getExternalStorageDirectory()
                candidates += File(extRoot, "Download")
                candidates += File(extRoot, "Download/Telegram")
                candidates += File(extRoot, "Documents/RawEdit")
                candidates += File(extRoot, "Documents/Keyflaw")
                candidates += File(extRoot, "Documents/Keyflaw/Effects")
                candidates += File(extRoot, "Telegram/Telegram Documents")
            }
            candidates.addAll(extraDirs)

            val found = mutableListOf<DiscoveredPackageFile>()
            for (dir in candidates) {
                if (!dir.exists() || !dir.isDirectory || !dir.canRead()) continue
                dir.walkTopDown()
                    .maxDepth(3)
                    .filter { it.isFile && it.extension.lowercase() in supportedExts }
                    .forEach { file ->
                        found += DiscoveredPackageFile(
                            file = file,
                            extension = ".${file.extension.lowercase()}",
                            sourceFolder = dir.name
                        )
                    }
            }
            found.distinctBy { it.file.absolutePath }.sortedBy { it.file.name }
        }
}
