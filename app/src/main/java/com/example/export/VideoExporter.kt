package com.example.export

import android.content.ContentValues
import android.content.Context
import android.graphics.Color
import android.graphics.PorterDuff
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import com.example.drawing.WhiteboardRenderer
import com.example.model.WhiteboardProject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import kotlin.coroutines.coroutineContext

private const val TAG = "VideoExporter"
private const val VIDEO_WIDTH = 1280
private const val VIDEO_HEIGHT = 720
private const val VIDEO_FPS = 24
private const val VIDEO_BITRATE = 3_200_000
private const val MIME_TYPE = MediaFormat.MIMETYPE_VIDEO_AVC

data class ExportResult(
    val uri: Uri,
    val displayName: String,
    val hasAudio: Boolean = false,
    val fileSizeBytes: Long = 0L,
    val durationMs: Long = 0L,
    val codecLabel: String = "H.264",
)

class VideoExporter(private val context: Context) {

    suspend fun exportProjectToMp4(
        project: WhiteboardProject,
        onProgress: (progress: Float, sceneIndex: Int, totalScenes: Int) -> Unit,
    ): ExportResult = withContext(Dispatchers.Default) {
        if (project.scenes.isEmpty()) {
            throw IllegalArgumentException("لا توجد مشاهد للتصدير.")
        }

        val renderer = WhiteboardRenderer(context)
        val safeName = project.title
            .replace(Regex("[\\\\/:*?\"<>|]"), "_")
            .trim()
            .ifBlank { "qalam_video" }
            .take(40)
        val displayName = "${safeName}_${System.currentTimeMillis() / 1000}.mp4"
        val tempFile = File(context.cacheDir, displayName)

        var encoder: MediaCodec? = null
        var muxer: MediaMuxer? = null
        var muxerStarted = false
        var trackIndex = -1

        try {
            val format = MediaFormat.createVideoFormat(MIME_TYPE, VIDEO_WIDTH, VIDEO_HEIGHT).apply {
                setInteger(
                    MediaFormat.KEY_COLOR_FORMAT,
                    MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface,
                )
                setInteger(MediaFormat.KEY_BIT_RATE, VIDEO_BITRATE)
                setInteger(MediaFormat.KEY_FRAME_RATE, VIDEO_FPS)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
            }

            val activeEncoder = MediaCodec.createEncoderByType(MIME_TYPE)
            encoder = activeEncoder
            activeEncoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            val inputSurface = activeEncoder.createInputSurface()
            activeEncoder.start()

            val activeMuxer = MediaMuxer(tempFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            muxer = activeMuxer
            val bufferInfo = MediaCodec.BufferInfo()

            val totalFrames = project.scenes.sumOf { (it.durationSeconds.coerceIn(3, 15) * VIDEO_FPS) }
            var globalFrame = 0

            fun drainEncoder(endOfStream: Boolean) {
                if (endOfStream) {
                    activeEncoder.signalEndOfInputStream()
                }
                while (true) {
                    val status = activeEncoder.dequeueOutputBuffer(bufferInfo, 10_000L)
                    when {
                        status == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                            if (!endOfStream) break
                        }
                        status == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            if (muxerStarted) throw IllegalStateException("Format changed twice")
                            trackIndex = activeMuxer.addTrack(activeEncoder.outputFormat)
                            activeMuxer.start()
                            muxerStarted = true
                        }
                        status >= 0 -> {
                            val outBuf = activeEncoder.getOutputBuffer(status)
                            if (outBuf != null && bufferInfo.size > 0 && muxerStarted) {
                                if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0) {
                                    outBuf.position(bufferInfo.offset)
                                    outBuf.limit(bufferInfo.offset + bufferInfo.size)
                                    activeMuxer.writeSampleData(trackIndex, outBuf, bufferInfo)
                                }
                            }
                            activeEncoder.releaseOutputBuffer(status, false)
                            if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                                break
                            }
                        }
                    }
                }
            }

            for ((sceneIdx, scene) in project.scenes.withIndex()) {
                val sceneFrames = scene.durationSeconds.coerceIn(3, 15) * VIDEO_FPS
                for (f in 0 until sceneFrames) {
                    coroutineContext.ensureActive()
                    val progressInScene = f.toFloat() / (sceneFrames - 1).coerceAtLeast(1)

                    val canvas = inputSurface.lockCanvas(null)
                    try {
                        canvas.drawColor(Color.WHITE, PorterDuff.Mode.SRC)
                        renderer.drawSceneFrame(
                            canvas = canvas,
                            width = VIDEO_WIDTH.toFloat(),
                            height = VIDEO_HEIGHT.toFloat(),
                            scene = scene,
                            sceneIndex = sceneIdx,
                            totalScenes = project.scenes.size,
                            progress = progressInScene,
                            boardTheme = project.boardTheme,
                            fontStyle = project.fontStyle,
                            showHand = project.showHand,
                            projectTitle = project.title,
                        )
                    } finally {
                        inputSurface.unlockCanvasAndPost(canvas)
                    }

                    drainEncoder(endOfStream = false)
                    globalFrame++
                    if (globalFrame % 4 == 0 || globalFrame == totalFrames) {
                        onProgress(globalFrame.toFloat() / totalFrames.coerceAtLeast(1), sceneIdx, project.scenes.size)
                    }
                }
            }

            drainEncoder(endOfStream = true)
            inputSurface.release()

            if (muxerStarted) {
                activeMuxer.stop()
                muxerStarted = false
            }
            activeMuxer.release()
            muxer = null
            activeEncoder.stop()
            activeEncoder.release()
            encoder = null

            val savedUri = saveTempFileToMediaStore(tempFile, displayName)
            tempFile.delete()
            ExportResult(uri = savedUri, displayName = displayName)
        } catch (e: CancellationException) {
            tempFile.delete()
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "MP4 export failed", e)
            tempFile.delete()
            throw e
        } finally {
            try {
                encoder?.stop()
            } catch (_: Exception) {
            }
            try {
                encoder?.release()
            } catch (_: Exception) {
            }
            try {
                if (muxerStarted) muxer?.stop()
            } catch (_: Exception) {
            }
            try {
                muxer?.release()
            } catch (_: Exception) {
            }
        }
    }

    private fun saveTempFileToMediaStore(tempFile: File, displayName: String): Uri {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, displayName)
            put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/QalamScribe")
                put(MediaStore.Video.Media.IS_PENDING, 1)
            }
        }

        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        } else {
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        }

        val uri = resolver.insert(collection, values)
            ?: throw IllegalStateException("تعذر حفظ ملف الفيديو في المعرض.")

        resolver.openOutputStream(uri)?.use { out ->
            FileInputStream(tempFile).use { input ->
                input.copyTo(out)
            }
        } ?: throw IllegalStateException("تعذر فتح مسار حفظ الفيديو.")

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val doneValues = ContentValues().apply {
                put(MediaStore.Video.Media.IS_PENDING, 0)
            }
            resolver.update(uri, doneValues, null, null)
        }
        return uri
    }
}
