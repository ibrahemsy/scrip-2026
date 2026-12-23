package com.example.education

import android.content.Context
import android.net.Uri
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.MessageDigest
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.withContext

/**
 * Safely imports the Scrip 2026 media ZIP into app-private storage.
 *
 * The importer accepts the application's generated archive (manifest schema 1.x)
 * and the expanded Python archive (manifest schema 2.x). Imported HTML is stored
 * as data and is never executed by this importer.
 */
object EducationMediaArchiveImporter {

    data class ImportSummary(
        val directory: File,
        val tracks: Int,
        val mediaFiles: Int,
        val archiveEntries: Int,
        val extractedBytes: Long,
    )

    private const val MAX_ENTRIES = 300_000
    private const val MAX_PATH_LENGTH = 512
    private const val MAX_PATH_SEGMENTS = 12
    private const val MAX_ENTRY_BYTES = 64L * 1024L * 1024L
    private const val MAX_TOTAL_BYTES = 2L * 1024L * 1024L * 1024L
    private const val MAX_MEDIA_FILES = 250_000
    private const val MAX_MANIFEST_BYTES = 2L * 1024L * 1024L
    private const val MIN_FREE_SPACE_BYTES = 16L * 1024L * 1024L
    private val trackIdPattern = Regex("^[0-9]{2}-[0-9]{3}$")
    private val allowedExtensions = setOf("svg", "glb", "html", "json", "jsonl", "md")

    suspend fun importFrom(
        context: Context,
        source: Uri,
        destinationRoot: File = File(context.filesDir, "generated-media/imported"),
    ): ImportSummary = withContext(Dispatchers.IO) {
        val job = currentCoroutineContext()[kotlinx.coroutines.Job]
        val input = context.contentResolver.openInputStream(source)
            ?: throw IOException("Android could not open the selected ZIP archive.")
        input.use {
            importArchive(it, destinationRoot) {
                if (job?.isActive == false) {
                    throw kotlinx.coroutines.CancellationException("Archive import was cancelled.")
                }
            }
        }
    }

