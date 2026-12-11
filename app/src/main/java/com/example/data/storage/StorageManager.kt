package com.example.data.storage

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.storage.StorageManager as AndroidStorageManager
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.example.model.FileEntry
import com.example.model.FileSortOrder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

data class StoragePermissionState(
    val hasAudioRead: Boolean,
    val hasAllFilesAccess: Boolean,
    val hasNotifications: Boolean,
    val hasVisualizerAudio: Boolean
)

data class StorageRoot(
    val label: String,
    val path: String
)

class StorageManager(private val context: Context) {

    companion object {
        val AUDIO_EXTENSIONS = setOf(
            "mp3", "flac", "wav", "m4a", "aac", "ogg", "opus", "wma", "alac", "aiff", "amr", "3gp"
        )
    }

    fun getPermissionState(): StoragePermissionState {
        val audioPerm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
        val hasAudio = ContextCompat.checkSelfPermission(context, audioPerm) == PackageManager.PERMISSION_GRANTED

        val hasAllFiles = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
        }

        val hasNotif = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

        val hasVisualizer = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        return StoragePermissionState(
            hasAudioRead = hasAudio || hasAllFiles,
            hasAllFilesAccess = hasAllFiles,
            hasNotifications = hasNotif,
            hasVisualizerAudio = hasVisualizer
        )
    }

    fun createAllFilesAccessIntent(): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
                data = Uri.parse("package:${context.packageName}")
            }
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:${context.packageName}")
            }
        }
    }

    fun getStorageRoots(): List<StorageRoot> {
        val roots = mutableListOf<StorageRoot>()
        val primary = Environment.getExternalStorageDirectory()
        if (primary != null && primary.exists()) {
            roots.add(StorageRoot("Internal Storage", primary.absolutePath))
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val sm = context.getSystemService(Context.STORAGE_SERVICE) as? AndroidStorageManager
            sm?.storageVolumes?.forEachIndexed { idx, vol ->
                val dir = vol.directory
                if (dir != null && dir.exists() && roots.none { it.path == dir.absolutePath }) {
                    val desc = vol.getDescription(context)?.takeIf { it.isNotBlank() } ?: "External Storage $idx"
                    roots.add(StorageRoot(desc, dir.absolutePath))
                }
            }
        } else {
            context.getExternalFilesDirs(null).forEachIndexed { idx, appDir ->
                val path = appDir?.absolutePath ?: return@forEachIndexed
                val androidIdx = path.indexOf("/Android/")
                if (androidIdx > 0) {
                    val rootPath = path.substring(0, androidIdx)
                    if (roots.none { it.path == rootPath }) {
                        roots.add(StorageRoot("SD Card $idx", rootPath))
                    }
                }
            }
        }
        return roots
    }

    suspend fun listDirectory(
        directoryPath: String,
        sortOrder: FileSortOrder = FileSortOrder.NAME,
        ascending: Boolean = true,
        audioOnly: Boolean = false
    ): Result<List<FileEntry>> = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(directoryPath)
            if (!dir.exists() || !dir.isDirectory) {
                return@runCatching emptyList()
            }
            val rawFiles = dir.listFiles()?.toList() ?: emptyList()
            val entries = rawFiles
                .filter { !it.name.startsWith(".") }
                .mapNotNull { file ->
                    val ext = file.extension.lowercase()
                    val isAudio = !file.isDirectory && ext in AUDIO_EXTENSIONS
                    if (audioOnly && !file.isDirectory && !isAudio) return@mapNotNull null
                    FileEntry(
                        name = file.name,
                        path = file.absolutePath,
                        isDirectory = file.isDirectory,
                        sizeBytes = if (file.isDirectory) 0L else file.length(),
                        lastModifiedMs = file.lastModified(),
                        extension = ext,
                        isAudio = isAudio,
                        childCount = if (file.isDirectory) file.listFiles()?.size ?: 0 else 0
                    )
                }
            sortEntries(entries, sortOrder, ascending)
        }
    }

    suspend fun searchFiles(
        rootPath: String,
        query: String,
        audioOnly: Boolean = true,
        maxResults: Int = 200
    ): List<FileEntry> = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext emptyList()
        val root = File(rootPath)
        if (!root.exists()) return@withContext emptyList()
        val q = query.trim().lowercase()
        val results = mutableListOf<FileEntry>()
        val stack = ArrayDeque<File>()
        stack.add(root)
        while (stack.isNotEmpty() && results.size < maxResults) {
            val current = stack.removeFirst()
            val children = current.listFiles() ?: continue
            for (child in children) {
                if (child.name.startsWith(".")) continue
                if (child.isDirectory) {
                    if (child.name != "Android") stack.addLast(child)
                    if (!audioOnly && child.name.lowercase().contains(q)) {
                        results.add(
                            FileEntry(
                                name = child.name,
                                path = child.absolutePath,
                                isDirectory = true,
                                sizeBytes = 0L,
                                lastModifiedMs = child.lastModified(),
                                extension = "",
                                isAudio = false,
                                childCount = child.listFiles()?.size ?: 0
                            )
                        )
                    }
                } else {
                    val ext = child.extension.lowercase()
                    val isAudio = ext in AUDIO_EXTENSIONS
                    if ((!audioOnly || isAudio) && child.name.lowercase().contains(q)) {
                        results.add(
                            FileEntry(
                                name = child.name,
                                path = child.absolutePath,
                                isDirectory = false,
                                sizeBytes = child.length(),
                                lastModifiedMs = child.lastModified(),
                                extension = ext,
                                isAudio = isAudio
                            )
                        )
                    }
                }
                if (results.size >= maxResults) break
            }
        }
        results
    }

    suspend fun createFolder(parentPath: String, folderName: String): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val clean = sanitizeFileName(folderName)
            require(clean.isNotEmpty()) { "Folder name cannot be empty" }
            val target = File(parentPath, clean)
            if (!target.exists()) {
                check(target.mkdirs()) { "Unable to create folder (check storage permissions)" }
            }
            target
        }
    }

    suspend fun renameFile(path: String, newName: String): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val source = File(path)
            require(source.exists()) { "File not found" }
            val cleanName = sanitizeFileName(newName)
            require(cleanName.isNotEmpty()) { "Name cannot be empty" }
            val dest = File(source.parentFile, cleanName)
            require(!dest.exists()) { "A file with this name already exists" }
            check(source.renameTo(dest)) { "Rename failed (storage permission may be restricted)" }
            scanPaths(listOf(source.absolutePath, dest.absolutePath))
            dest
        }
    }

    private fun sanitizeFileName(raw: String): String {
        val cleaned = raw.trim().replace("/", "_").replace("\\", "_")
        require(cleaned != "." && cleaned != "..") { "Invalid name: '$cleaned'" }
        return cleaned
    }

    suspend fun deleteFiles(paths: List<String>): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            var deleted = 0
            val affected = mutableListOf<String>()
            paths.forEach { p ->
                val f = File(p)
                if (f.exists()) {
                    val ok = if (f.isDirectory) f.deleteRecursively() else f.delete()
                    if (ok) {
                        deleted++
                        affected.add(p)
                    }
                }
            }
            if (affected.isNotEmpty()) scanPaths(affected)
            deleted
        }
    }

    suspend fun copyFiles(paths: List<String>, targetDirPath: String): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val targetDir = File(targetDirPath)
            require(targetDir.exists() && targetDir.isDirectory) { "Target folder does not exist" }
            val targetCanonical = runCatching { targetDir.canonicalPath }.getOrElse { targetDir.absolutePath }
            var copied = 0
            val newPaths = mutableListOf<String>()
            paths.forEach { srcPath ->
                val src = File(srcPath)
                if (src.exists()) {
                    val srcCanonical = runCatching { src.canonicalPath }.getOrElse { src.absolutePath }
                    if (src.isDirectory && isSameOrDescendant(srcCanonical, targetCanonical)) {
                        throw IllegalArgumentException("Cannot copy folder '${src.name}' into itself or a subfolder")
                    }
                    val dest = uniqueDestination(targetDir, src.name)
                    if (src.isDirectory) {
                        if (src.copyRecursively(dest, overwrite = false)) {
                            copied++
                            newPaths.add(dest.absolutePath)
                        }
                    } else {
                        copySingleFile(src, dest)
                        copied++
                        newPaths.add(dest.absolutePath)
                    }
                }
            }
            if (newPaths.isNotEmpty()) scanPaths(newPaths)
            copied
        }
    }

    suspend fun moveFiles(paths: List<String>, targetDirPath: String): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val targetDir = File(targetDirPath)
            require(targetDir.exists() && targetDir.isDirectory) { "Target folder does not exist" }
            val targetCanonical = runCatching { targetDir.canonicalPath }.getOrElse { targetDir.absolutePath }
            var moved = 0
            val affected = mutableListOf<String>()
            paths.forEach { srcPath ->
                val src = File(srcPath)
                val srcCanonical = runCatching { src.canonicalPath }.getOrElse { src.absolutePath }
                val parentCanonical = src.parentFile?.let { p ->
                    runCatching { p.canonicalPath }.getOrElse { p.absolutePath }
                }
                if (src.exists() && parentCanonical != targetCanonical) {
                    if (src.isDirectory && isSameOrDescendant(srcCanonical, targetCanonical)) {
                        throw IllegalArgumentException("Cannot move folder '${src.name}' into itself or a subfolder")
                    }
                    val dest = uniqueDestination(targetDir, src.name)
                    val renamed = src.renameTo(dest)
                    if (renamed) {
                        moved++
                        affected.add(src.absolutePath)
                        affected.add(dest.absolutePath)
                    } else {
                        if (src.isDirectory) {
                            if (src.copyRecursively(dest, overwrite = false) && src.deleteRecursively()) {
                                moved++
                                affected.add(src.absolutePath)
                                affected.add(dest.absolutePath)
                            }
                        } else {
                            copySingleFile(src, dest)
                            if (src.delete()) {
                                moved++
                                affected.add(src.absolutePath)
                                affected.add(dest.absolutePath)
                            }
                        }
                    }
                }
            }
            if (affected.isNotEmpty()) scanPaths(affected)
            moved
        }
    }

    private fun isSameOrDescendant(parentCanonical: String, candidateCanonical: String): Boolean {
        val normParent = parentCanonical.trimEnd(File.separatorChar)
        val normCandidate = candidateCanonical.trimEnd(File.separatorChar)
        return normCandidate == normParent || normCandidate.startsWith("$normParent${File.separatorChar}")
    }

    private fun copySingleFile(src: File, dest: File) {
        FileInputStream(src).use { input ->
            FileOutputStream(dest).use { output ->
                input.copyTo(output, bufferSize = 32 * 1024)
            }
        }
    }

    private fun uniqueDestination(dir: File, fileName: String): File {
        var candidate = File(dir, fileName)
        if (!candidate.exists()) return candidate
        val base = fileName.substringBeforeLast('.', fileName)
        val ext = fileName.substringAfterLast('.', "")
        var index = 1
        while (candidate.exists()) {
            val name = if (ext.isNotEmpty() && ext != fileName) "${base}_$index.$ext" else "${base}_$index"
            candidate = File(dir, name)
            index++
        }
        return candidate
    }

    private fun sortEntries(
        entries: List<FileEntry>,
        sortOrder: FileSortOrder,
        ascending: Boolean
    ): List<FileEntry> {
        val comparator = when (sortOrder) {
            FileSortOrder.NAME -> compareBy<FileEntry> { !it.isDirectory }.thenBy { it.name.lowercase() }
            FileSortOrder.DATE -> compareBy<FileEntry> { !it.isDirectory }.thenBy { it.lastModifiedMs }
            FileSortOrder.SIZE -> compareBy<FileEntry> { !it.isDirectory }.thenBy { it.sizeBytes }
            FileSortOrder.FORMAT -> compareBy<FileEntry> { !it.isDirectory }.thenBy { it.extension }
                .thenBy { it.name.lowercase() }
        }
        val sorted = entries.sortedWith(comparator)
        return if (ascending) sorted else {
            val dirs = sorted.filter { it.isDirectory }
            val files = sorted.filter { !it.isDirectory }.reversed()
            dirs + files
        }
    }

    fun scanPaths(paths: List<String>) {
        if (paths.isEmpty()) return
        MediaScannerConnection.scanFile(context, paths.toTypedArray(), null, null)
    }
}
