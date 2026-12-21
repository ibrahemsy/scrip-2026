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
import com.example.drawing.StudioRenderer
import com.example.model.ExportResolution
import com.example.model.StudioProject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.ensureActive

private const val TAG = "StudioVideoExporter"
private const val MIME_TYPE = MediaFormat.MIMETYPE_VIDEO_AVC
private const val VIDEO_FPS = 24

class StudioVideoExporter(private val context: Context) {

    suspend fun exportProject(
        project: StudioProject,
        resolution: ExportResolution = ExportResolution.HD_720P,
        onProgress: (progress: Float, sceneIndex: Int, totalScenes: Int) -> Unit,
    ): ExportResult = withContext(Dispatchers.Default) {
        if (project.scenes.isEmpty()) {
            throw IllegalArgumentException("لا توجد مشاهد للتصدير.")
        }

        val width = if (resolution == ExportResolution.FHD_1080P) project.aspectRatio.width1080 else project.aspectRatio.width720
        val height = if (resolution == ExportResolution.FHD_1080P) project.aspectRatio.height1080 else project.aspectRatio.height720
        val bitrate = if (resolution == ExportResolution.FHD_1080P) 5_500_000 else 3_200_000

        val renderer = StudioRenderer(context)
        val safeName = project.title.replace(Regex("[\\\\/:*?\"<>|]"), "_").trim().ifBlank { "academiyat_video" }.take(38)
        val displayName = "${safeName}_${resolution.id}_${System.currentTimeMillis() / 1000}.mp4"
        val tempFile = File(context.cacheDir, displayName)

        var encoderRef: MediaCodec? = null
        var muxerRef: MediaMuxer? = null
        var muxerStarted = false
        var trackIndex = -1

        try {
            val format = MediaFormat.createVideoFormat(MIME_TYPE, width, height).apply {
                setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
                setInteger(MediaFormat.KEY_BIT_RATE, bitrate)
                setInteger(MediaFormat.KEY_FRAME_RATE, VIDEO_FPS)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
            }

            val activeEncoder = MediaCodec.createEncoderByType(MIME_TYPE)
            encoderRef = activeEncoder
            activeEncoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            val inputSurface = activeEncoder.createInputSurface()
            activeEncoder.start()

            val activeMuxer = MediaMuxer(tempFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            muxerRef = activeMuxer
            val bufferInfo = MediaCodec.BufferInfo()

            val totalFrames = project.scenes.sumOf { (it.durationSec.coerceIn(2f, 30f) * VIDEO_FPS).toInt() }
            var globalFrame = 0

            fun drain(endOfStream: Boolean) {
                if (endOfStream) activeEncoder.signalEndOfInputStream()
                while (true) {
                    val status = activeEncoder.dequeueOutputBuffer(bufferInfo, 10_000L)
                    when {
                        status == MediaCodec.INFO_TRY_AGAIN_LATER -> if (!endOfStream) break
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
                            if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break
                        }
                    }
                }
            }

            for ((sceneIdx, scene) in project.scenes.withIndex()) {
                val sceneFrames = (scene.durationSec.coerceIn(2f, 30f) * VIDEO_FPS).toInt().coerceAtLeast(1)
                for (f in 0 until sceneFrames) {
                    coroutineContext.ensureActive()
                    val tSec = f.toFloat() / VIDEO_FPS
                    val canvas = inputSurface.lockCanvas(null)
                    try {
                        canvas.drawColor(Color.WHITE, PorterDuff.Mode.SRC)
                        renderer.drawSceneFrame(
                            canvas = canvas,
                            width = width.toFloat(),
                            height = height.toFloat(),
                            scene = scene,
                            sceneIndex = sceneIdx,
                            totalScenes = project.scenes.size,
                            timeSec = tSec,
                            boardTheme = project.boardTheme,
                            fontStyle = project.fontStyle,
                            handStyle = project.handStyle,
                            language = project.language,
                            selectedElementId = null,
                            showEditorOverlay = false,
                        )
                    } finally {
                        inputSurface.unlockCanvasAndPost(canvas)
                    }
                    drain(false)
                    globalFrame++
                    if (globalFrame % 4 == 0 || globalFrame == totalFrames) {
                        onProgress(globalFrame.toFloat() / totalFrames.coerceAtLeast(1), sceneIdx, project.scenes.size)
                    }
                }
            }

            drain(true)
            inputSurface.release()
            if (muxerStarted) {
                activeMuxer.stop()
                muxerStarted = false
            }
            activeMuxer.release()
            muxerRef = null
            activeEncoder.stop()
            activeEncoder.release()
            encoderRef = null

            val uri = saveToGallery(tempFile, displayName)
            tempFile.delete()
            ExportResult(uri = uri, displayName = displayName)
        } catch (e: CancellationException) {
            tempFile.delete()
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "MP4 export failed", e)
            tempFile.delete()
            throw e
        } finally {
            try { encoderRef?.stop() } catch (_: Exception) {}
            try { encoderRef?.release() } catch (_: Exception) {}
            try { if (muxerStarted) muxerRef?.stop() } catch (_: Exception) {}
            try { muxerRef?.release() } catch (_: Exception) {}
        }
    }

    private fun saveToGallery(tempFile: File, displayName: String): Uri {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, displayName)
            put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/AcademiyatStudio")
                put(MediaStore.Video.Media.IS_PENDING, 1)
            }
        }
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        } else {
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        }
        val uri = resolver.insert(collection, values)
            ?: throw IllegalStateException("تعذر حفظ الفيديو في المعرض.")
        resolver.openOutputStream(uri)?.use { out ->
            FileInputStream(tempFile).use { it.copyTo(out) }
        } ?: throw IllegalStateException("تعذر فتح ملف التصدير.")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            resolver.update(uri, ContentValues().apply { put(MediaStore.Video.Media.IS_PENDING, 0) }, null, null)
        }
        return uri
    }
}