    internal fun importArchive(
        input: InputStream,
        destinationRoot: File,
        checkActive: () -> Unit = {},
    ): ImportSummary {
        var staging: File? = null
        try {
            require(destinationRoot.exists() || destinationRoot.mkdirs()) {
                "Cannot create the import destination directory."
            }
            require(destinationRoot.isDirectory && destinationRoot.canWrite()) {
                "The import destination is not writable."
            }

            val stagingDirectory = createStagingDirectory(destinationRoot)
            staging = stagingDirectory
            val seenPaths = HashSet<String>()
            val trackIds = HashSet<String>()
            var archiveEntries = 0
            var extractedBytes = 0L
            var mediaFiles = 0
            var drawingFiles = 0
            var modelFiles = 0
            var animationFiles = 0
            var simulationFiles = 0
            var manifestBytes: ByteArray? = null

            ZipInputStream(input.buffered()).use { zip ->
                val buffer = ByteArray(64 * 1024)
                while (true) {
                    checkActive()
                    val entry = zip.nextEntry ?: break
                    archiveEntries += 1
                    require(archiveEntries <= MAX_ENTRIES) {
                        "The archive contains too many entries (limit: $MAX_ENTRIES)."
                    }

                    val safePath = validateEntryPath(entry.name, entry.isDirectory)
                    require(seenPaths.add(safePath)) {
                        "The archive contains a duplicate path: $safePath"
                    }

                    val target = File(stagingDirectory, safePath.replace('/', File.separatorChar))
                    require(isInsideDirectory(target, stagingDirectory)) {
                        "The archive contains a path outside its destination."
                    }

                    if (entry.isDirectory) {
                        require(target.exists() || target.mkdirs()) {
                            "Cannot create an archive directory: $safePath"
                        }
                        zip.closeEntry()
                        continue
                    }

                    val extension = safePath.substringAfterLast('.', "").lowercase(Locale.ROOT)
                    require(extension in allowedExtensions) {
                        "Unsupported file type in archive: $safePath"
                    }
                    val parent = target.parentFile
                    require(parent != null && (parent.exists() || parent.mkdirs())) {
                        "Cannot create the parent directory for: $safePath"
                    }
                    require(!target.exists()) { "The archive tries to overwrite a path: $safePath" }

                    val isManifest = safePath == "manifest.json"
                    require(!isManifest || manifestBytes == null) {
                        "The archive contains multiple manifest files."
                    }
                    val manifestBuffer = if (isManifest) java.io.ByteArrayOutputStream() else null
                    val glbHeader = if (extension == "glb") ByteArray(12) else null
                    var glbHeaderBytes = 0
                    var entryBytes = 0L

                    FileOutputStream(target).buffered().use { output ->
                        while (true) {
                            checkActive()
                            val read = zip.read(buffer)
                            if (read < 0) break
                            if (read == 0) continue

                            entryBytes += read.toLong()
                            extractedBytes += read.toLong()
                            require(entryBytes <= MAX_ENTRY_BYTES) {
                                "Archive entry exceeds the per-file size limit: $safePath"
                            }
                            require(extractedBytes <= MAX_TOTAL_BYTES) {
                                "The archive exceeds the total extracted-size limit."
                            }
                            val available = destinationRoot.usableSpace
                            require(available <= 0L || available >= read.toLong() + MIN_FREE_SPACE_BYTES) {
                                "Not enough free storage to safely import this archive."
                            }

                            if (manifestBuffer != null) {
                                require(entryBytes <= MAX_MANIFEST_BYTES) {
                                    "manifest.json is unexpectedly large."
                                }
                                manifestBuffer.write(buffer, 0, read)
                            }
                            if (glbHeader != null && glbHeaderBytes < glbHeader.size) {
                                val copyLength = minOf(read, glbHeader.size - glbHeaderBytes)
                                System.arraycopy(buffer, 0, glbHeader, glbHeaderBytes, copyLength)
                                glbHeaderBytes += copyLength
                            }
                            output.write(buffer, 0, read)
                        }
                    }
                    zip.closeEntry()

                    if (glbHeader != null) {
                        validateGlbHeader(safePath, glbHeader, glbHeaderBytes, entryBytes)
                    }
                    if (manifestBuffer != null) {
                        manifestBytes = manifestBuffer.toByteArray()
                    }

                    val segments = safePath.split('/')
                    val trackSegment = segments.firstOrNull { trackIdPattern.matches(it) }
                    if (trackSegment != null) trackIds += trackSegment

                    when {
                        segments.contains("drawings") && extension == "svg" -> {
                            mediaFiles += 1
                            drawingFiles += 1
                        }
                        segments.contains("models-3d") && extension == "glb" -> {
                            mediaFiles += 1
                            modelFiles += 1
                        }
                        segments.contains("animations") && extension == "html" -> {
                            mediaFiles += 1
                            animationFiles += 1
                        }
                        segments.contains("simulations") && extension == "html" -> {
                            mediaFiles += 1
                            simulationFiles += 1
                        }
                    }
                }
            }

            val manifest = manifestBytes?.let { bytes ->
                org.json.JSONObject(bytes.toString(Charsets.UTF_8))
            } ?: throw IOException("This ZIP does not contain a root manifest.json file.")

            val expectedTracks = manifest.optInt("tracks", -1)
            val expectedMediaFiles = manifest.optInt("totalMediaFiles", -1)
            require(expectedTracks in 1..10_000) {
                "manifest.json has an invalid track count."
            }
            require(expectedMediaFiles in 1..MAX_MEDIA_FILES) {
                "manifest.json has an invalid media-file count."
            }
            require(trackIds.size == expectedTracks) {
                "Track count mismatch: manifest expects $expectedTracks but the archive contains ${trackIds.size}."
            }
            require(mediaFiles == expectedMediaFiles) {
                "Media count mismatch: manifest expects $expectedMediaFiles but the archive contains $mediaFiles."
            }

            val expectedArchiveEntries = manifest.optInt("totalArchiveEntries", -1)
            require(expectedArchiveEntries < 0 || expectedArchiveEntries == archiveEntries) {
                "Archive entry count does not match manifest.json."
            }

            val pythonMediaFiles = manifest.optJSONObject("mediaFiles")
            if (pythonMediaFiles != null) {
                require(pythonMediaFiles.optInt("drawings", drawingFiles) == drawingFiles) {
                    "Drawing count does not match manifest.json."
                }
                require(pythonMediaFiles.optInt("models3d", modelFiles) == modelFiles) {
                    "3D model count does not match manifest.json."
                }
                require(pythonMediaFiles.optInt("animations", animationFiles) == animationFiles) {
                    "Animation count does not match manifest.json."
                }
                require(pythonMediaFiles.optInt("simulations", simulationFiles) == simulationFiles) {
                    "Simulation count does not match manifest.json."
                }
            } else {
                require(manifest.optInt("drawingsSvg", drawingFiles) == drawingFiles) {
                    "Drawing count does not match manifest.json."
                }
                require(manifest.optInt("models3dGlb", modelFiles) == modelFiles) {
                    "3D model count does not match manifest.json."
                }
                require(manifest.optInt("animationsHtml", animationFiles) == animationFiles) {
                    "Animation count does not match manifest.json."
                }
                require(manifest.optInt("simulationsHtml", simulationFiles) == simulationFiles) {
                    "Simulation count does not match manifest.json."
                }
            }

            verifyAssetIndex(stagingDirectory, manifest)
            val finalDirectory = createFinalDirectory(destinationRoot)
            require(stagingDirectory.renameTo(finalDirectory)) {
                "The archive passed validation, but the final import folder could not be created."
            }
            staging = null

            return ImportSummary(
                directory = finalDirectory,
                tracks = expectedTracks,
                mediaFiles = mediaFiles,
                archiveEntries = archiveEntries,
                extractedBytes = extractedBytes,
            )
        } catch (error: Exception) {
            staging?.deleteRecursively()
            throw error
        }
    }

