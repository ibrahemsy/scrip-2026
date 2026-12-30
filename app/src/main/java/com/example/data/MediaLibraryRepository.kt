package com.example.data

import android.content.Context
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

enum class MediaAssetType(val id: String, val labelAr: String) {
    IMAGE("image", "صور"),
    VIDEO("video", "فيديو"),
    AUDIO("audio", "صوت وموسيقى"),
    OTHER("other", "ملفات أخرى");

    companion object {
        fun fromId(id: String): MediaAssetType = entries.firstOrNull { it.id == id } ?: OTHER

        fun fromMimeType(mimeType: String?): MediaAssetType {
            val mime = mimeType.orEmpty().lowercase()
            return when {
                mime.startsWith("image/") -> IMAGE
                mime.startsWith("video/") -> VIDEO
                mime.startsWith("audio/") -> AUDIO
                else -> OTHER
            }
        }
    }
}

data class MediaAsset(
    val id: String,
    val displayName: String,
    val storedFileName: String,
    val localPath: String,
    val mimeType: String,
    val type: MediaAssetType,
    val fileSizeBytes: Long,
    val durationMs: Long?,
    val width: Int?,
    val height: Int?,
    val tags: String,
    val collectionName: String,
    val licenseNote: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long,
) {
    val localUri: Uri get() = Uri.fromFile(File(localPath))
}

@Entity(tableName = "media_assets")
data class MediaAssetEntity(
    @PrimaryKey val id: String,
    val displayName: String,
    val storedFileName: String,
    val localPath: String,
    val mimeType: String,
    val typeId: String,
    val fileSizeBytes: Long,
    val durationMs: Long?,
    val width: Int?,
    val height: Int?,
    val tags: String,
    val collectionName: String,
    val licenseNote: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long,
)

fun MediaAssetEntity.toDomain() = MediaAsset(
    id = id,
    displayName = displayName,
    storedFileName = storedFileName,
    localPath = localPath,
    mimeType = mimeType,
    type = MediaAssetType.fromId(typeId),
    fileSizeBytes = fileSizeBytes,
    durationMs = durationMs,
    width = width,
    height = height,
    tags = tags,
    collectionName = collectionName,
    licenseNote = licenseNote,
    createdAtMillis = createdAtMillis,
    updatedAtMillis = updatedAtMillis,
)

fun MediaAsset.toEntity() = MediaAssetEntity(
    id = id,
    displayName = displayName,
    storedFileName = storedFileName,
    localPath = localPath,
    mimeType = mimeType,
    typeId = type.id,
    fileSizeBytes = fileSizeBytes,
    durationMs = durationMs,
    width = width,
    height = height,
    tags = tags,
    collectionName = collectionName,
    licenseNote = licenseNote,
    createdAtMillis = createdAtMillis,
    updatedAtMillis = updatedAtMillis,
)

@Dao
interface MediaAssetDao {
    @Query("SELECT * FROM media_assets ORDER BY updatedAtMillis DESC")
    fun observeAll(): Flow<List<MediaAssetEntity>>

    @Query("SELECT * FROM media_assets WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): MediaAssetEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(asset: MediaAssetEntity)

    @Query("DELETE FROM media_assets WHERE id = :id")
    suspend fun deleteById(id: String)
}

/**
 * A private, offline-first media library. Every imported document is copied into
 * app-private storage, so its content remains available after the document picker
 * permission or original removable drive is no longer available.
 */
class MediaLibraryRepository(private val context: Context) {
    private val dao = MediaLibraryDatabaseAccessor.dao(context)

    val assets: Flow<List<MediaAsset>> =
        dao.observeAll().map { rows -> rows.map(MediaAssetEntity::toDomain) }

