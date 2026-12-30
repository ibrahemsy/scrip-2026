package com.example.export

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaCodecList
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.MediaStore
import android.util.Log
import com.example.drawing.StudioRenderer
import com.example.drawing.VideoFrameLayer
import com.example.model.ExportResolution
import com.example.model.StudioProject
import com.example.model.TransitionType
import com.example.model.VideoClipTimeline
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import kotlin.coroutines.coroutineContext

private const val TAG = "StudioVideoExporter"
private const val DEFAULT_VIDEO_FPS = 24
private const val MIN_FREE_HEADROOM_BYTES = 25L * 1024L * 1024L

data class ExportCapabilities(
    val supportsH264: Boolean,
    val supportsHevc: Boolean,
    val maxWidth: Int,
    val maxHeight: Int,
    val freeStorageBytes: Long,
) {
    val supports1080p: Boolean get() = maxOf(maxWidth, maxHeight) >= 1920
    val supports1440p: Boolean get() = maxOf(maxWidth, maxHeight) >= 2560
    val freeStorageMb: Long get() = freeStorageBytes / (1024L * 1024L)
}

data class ExportVerificationReport(
    val isValid: Boolean,
    val hasVideoTrack: Boolean,
    val hasAudioTrack: Boolean,
    val durationMs: Long,
    val fileSizeBytes: Long,
)

class StudioVideoExporter(private val context: Context) {

    fun inspectCapabilities(): ExportCapabilities {
        val list = MediaCodecList(MediaCodecList.REGULAR_CODECS)
        var hasAvc = false
        var hasHevc = false
        var maxW = 1280
        var maxH = 720
        for (info in list.codecInfos) {
            if (!info.isEncoder) continue
            for (type in info.supportedTypes) {
                if (type.equals(MediaFormat.MIMETYPE_VIDEO_AVC, ignoreCase = true)) {
                    hasAvc = true
                    try {
                        val caps = info.getCapabilitiesForType(type).videoCapabilities
                        if (caps != null) {
                            maxW = maxOf(maxW, caps.supportedWidths.upper)
                            maxH = maxOf(maxH, caps.supportedHeights.upper)
                        }
                    } catch (_: Exception) {}
                } else if (type.equals(MediaFormat.MIMETYPE_VIDEO_HEVC, ignoreCase = true)) {
                    hasHevc = true
                }
            }
        }
        val freeBytes = try {
            val stat = StatFs(context.cacheDir.absolutePath)
            stat.availableBytes
        } catch (_: Exception) {
            Long.MAX_VALUE
        }
        return ExportCapabilities(
            supportsH264 = hasAvc,
            supportsHevc = hasHevc,
            maxWidth = maxW,
            maxHeight = maxH,
            freeStorageBytes = freeBytes,
        )
    }