    internal fun validateEntryPath(name: String, isDirectory: Boolean): String {
        require(name.isNotBlank() && name.length <= MAX_PATH_LENGTH) {
            "The archive contains an empty or overlong path."
        }
        require(!name.startsWith('/') && !name.startsWith('\\') && !name.contains('\\')) {
            "Absolute paths and backslashes are not allowed in ZIP entries."
        }
        require(!name.contains('\u0000') && !name.contains(':')) {
            "The archive contains an invalid path character."
        }

        val path = if (isDirectory) name.removeSuffix("/") else name
        val segments = path.split('/')
        require(segments.isNotEmpty() && segments.size <= MAX_PATH_SEGMENTS) {
            "The archive path has too many levels."
        }
        require(segments.all { segment ->
            segment.isNotBlank() && segment != "." && segment != ".." &&
                !segment.startsWith(".") && segment.none { Character.isISOControl(it) }
        }) {
            "The archive contains an unsafe path segment."
        }
        return segments.joinToString("/")
    }

    private fun isInsideDirectory(target: File, root: File): Boolean {
        val rootPath = root.canonicalFile.path + File.separator
        return target.canonicalFile.path.startsWith(rootPath)
    }

    private fun createStagingDirectory(root: File): File {
        repeat(10) { attempt ->
            val folder = File(root, ".importing-${System.currentTimeMillis()}-$attempt")
            if (folder.mkdir()) return folder
        }
        throw IOException("Cannot create a temporary import folder.")
    }

    private fun createFinalDirectory(root: File): File {
        repeat(100) { attempt ->
            val suffix = if (attempt == 0) "" else "-$attempt"
            val folder = File(root, "imported-${System.currentTimeMillis()}$suffix")
            if (!folder.exists()) return folder
        }
        throw IOException("Cannot choose a unique imported-library folder.")
    }

    private fun validateGlbHeader(path: String, header: ByteArray, headerBytes: Int, actualSize: Long) {
        require(headerBytes == 12) { "The GLB file is truncated: $path" }
        val buffer = ByteBuffer.wrap(header).order(ByteOrder.LITTLE_ENDIAN)
        val magic = buffer.int
        val version = buffer.int
        val declaredSize = buffer.int.toLong() and 0xFFFF_FFFFL
        require(actualSize >= 28L && magic == 0x46546C67 && version == 2 && declaredSize == actualSize) {
            "The GLB file has an invalid glTF 2.0 header: $path"
        }
    }

    private fun verifyAssetIndex(root: File, manifest: org.json.JSONObject) {
        val assetIndex = manifest.optJSONObject("assetIndex") ?: return
        val relativePath = assetIndex.optString("path", "file-index.jsonl")
        require(relativePath == "file-index.jsonl") {
            "The manifest references an unsupported asset-index path."
        }
        val indexFile = File(root, relativePath)
        require(indexFile.isFile) { "The archive is missing file-index.jsonl." }

        val expectedHash = assetIndex.optString("sha256")
        if (expectedHash.isNotBlank()) {
            val actualHash = sha256(indexFile)
            require(actualHash.equals(expectedHash, ignoreCase = true)) {
                "The file-index.jsonl SHA-256 checksum is invalid."
            }
        }

        val expectedLines = assetIndex.optInt("entries", -1)
        if (expectedLines >= 0) {
            val actualLines = indexFile.bufferedReader(Charsets.UTF_8).useLines { lines ->
                lines.count { it.isNotBlank() }
            }
            require(actualLines == expectedLines) {
                "The file-index.jsonl entry count is invalid."
            }
        }
    }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        FileInputStream(file).buffered().use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                if (read > 0) digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { byte ->
            "%02x".format(Locale.ROOT, byte.toInt() and 0xFF)
        }
    }
}