    suspend fun import(uri: Uri): MediaAsset = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val mimeType = resolver.getType(uri).orEmpty().ifBlank { "application/octet-stream" }
        val displayName = resolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME),
            null,
            null,
            null,
        )?.use { cursor ->
            val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (cursor.moveToFirst() && nameIndex >= 0) cursor.getString(nameIndex) else null
        }?.takeIf { it.isNotBlank() } ?: "وسيط مستورد"

        val id = UUID.randomUUID().toString()
        val extension = displayName.substringAfterLast('.', "")
            .takeIf { it.length in 1..8 && it.all(Char::isLetterOrDigit) }
            ?: MimeTypeMap.getSingleton().getExtensionFromMimeType(mimeType)
            ?: "bin"
        val safeExtension = extension.lowercase().replace(Regex("[^a-z0-9]"), "").ifBlank { "bin" }
        val type = MediaAssetType.fromMimeType(mimeType)
        val directory = File(context.filesDir, "media_library/${type.id}").apply { mkdirs() }
        val storedName = "${id}.${safeExtension}"
        val destination = File(directory, storedName)

        try {
            val input = resolver.openInputStream(uri)
                ?: throw IllegalArgumentException("تعذر فتح الملف المحدد.")
            input.use { source -> destination.outputStream().use { sink -> source.copyTo(sink) } }
            require(destination.length() > 0L) { "الملف فارغ أو تعذر نسخه." }

            val dimensions = if (type == MediaAssetType.IMAGE) readImageDimensions(destination) else null
            val mediaInfo = if (type == MediaAssetType.VIDEO || type == MediaAssetType.AUDIO) {
                readMediaMetadata(destination)
            } else null
            val now = System.currentTimeMillis()
            MediaAsset(
                id = id,
                displayName = displayName,
                storedFileName = storedName,
                localPath = destination.absolutePath,
                mimeType = mimeType,
                type = type,
                fileSizeBytes = destination.length(),
                durationMs = mediaInfo?.durationMs,
                width = dimensions?.first ?: mediaInfo?.width,
                height = dimensions?.second ?: mediaInfo?.height,
                tags = "",
                collectionName = "غير مصنف",
                licenseNote = "",
                createdAtMillis = now,
                updatedAtMillis = now,
            ).also { dao.upsert(it.toEntity()) }
        } catch (failure: Exception) {
            destination.delete()
            throw failure
        }
    }

    /** Persist a generated image without depending on a content-provider URI. */
    suspend fun importGeneratedImage(sourceFile: File, displayName: String): MediaAsset = withContext(Dispatchers.IO) {
        require(sourceFile.isFile && sourceFile.length() > 0L) { "ملف الصورة المولّدة غير موجود أو فارغ." }
        val id = UUID.randomUUID().toString()
        val directory = File(context.filesDir, "media_library/image").apply { mkdirs() }
        val storedName = "$id.jpg"
        val destination = File(directory, storedName)
        try {
            sourceFile.inputStream().use { input ->
                destination.outputStream().use { output -> input.copyTo(output) }
            }
            require(destination.length() > 0L) { "تعذر حفظ الصورة المولّدة في مكتبة الوسائط." }
            val dimensions = readImageDimensions(destination)
                ?: throw IllegalArgumentException("تعذر قراءة أبعاد الصورة المولّدة.")
            val now = System.currentTimeMillis()
            MediaAsset(
                id = id,
                displayName = displayName.trim().ifBlank { "صورة مولّدة بالذكاء الاصطناعي" },
                storedFileName = storedName,
                localPath = destination.absolutePath,
                mimeType = "image/jpeg",
                type = MediaAssetType.IMAGE,
                fileSizeBytes = destination.length(),
                durationMs = null,
                width = dimensions.first,
                height = dimensions.second,
                tags = "ذكاء اصطناعي, مولّد",
                collectionName = "صور مولّدة بالذكاء",
                licenseNote = "Generated in-app with AI; review usage rights before publishing.",
                createdAtMillis = now,
                updatedAtMillis = now,
            ).also { dao.upsert(it.toEntity()) }
        } catch (failure: Exception) {
            destination.delete()
            throw failure
        }
    }

    suspend fun updateMetadata(
        id: String,
        displayName: String,
        tags: String,
        collectionName: String,
        licenseNote: String,
    ) = withContext(Dispatchers.IO) {
        val current = dao.getById(id)?.toDomain() ?: return@withContext
        dao.upsert(
            current.copy(
                displayName = displayName.trim().ifBlank { current.displayName },
                tags = tags.trim(),
                collectionName = collectionName.trim().ifBlank { "غير مصنف" },
                licenseNote = licenseNote.trim(),
                updatedAtMillis = System.currentTimeMillis(),
            ).toEntity(),
        )
    }

    suspend fun delete(id: String) = withContext(Dispatchers.IO) {
        val current = dao.getById(id)?.toDomain() ?: return@withContext
        dao.deleteById(id)
        File(current.localPath).delete()
    }

    private fun readImageDimensions(file: File): Pair<Int, Int>? = runCatching {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, options)
        if (options.outWidth > 0 && options.outHeight > 0) options.outWidth to options.outHeight else null
    }.getOrNull()

    private fun readMediaMetadata(file: File): MediaMetadata? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(file.absolutePath)
            MediaMetadata(
                durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull(),
                width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull(),
                height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull(),
            )
        } catch (_: Exception) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    private data class MediaMetadata(val durationMs: Long?, val width: Int?, val height: Int?)
}

/**
 * Keeps the database singleton in StudioDatabase while avoiding a second global
 * database instance for media assets.
 */
private object MediaLibraryDatabaseAccessor {
    fun dao(context: Context): MediaAssetDao = StudioDatabase.getInstance(context).mediaAssetDao()
}