    fun verifyExportedMp4(file: File): ExportVerificationReport {
        if (!file.exists() || file.length() < 512L) {
            return ExportVerificationReport(false, false, false, 0L, file.length())
        }
        val extractor = MediaExtractor()
        return try {
            extractor.setDataSource(file.absolutePath)
            var hasVideo = false
            var hasAudio = false
            var durationUs = 0L
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME) ?: continue
                if (mime.startsWith("video/")) hasVideo = true
                if (mime.startsWith("audio/")) hasAudio = true
                if (fmt.containsKey(MediaFormat.KEY_DURATION)) {
                    durationUs = maxOf(durationUs, fmt.getLong(MediaFormat.KEY_DURATION))
                }
            }
            ExportVerificationReport(
                isValid = hasVideo && file.length() > 1024L,
                hasVideoTrack = hasVideo,
                hasAudioTrack = hasAudio,
                durationMs = durationUs / 1000L,
                fileSizeBytes = file.length(),
            )
        } catch (e: Exception) {
            Log.e(TAG, "MP4 validation failed", e)
            ExportVerificationReport(false, false, false, 0L, file.length())
        } finally {
            try { extractor.release() } catch (_: Exception) {}
        }
    }

    suspend fun exportProject(
        project: StudioProject,
        resolution: ExportResolution = ExportResolution.HD_720P,
        fps: Int = DEFAULT_VIDEO_FPS,
        preferHevc: Boolean = false,
        onProgress: (progress: Float, sceneIndex: Int, totalScenes: Int) -> Unit,
    ): ExportResult = withContext(Dispatchers.Default) {
        if (project.scenes.isEmpty()) {
            throw IllegalArgumentException("لا توجد مشاهد للتصدير.")
        }

        val safeFps = fps.coerceIn(24, 30)
        val caps = inspectCapabilities()
        if (caps.freeStorageBytes < MIN_FREE_HEADROOM_BYTES) {
            throw IllegalStateException("المساحة التخزينية المتاحة غير كافية للتصدير (${caps.freeStorageMb} ميجابايت).")
        }

        val useHevc = preferHevc && caps.supportsHevc
        val mimeType = if (useHevc) MediaFormat.MIMETYPE_VIDEO_HEVC else MediaFormat.MIMETYPE_VIDEO_AVC
        val codecLabel = if (useHevc) "H.265 (HEVC)" else "H.264 (AVC)"

        val effectiveRes = if (resolution == ExportResolution.FHD_1080P && !caps.supports1080p) {
            ExportResolution.HD_720P
        } else {
            resolution
        }

        val width = if (effectiveRes == ExportResolution.FHD_1080P) project.aspectRatio.width1080 else project.aspectRatio.width720
        val height = if (effectiveRes == ExportResolution.FHD_1080P) project.aspectRatio.height1080 else project.aspectRatio.height720
        val bitrate = if (effectiveRes == ExportResolution.FHD_1080P) 5_500_000 else 3_200_000

        val renderer = StudioRenderer(context)
        val safeName = project.title.replace(Regex("[\\\\/:*?\"<>|]"), "_").trim().ifBlank { "academiyat_video" }.take(38)
        val stamp = System.currentTimeMillis() / 1000
        val displayName = "${safeName}_${effectiveRes.id}_${stamp}.mp4"
        val videoOnlyFile = File(context.cacheDir, "vonly_${stamp}.mp4")
        val finalMuxedFile = File(context.cacheDir, displayName)

        var encoderRef: MediaCodec? = null
        var muxerRef: MediaMuxer? = null
        var muxerStarted = false
        var trackIndex = -1
        var transitionFrameBitmap: Bitmap? = null
        var previousSceneBitmap: Bitmap? = null
        val activeVideoRetrievers = mutableMapOf<String, MediaMetadataRetriever>()

        try {
            val format = MediaFormat.createVideoFormat(mimeType, width, height).apply {
                setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
                setInteger(MediaFormat.KEY_BIT_RATE, bitrate)
                setInteger(MediaFormat.KEY_FRAME_RATE, safeFps)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
            }

            val activeEncoder = MediaCodec.createEncoderByType(mimeType)
            encoderRef = activeEncoder
            activeEncoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            val inputSurface = activeEncoder.createInputSurface()
            activeEncoder.start()

            val activeMuxer = MediaMuxer(videoOnlyFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            muxerRef = activeMuxer
            val bufferInfo = MediaCodec.BufferInfo()

            val totalFrames = project.scenes.sumOf { (it.durationSec.coerceIn(2f, 60f) * safeFps).toInt() }
            var globalFrame = 0
            transitionFrameBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val sceneFrameBitmap = requireNotNull(transitionFrameBitmap)
            val sceneFrameCanvas = Canvas(sceneFrameBitmap)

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
                activeVideoRetrievers.values.forEach { retriever -> runCatching { retriever.release() } }
                activeVideoRetrievers.clear()
                scene.videoClips.forEach { clip ->
                    val retriever = runCatching {
                        MediaMetadataRetriever().apply { setDataSource(clip.filePath) }
                    }.getOrNull()
                    if (retriever != null) activeVideoRetrievers[clip.id] = retriever
                }
                val sceneFrames = (scene.durationSec.coerceIn(2f, 60f) * safeFps).toInt().coerceAtLeast(1)
                for (f in 0 until sceneFrames) {
                    coroutineContext.ensureActive()
                    val tSec = f.toFloat() / safeFps

                    // Render into a reusable frame bitmap so scene transitions can blend
                    // the previous scene without depending on screenshots of the codec surface.
                    sceneFrameBitmap.eraseColor(Color.WHITE)
                    val activeVideoLayers = VideoClipTimeline.activeAt(scene.videoClips, tSec)
                        .mapNotNull { clip ->
                            activeVideoRetrievers[clip.id]?.let { retriever ->
                                val elapsedInClip = (tSec - clip.startTimeSec).coerceAtLeast(0f)
                                val sourceTimeUs = ((clip.sourceStartSec + elapsedInClip) * 1_000_000f).toLong()
                                runCatching {
                                    VideoFrameDecoder.decodeFrame(
                                        retriever = retriever,
                                        sourceTimeUs = sourceTimeUs,
                                        maxWidth = width,
                                        maxHeight = height,
                                    )?.let { bitmap -> VideoFrameLayer(clip, bitmap) }
                                }.getOrNull()
                            }
                        }
                    try {
                        renderer.drawSceneFrame(
                            canvas = sceneFrameCanvas,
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
                            videoFrameLayers = activeVideoLayers,
                        )
                    } finally {
                        activeVideoLayers.forEach { layer ->
                            if (!layer.bitmap.isRecycled) layer.bitmap.recycle()
                        }
                    }

                    val transitionState = SceneTransitionMath.calculate(
                        transition = scene.transition,
                        sceneIndex = sceneIdx,
                        elapsedSeconds = tSec,
                        sceneDurationSeconds = scene.durationSec,
                    )
                    val canvas = inputSurface.lockCanvas(null)
                    try {
                        drawSceneTransitionFrame(
                            canvas = canvas,
                            incoming = sceneFrameBitmap,
                            previous = previousSceneBitmap,
                            transition = scene.transition,
                            state = transitionState,
                            width = width,
                            height = height,
                        )
                    } finally {
                        inputSurface.unlockCanvasAndPost(canvas)
                    }
                    drain(false)
                    globalFrame++
                    if (globalFrame % 4 == 0 || globalFrame == totalFrames) {
                        // Video encoding occupies 0..85%, audio muxing 85..100%
                        val p = (globalFrame.toFloat() / totalFrames.coerceAtLeast(1)) * 0.85f
                        onProgress(p, sceneIdx, project.scenes.size)
                    }
                }
                previousSceneBitmap?.recycle()
                previousSceneBitmap = Bitmap.createBitmap(sceneFrameBitmap)
                activeVideoRetrievers.values.forEach { retriever -> runCatching { retriever.release() } }
                activeVideoRetrievers.clear()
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

            // Real audio track mixing & AAC muxing step
            coroutineContext.ensureActive()
            onProgress(0.88f, project.scenes.lastIndex, project.scenes.size)
            val mixedPcm = StudioAudioMixer.mixProjectAudioToPcm(project)
            val audioMuxed = if (mixedPcm != null && mixedPcm.isNotEmpty()) {
                onProgress(0.92f, project.scenes.lastIndex, project.scenes.size)
                StudioAudioMixer.muxVideoWithPcmAudio(videoOnlyFile, mixedPcm, finalMuxedFile)
            } else {
                false
            }

            val outputFile = if (audioMuxed && finalMuxedFile.exists()) finalMuxedFile else videoOnlyFile
            onProgress(0.97f, project.scenes.lastIndex, project.scenes.size)

            val report = verifyExportedMp4(outputFile)
            if (!report.isValid) {
                throw IllegalStateException("فشل التحقق من سلامة ملف الفيديو المصدر.")
            }

            val uri = saveToGallery(outputFile, displayName)
            videoOnlyFile.delete()
            finalMuxedFile.delete()
            onProgress(1f, project.scenes.lastIndex, project.scenes.size)

            ExportResult(
                uri = uri,
                displayName = displayName,
                hasAudio = report.hasAudioTrack,
                fileSizeBytes = report.fileSizeBytes,
                durationMs = report.durationMs,
                codecLabel = codecLabel,
            )
        } catch (e: CancellationException) {
            videoOnlyFile.delete()
            finalMuxedFile.delete()
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "MP4 export failed", e)
            videoOnlyFile.delete()
            finalMuxedFile.delete()
            throw e
        } finally {
            activeVideoRetrievers.values.forEach { retriever -> runCatching { retriever.release() } }
            activeVideoRetrievers.clear()
            try { transitionFrameBitmap?.recycle() } catch (_: Exception) {}
            try { previousSceneBitmap?.recycle() } catch (_: Exception) {}
            try { encoderRef?.stop() } catch (_: Exception) {}
            try { encoderRef?.release() } catch (_: Exception) {}
            try { if (muxerStarted) muxerRef?.stop() } catch (_: Exception) {}
            try { muxerRef?.release() } catch (_: Exception) {}
        }
    }

    private fun drawSceneTransitionFrame(
        canvas: Canvas,
        incoming: Bitmap,
        previous: Bitmap?,
        transition: TransitionType,
        state: SceneTransitionFrameState,
        width: Int,
        height: Int,
    ) {
        if (previous == null || !state.isActive) {
            canvas.drawBitmap(incoming, 0f, 0f, null)
            return
        }

        val filteredPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        when (transition) {
            TransitionType.NONE -> canvas.drawBitmap(incoming, 0f, 0f, filteredPaint)
            TransitionType.FADE -> {
                canvas.drawBitmap(incoming, 0f, 0f, filteredPaint)
                filteredPaint.alpha = (state.previousAlpha * 255f).toInt().coerceIn(0, 255)
                canvas.drawBitmap(previous, 0f, 0f, filteredPaint)
            }
            TransitionType.SLIDE_RTL,
            TransitionType.SLIDE_LTR,
            TransitionType.SLIDE_UP,
            TransitionType.SLIDE_DOWN,
            -> {
                canvas.drawBitmap(previous, 0f, 0f, filteredPaint)
                val saveCount = canvas.save()
                canvas.clipRect(0, 0, width, height)
                val matrix = Matrix().apply {
                    setTranslate(
                        state.incomingTranslationFractionX * width,
                        state.incomingTranslationFractionY * height,
                    )
                }
                canvas.drawBitmap(incoming, matrix, filteredPaint)
                canvas.restoreToCount(saveCount)
            }
            TransitionType.ZOOM -> {
                canvas.drawBitmap(previous, 0f, 0f, filteredPaint)
                filteredPaint.alpha = (state.incomingAlpha * 255f).toInt().coerceIn(0, 255)
                val matrix = Matrix().apply {
                    setScale(state.incomingScale, state.incomingScale, width / 2f, height / 2f)
                }
                canvas.drawBitmap(incoming, matrix, filteredPaint)
            }
            TransitionType.WIPE_LTR,
            TransitionType.WIPE_RTL,
            TransitionType.WIPE_TTB,
            TransitionType.WIPE_BTT,
            TransitionType.DIAGONAL_WIPE,
            TransitionType.CIRCLE_REVEAL,
            -> {
                canvas.drawBitmap(previous, 0f, 0f, filteredPaint)
                val saveCount = canvas.save()
                when (transition) {
                    TransitionType.WIPE_LTR -> {
                        canvas.clipRect(0f, 0f, width * state.progress, height.toFloat())
                    }
                    TransitionType.WIPE_RTL -> {
                        canvas.clipRect(width * (1f - state.progress), 0f, width.toFloat(), height.toFloat())
                    }
                    TransitionType.WIPE_TTB -> {
                        canvas.clipRect(0f, 0f, width.toFloat(), height * state.progress)
                    }
                    TransitionType.WIPE_BTT -> {
                        canvas.clipRect(0f, height * (1f - state.progress), width.toFloat(), height.toFloat())
                    }
                    TransitionType.DIAGONAL_WIPE -> {
                        val edge = state.progress * (width + height * 0.55f)
                        val topX = edge.coerceIn(0f, width.toFloat())
                        val bottomX = (edge - height * 0.55f).coerceIn(0f, width.toFloat())
                        val path = Path().apply {
                            moveTo(0f, 0f)
                            lineTo(topX, 0f)
                            lineTo(bottomX, height.toFloat())
                            lineTo(0f, height.toFloat())
                            close()
                        }
                        canvas.clipPath(path)
                    }
                    TransitionType.CIRCLE_REVEAL -> {
                        val radius = kotlin.math.hypot(width / 2f, height / 2f) * state.progress
                        val path = Path().apply {
                            addCircle(width / 2f, height / 2f, radius, Path.Direction.CW)
                        }
                        canvas.clipPath(path)
                    }
                    else -> Unit
                }
                canvas.drawBitmap(incoming, 0f, 0f, filteredPaint)
                canvas.restoreToCount(saveCount)
            }
            TransitionType.FLASH_WHITE -> {
                canvas.drawBitmap(previous, 0f, 0f, filteredPaint)
                val flashProgress = if (state.progress <= 0.5f) {
                    state.progress * 2f
                } else {
                    (1f - state.progress) * 2f
                }.coerceIn(0f, 1f)
                val flashPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    alpha = (flashProgress * 245f).toInt().coerceIn(0, 245)
                }
                canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), flashPaint)
                if (state.progress > 0.5f) {
                    filteredPaint.alpha = ((state.progress - 0.5f) * 2f * 255f).toInt().coerceIn(0, 255)
                    canvas.drawBitmap(incoming, 0f, 0f, filteredPaint)
                }
            }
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
