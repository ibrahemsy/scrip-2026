package com.example.drawing

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PathMeasure
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.model.AppLanguage
import com.example.model.BoardFontStyle
import com.example.model.BoardTheme
import com.example.model.CanvasElement
import com.example.model.CustomStroke
import com.example.model.ElementAnimation
import com.example.model.ElementType
import com.example.model.HandStyle
import com.example.model.SceneVisualFilter
import com.example.model.ShapeKind
import com.example.model.StudioScene
import com.example.model.VideoClip
import com.example.model.VideoLayerFitMode
import com.example.model.VideoLayerCropMath
import com.example.model.VideoClipTimeline
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

data class VideoFrameLayer(
    val clip: VideoClip,
    val bitmap: Bitmap,
)

class StudioRenderer(private val context: Context) {

    private val cairoTypeface: Typeface =
        ResourcesCompat.getFont(context, R.font.cairo) ?: Typeface.DEFAULT_BOLD
    private val readexTypeface: Typeface =
        ResourcesCompat.getFont(context, R.font.readex_pro) ?: Typeface.DEFAULT
    private val amiriTypeface: Typeface =
        ResourcesCompat.getFont(context, R.font.amiri) ?: Typeface.SERIF

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val selectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = Color.rgb(217, 119, 6)
    }
    private val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG)
    private val badgeTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG)
    private val subtitleTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG)
    private val subtitleBackgroundPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(190, 12, 18, 30)
        style = Paint.Style.FILL
    }
    private val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val videoLayerPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    private var subtitleLayoutCache: StaticLayout? = null
    private var subtitleCacheText: String = ""
    private var subtitleCacheWidth: Int = 0
    private var subtitleCacheTextSize: Float = 0f
    private var subtitleCacheFontStyle: BoardFontStyle? = null
    private var subtitleCacheRtl: Boolean = false

    private val workPath = Path()
    private val segmentPath = Path()
    private val measure = PathMeasure()
    private val posArr = FloatArray(2)
    private val matrix = Matrix()

    private val cachedSketchPaths = mutableMapOf<String, List<SketchStroke>>()
    private val cachedImageTracePaths = mutableMapOf<String, List<SketchStroke>>()
    private val bitmapCache = mutableMapOf<String, Bitmap?>()

    private fun typefaceFor(style: BoardFontStyle, bold: Boolean): Typeface {
        val base = when (style) {
            BoardFontStyle.CAIRO -> cairoTypeface
            BoardFontStyle.READEX -> readexTypeface
            BoardFontStyle.AMIRI -> amiriTypeface
        }
        return if (bold) Typeface.create(base, Typeface.BOLD) else base
    }

    private data class BoardPalette(
        val bgTop: Int,
        val bgBottom: Int,
        val gridLine: Int,
        val frameColor: Int,
        val primaryInk: Int,
        val isDarkBoard: Boolean,
    )

    private fun paletteFor(theme: BoardTheme): BoardPalette = when (theme) {
        BoardTheme.WHITEBOARD -> BoardPalette(
            bgTop = Color.rgb(253, 251, 246),
            bgBottom = Color.rgb(245, 239, 227),
            gridLine = Color.argb(26, 20, 33, 61),
            frameColor = Color.rgb(218, 207, 186),
            primaryInk = Color.rgb(20, 33, 61),
            isDarkBoard = false,
        )
        BoardTheme.CHALKBOARD -> BoardPalette(
            bgTop = Color.rgb(28, 63, 50),
            bgBottom = Color.rgb(19, 44, 35),
            gridLine = Color.argb(22, 244, 246, 240),
            frameColor = Color.rgb(139, 94, 60),
            primaryInk = Color.rgb(246, 247, 241),
            isDarkBoard = true,
        )
        BoardTheme.NOTEBOOK -> BoardPalette(
            bgTop = Color.rgb(255, 254, 250),
            bgBottom = Color.rgb(249, 246, 236),
            gridLine = Color.argb(46, 59, 130, 246),
            frameColor = Color.rgb(220, 76, 62),
            primaryInk = Color.rgb(23, 37, 84),
            isDarkBoard = false,
        )
        BoardTheme.BLUEPRINT -> BoardPalette(
            bgTop = Color.rgb(18, 46, 84),
            bgBottom = Color.rgb(13, 33, 62),
            gridLine = Color.argb(48, 147, 197, 253),
            frameColor = Color.argb(140, 147, 197, 253),
            primaryInk = Color.rgb(240, 249, 255),
            isDarkBoard = true,
        )
    }

    private fun resolveElementColor(rawHex: Long, palette: BoardPalette): Int {
        val color = rawHex.toInt()
        if (!palette.isDarkBoard) return color
        // Keep dark navy ink crisp white on chalkboard/blueprint
        val lum = 0.299 * Color.red(color) + 0.587 * Color.green(color) + 0.114 * Color.blue(color)
        return if (lum < 85) Color.rgb(244, 247, 250) else color
    }

    private fun easeOutCubic(t: Float): Float {
        val inv = 1f - t.coerceIn(0f, 1f)
        return 1f - inv * inv * inv
    }

    private fun easeOutBack(t: Float): Float {
        val x = t.coerceIn(0f, 1f)
        val c1 = 1.70158f
        val c3 = c1 + 1f
        return 1f + c3 * (x - 1f) * (x - 1f) * (x - 1f) + c1 * (x - 1f) * (x - 1f)
    }

    private fun loadBitmapSafely(uriStr: String): Bitmap? {
        if (uriStr.isBlank()) return null
        if (bitmapCache.containsKey(uriStr)) return bitmapCache[uriStr]
        val bmp = try {
            val uri = Uri.parse(uriStr)
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
            val maxDim = 960
            var sample = 1
            while (opts.outWidth / sample > maxDim || opts.outHeight / sample > maxDim) {
                sample *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, decodeOpts) }
        } catch (_: Exception) {
            null
        }
        bitmapCache[uriStr] = bmp
        return bmp
    }

    /**
     * Renders a complete layered StudioScene frame at [timeSec] (0f..scene.durationSec).
     */
    fun drawSceneFrame(
        canvas: Canvas,
        width: Float,
        height: Float,
        scene: StudioScene,
        sceneIndex: Int,
        totalScenes: Int,
        timeSec: Float,
        boardTheme: BoardTheme,
        fontStyle: BoardFontStyle,
        handStyle: HandStyle,
        language: AppLanguage,
        selectedElementId: String? = null,
        showEditorOverlay: Boolean = false,
        videoFrameBitmap: Bitmap? = null,
        videoFrameLayers: List<VideoFrameLayer> = emptyList(),
    ) {
        val visualFilterLayer = if (scene.visualFilter == SceneVisualFilter.ORIGINAL) {
            -1
        } else {
            val layerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                colorFilter = sceneVisualColorFilter(scene.visualFilter)
            }
            canvas.saveLayer(RectF(0f, 0f, width, height), layerPaint)
        }
        val palette = paletteFor(boardTheme)
        val scale = min(width / 1280f, height / 720f).coerceAtLeast(0.24f)
        val sceneDur = scene.durationSec.coerceAtLeast(1f)
        val normT = (timeSec / sceneDur).coerceIn(0f, 1f)

        // 1. Scene background image replaces the board texture when configured.
        val backgroundBitmap = videoFrameBitmap ?: loadBitmapSafely(scene.backgroundImageUri)
        if (backgroundBitmap != null) {
            drawBackgroundImageCover(canvas, backgroundBitmap, width, height)
        } else {
            drawBoardBackground(canvas, width, height, boardTheme, palette, scale)
        }

        // 2. Smooth Virtual Camera Zoom & Pan
        val camEase = easeOutCubic(normT)
        val camZoom = scene.cameraStart.zoom + (scene.cameraEnd.zoom - scene.cameraStart.zoom) * camEase
        val camPanX = scene.cameraStart.panX + (scene.cameraEnd.panX - scene.cameraStart.panX) * camEase
        val camPanY = scene.cameraStart.panY + (scene.cameraEnd.panY - scene.cameraStart.panY) * camEase

        canvas.save()
        canvas.translate(width / 2f + camPanX * width, height / 2f + camPanY * height)
        canvas.scale(camZoom, camZoom)
        canvas.translate(-width / 2f, -height / 2f)

        // Composite every active video clip in visual lane order. Higher lane indices are drawn
        // later and therefore appear above lower lanes, while source audio remains independently mixed.
        videoFrameLayers
            .sortedBy { it.clip.trackIndex }
            .forEach { layer ->
                drawVideoLayer(
                    canvas = canvas,
                    layer = layer,
                    frameWidth = width,
                    frameHeight = height,
                    timeSec = timeSec,
                )
            }

        // Track active drawing hand point from whichever element is currently animating
        var activeHandTip: FloatArray? = null
        var activeHandInk = palette.primaryInk

        val sortedElements = scene.elements.sortedBy { it.zIndex }
        for (el in sortedElements) {
            if (!el.isVisible) continue

            // In edit pause at start, show selected element faintly if it hasn't entered yet
            val rawLocal = ((timeSec - el.startTimeSec) * el.animationSpeed.coerceIn(0.5f, 2.5f)) / el.durationSec.coerceAtLeast(0.25f)
            val isFuture = rawLocal < 0f
            if (isFuture && !(showEditorOverlay && el.id == selectedElementId)) continue

            val elemProg = if (isFuture) 0.15f else rawLocal.coerceIn(0f, 1f)
            val isCurrentlyAnimating = rawLocal in 0f..0.99f

            val resolvedColor = resolveElementColor(el.colorHex, palette)
            val cx = el.x * width
            val cy = el.y * height

            // Animation transform offsets
            var animScale = 1f
            var animAlpha = el.opacity.coerceIn(0f, 1f) * (if (isFuture) 0.35f else 1f)
            var animDx = 0f
            var animDy = 0f

            when (el.animation) {
                ElementAnimation.FADE_IN -> animAlpha *= easeOutCubic(elemProg)
                ElementAnimation.ZOOM_IN -> {
                    animScale = 0.25f + 0.75f * easeOutBack(elemProg)
                    animAlpha *= (elemProg * 2f).coerceAtMost(1f)
                }
                ElementAnimation.SLIDE_RIGHT -> {
                    val e = easeOutCubic(elemProg)
                    animDx = (1f - e) * 140f * scale * (if (language.isRtl) 1f else -1f)
                    animAlpha *= (elemProg * 2.2f).coerceAtMost(1f)
                }
                ElementAnimation.SLIDE_UP -> {
                    val e = easeOutCubic(elemProg)
                    animDy = (1f - e) * 110f * scale
                    animAlpha *= (elemProg * 2.2f).coerceAtMost(1f)
                }
                ElementAnimation.BOUNCE -> {
                    animScale = easeOutBack(elemProg).coerceAtLeast(0.1f)
                }
                ElementAnimation.DRAW_HAND, ElementAnimation.TYPEWRITER, ElementAnimation.REVEAL_IMAGE -> {
                    // Progressive reveal handled by each element renderer
                }
            }

            canvas.save()
            canvas.translate(cx + animDx, cy + animDy)
            canvas.rotate(el.rotationDeg)
            canvas.scale(el.scale * animScale, el.scale * animScale)

            val prevAlphaLayer = animAlpha < 0.99f
            val localHalfW = width * 0.45f
            val localHalfH = height * 0.45f
            if (prevAlphaLayer) {
                canvas.saveLayerAlpha(RectF(-localHalfW, -localHalfH, localHalfW, localHalfH), (animAlpha * 255).toInt())
            }

            val elementBounds: RectF
            when (el.type) {
                ElementType.SKETCH -> {
                    val boxSize = min(width, height) * 0.44f
                    val half = boxSize / 2f
                    elementBounds = RectF(-half, -half, half, half)
                    val tip = drawSketchStrokes(
                        canvas = canvas,
                        bounds = elementBounds,
                        sketchId = el.sketchId,
                        customStrokes = el.customStrokes,
                        progress = if (el.animation == ElementAnimation.DRAW_HAND) elemProg else 1f,
                        primaryColor = palette.primaryInk,
                        accentColor = resolvedColor,
                        baseStrokeWidth = 6.0f * scale,
                        isChalk = handStyle == HandStyle.CHALK,
                    )
                    if (tip != null && isCurrentlyAnimating && el.animation == ElementAnimation.DRAW_HAND) {
                        activeHandTip = transformLocalPoint(tip[0], tip[1], cx + animDx, cy + animDy, el.scale * animScale, el.rotationDeg)
                        activeHandInk = if (tip[2] > 0.5f) resolvedColor else palette.primaryInk
                    }
                }
                ElementType.FREEHAND -> {
                    val boxSize = min(width, height) * 0.50f
                    val half = boxSize / 2f
                    elementBounds = RectF(-half, -half, half, half)
                    val tip = drawSketchStrokes(
                        canvas = canvas,
                        bounds = elementBounds,
                        sketchId = "",
                        customStrokes = el.customStrokes,
                        progress = if (el.animation == ElementAnimation.DRAW_HAND) elemProg else 1f,
                        primaryColor = resolvedColor,
                        accentColor = resolvedColor,
                        baseStrokeWidth = 6.5f * scale,
                        isChalk = handStyle == HandStyle.CHALK,
                    )
                    if (tip != null && isCurrentlyAnimating && el.animation == ElementAnimation.DRAW_HAND) {
                        activeHandTip = transformLocalPoint(tip[0], tip[1], cx + animDx, cy + animDy, el.scale * animScale, el.rotationDeg)
                        activeHandInk = resolvedColor
                    }
                }
                ElementType.TEXT -> {
                    val boxW = (width * el.widthNorm).coerceAtLeast(100f)
                    textPaint.apply {
                        typeface = typefaceFor(fontStyle, el.isBold)
                        textSize = el.fontSizeSp * scale
                        color = resolvedColor
                        textAlign = Paint.Align.LEFT
                    }
                    val layout = StaticLayout.Builder
                        .obtain(el.text.ifBlank { "نص" }, 0, el.text.ifBlank { "نص" }.length, textPaint, boxW.toInt())
                        .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                        .setTextDirection(
                            if (language.isRtl) TextDirectionHeuristics.FIRSTSTRONG_RTL else TextDirectionHeuristics.FIRSTSTRONG_LTR
                        )
                        .setLineSpacing(6f * scale, 1.08f)
                        .build()

                    val left = -boxW / 2f
                    val top = -layout.height / 2f
                    elementBounds = RectF(left - 8f * scale, top - 8f * scale, left + boxW + 8f * scale, top + layout.height + 8f * scale)

                    val revealProg = if (el.animation == ElementAnimation.TYPEWRITER || el.animation == ElementAnimation.DRAW_HAND) elemProg else 1f
                    val tip = drawRevealedText(canvas, layout, left, top, boxW, revealProg, language.isRtl)
                    if (tip != null && isCurrentlyAnimating && (el.animation == ElementAnimation.DRAW_HAND || el.animation == ElementAnimation.TYPEWRITER)) {
                        activeHandTip = transformLocalPoint(tip.first, tip.second, cx + animDx, cy + animDy, el.scale * animScale, el.rotationDeg)
                        activeHandInk = resolvedColor
                    }
                }
                ElementType.SHAPE -> {
                    val boxW = min(width, height) * 0.34f
                    val half = boxW / 2f
                    elementBounds = RectF(-half, -half * 0.8f, half, half * 0.8f)
                    val tip = drawVectorShape(
                        canvas = canvas,
                        bounds = elementBounds,
                        shapeKind = el.shapeKind,
                        color = resolvedColor,
                        strokeWidth = 6f * scale,
                        progress = if (el.animation == ElementAnimation.DRAW_HAND) elemProg else 1f,
                    )
                    if (tip != null && isCurrentlyAnimating && el.animation == ElementAnimation.DRAW_HAND) {
                        activeHandTip = transformLocalPoint(tip[0], tip[1], cx + animDx, cy + animDy, el.scale * animScale, el.rotationDeg)
                        activeHandInk = resolvedColor
                    }
                }
                ElementType.IMAGE -> {
                    val boxSize = min(width, height) * 0.42f
                    val half = boxSize / 2f
                    elementBounds = RectF(-half, -half, half, half)
                    val bmp = loadBitmapSafely(el.imageUri)
                    val sourceRect = bmp?.let { bitmap ->
                        val left = (bitmap.width * el.imageCropLeft.coerceIn(0f, 0.4f))
                            .toInt().coerceIn(0, bitmap.width - 1)
                        val top = (bitmap.height * el.imageCropTop.coerceIn(0f, 0.4f))
                            .toInt().coerceIn(0, bitmap.height - 1)
                        val rightInset = (bitmap.width * el.imageCropRight.coerceIn(0f, 0.4f))
                            .toInt().coerceIn(0, bitmap.width - left - 1)
                        val bottomInset = (bitmap.height * el.imageCropBottom.coerceIn(0f, 0.4f))
                            .toInt().coerceIn(0, bitmap.height - top - 1)
                        Rect(left, top, bitmap.width - rightInset, bitmap.height - bottomInset)
                    }
                    val bAspect = if (bmp != null && sourceRect != null) {
                        sourceRect.width().toFloat() / sourceRect.height().coerceAtLeast(1)
                    } else 1f
                    val dst = if (bAspect >= 1f) {
                        RectF(-half, -half / bAspect, half, half / bAspect)
                    } else {
                        RectF(-half * bAspect, -half, half * bAspect, half)
                    }

                    if (el.animation == ElementAnimation.REVEAL_IMAGE && bmp != null && sourceRect != null) {
                        // Exact-color mode: reveal the original raster a horizontal brush pass
                        // at a time. This preserves every source pixel at the final frame rather
                        // than approximating photographs with monochrome contour paths.
                        val tip = drawImageReveal(
                            canvas = canvas,
                            bitmap = bmp,
                            sourceRect = sourceRect,
                            bounds = dst,
                            progress = elemProg,
                        )
                        if (tip != null && isCurrentlyAnimating) {
                            activeHandTip = transformLocalPoint(
                                tip[0], tip[1], cx + animDx, cy + animDy,
                                el.scale * animScale, el.rotationDeg,
                            )
                            activeHandInk = resolvedColor
                        }
                    } else if (el.animation == ElementAnimation.DRAW_HAND && el.customStrokes.isNotEmpty()) {
                        // The imported bitmap is converted to editable vector contours. Replay
                        // those contours as pen movements instead of revealing the raster at once.
                        val tip = drawSketchStrokes(
                            canvas = canvas,
                            bounds = dst,
                            sketchId = "",
                            customStrokes = el.customStrokes,
                            progress = elemProg,
                            primaryColor = resolvedColor,
                            accentColor = resolvedColor,
                            baseStrokeWidth = 5.4f * scale,
                            isChalk = handStyle == HandStyle.CHALK,
                            cacheKey = el.id,
                        )
                        if (tip != null && isCurrentlyAnimating) {
                            activeHandTip = transformLocalPoint(
                                tip[0], tip[1], cx + animDx, cy + animDy,
                                el.scale * animScale, el.rotationDeg,
                            )
                            activeHandInk = resolvedColor
                        }
                    } else if (bmp != null && sourceRect != null) {
                        canvas.drawBitmap(bmp, sourceRect, dst, bitmapPaint)
                        framePaint.color = Color.argb(65, Color.red(palette.primaryInk), Color.green(palette.primaryInk), Color.blue(palette.primaryInk))
                        framePaint.strokeWidth = 2.5f * scale
                        canvas.drawRect(dst, framePaint)
                    } else {
                        fillPaint.color = Color.argb(40, Color.red(resolvedColor), Color.green(resolvedColor), Color.blue(resolvedColor))
                        canvas.drawRoundRect(elementBounds, 16f * scale, 16f * scale, fillPaint)
                    }
                }
            }

            if (prevAlphaLayer) canvas.restore()

            // Selection box in editor mode only (never rendered in MP4 export!)
            if (showEditorOverlay && el.id == selectedElementId) {
                selectionPaint.strokeWidth = 3f * scale
                selectionPaint.pathEffect = DashPathEffect(floatArrayOf(10f * scale, 6f * scale), 0f)
                canvas.drawRoundRect(elementBounds, 12f * scale, 12f * scale, selectionPaint)
                selectionPaint.pathEffect = null
                fillPaint.color = Color.rgb(217, 119, 6)
                canvas.drawCircle(elementBounds.left, elementBounds.top, 8f * scale, fillPaint)
                canvas.drawCircle(elementBounds.right, elementBounds.top, 8f * scale, fillPaint)
                canvas.drawCircle(elementBounds.left, elementBounds.bottom, 8f * scale, fillPaint)
                canvas.drawCircle(elementBounds.right, elementBounds.bottom, 8f * scale, fillPaint)
            }

            canvas.restore()
        }

        // 3. Draw animated hand following exact live nib position
        if (handStyle != HandStyle.NONE && activeHandTip != null) {
            HandDrawer.drawHand(
                canvas = canvas,
                tipX = activeHandTip!![0],
                tipY = activeHandTip!![1],
                scale = scale * 1.12f,
                inkColor = activeHandInk,
                isChalk = handStyle == HandStyle.CHALK,
                wobblePhase = timeSec * 12f,
                alpha = 1f,
            )
        }

        canvas.restore()

        // 4. Subtle scene badge & bottom progress bar (screen-space, unzoomed)
        drawTopBadge(canvas, width, scale, sceneIndex, totalScenes, palette, fontStyle, language)
        val pad = 34f * scale
        val barY = height - 14f * scale
        strokePaint.color = Color.argb(38, Color.red(palette.primaryInk), Color.green(palette.primaryInk), Color.blue(palette.primaryInk))
        strokePaint.strokeWidth = 5f * scale
        canvas.drawLine(pad, barY, width - pad, barY, strokePaint)
        strokePaint.color = Color.rgb(217, 119, 6)
        val totalProgress = ((sceneIndex + normT) / totalScenes.coerceAtLeast(1)).coerceIn(0f, 1f)
        if (language.isRtl) {
            canvas.drawLine(width - pad, barY, width - pad - (width - pad * 2) * totalProgress, barY, strokePaint)
        } else {
            canvas.drawLine(pad, barY, pad + (width - pad * 2) * totalProgress, barY, strokePaint)
        }
        drawSceneSubtitle(canvas, scene, width, height, fontStyle, language)
        if (visualFilterLayer >= 0) canvas.restoreToCount(visualFilterLayer)
    }

    private fun drawSceneSubtitle(
        canvas: Canvas,
        scene: StudioScene,
        width: Float,
        height: Float,
        fontStyle: BoardFontStyle,
        language: AppLanguage,
    ) {
        val subtitle = scene.subtitleText.trim()
        if (!scene.showSubtitle || subtitle.isEmpty() || width <= 0f || height <= 0f) return

        val maxTextWidth = (width * 0.88f).toInt().coerceAtLeast(1)
        val fontSize = (height * 0.035f).coerceIn(12f, 42f)
        val isRtl = language.isRtl
        val cached = subtitleLayoutCache
        val layout = if (
            cached != null &&
            subtitleCacheText == subtitle &&
            subtitleCacheWidth == maxTextWidth &&
            subtitleCacheTextSize == fontSize &&
            subtitleCacheFontStyle == fontStyle &&
            subtitleCacheRtl == isRtl
        ) cached else {
            subtitleTextPaint.apply {
                typeface = typefaceFor(fontStyle, bold = true)
                textSize = fontSize
                color = Color.WHITE
                textAlign = Paint.Align.LEFT
            }
            StaticLayout.Builder
                .obtain(subtitle, 0, subtitle.length, subtitleTextPaint, maxTextWidth)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setTextDirection(
                    if (isRtl) TextDirectionHeuristics.FIRSTSTRONG_RTL
                    else TextDirectionHeuristics.FIRSTSTRONG_LTR,
                )
                .setIncludePad(false)
                .setLineSpacing(fontSize * 0.08f, 1.04f)
                .setMaxLines(3)
                .setEllipsize(android.text.TextUtils.TruncateAt.END)
                .build()
                .also {
                    subtitleLayoutCache = it
                    subtitleCacheText = subtitle
                    subtitleCacheWidth = maxTextWidth
                    subtitleCacheTextSize = fontSize
                    subtitleCacheFontStyle = fontStyle
                    subtitleCacheRtl = isRtl
                }
        }

        val horizontalPadding = fontSize * 0.72f
        val verticalPadding = fontSize * 0.34f
        val boxWidth = layout.width.toFloat() + horizontalPadding * 2f
        val boxHeight = layout.height.toFloat() + verticalPadding * 2f
        val left = (width - boxWidth) / 2f
        val top = (height - boxHeight - height * 0.065f).coerceAtLeast(height * 0.12f)
        val background = RectF(left, top, left + boxWidth, top + boxHeight)
        val radius = fontSize * 0.48f

        canvas.drawRoundRect(background, radius, radius, subtitleBackgroundPaint)
        canvas.save()
        canvas.translate(left + horizontalPadding, top + verticalPadding)
        layout.draw(canvas)
        canvas.restore()
    }

    private fun sceneVisualColorFilter(filter: SceneVisualFilter): ColorMatrixColorFilter {
        val matrix = when (filter) {
            SceneVisualFilter.ORIGINAL -> ColorMatrix()
            SceneVisualFilter.MONOCHROME -> ColorMatrix().apply { setSaturation(0f) }
            SceneVisualFilter.SEPIA -> ColorMatrix(
                floatArrayOf(
                    0.393f, 0.769f, 0.189f, 0f, 0f,
                    0.349f, 0.686f, 0.168f, 0f, 0f,
                    0.272f, 0.534f, 0.131f, 0f, 0f,
                    0f, 0f, 0f, 1f, 0f,
                ),
            )
            SceneVisualFilter.WARM -> ColorMatrix(
                floatArrayOf(
                    1.08f, 0f, 0f, 0f, 0f,
                    0f, 1.02f, 0f, 0f, 0f,
                    0f, 0f, 0.90f, 0f, 0f,
                    0f, 0f, 0f, 1f, 0f,
                ),
            )
            SceneVisualFilter.COOL -> ColorMatrix(
                floatArrayOf(
                    0.92f, 0f, 0f, 0f, 0f,
                    0f, 1.0f, 0f, 0f, 0f,
                    0f, 0f, 1.10f, 0f, 0f,
                    0f, 0f, 0f, 1f, 0f,
                ),
            )
            SceneVisualFilter.VIVID -> ColorMatrix().apply { setSaturation(1.35f) }
            SceneVisualFilter.HIGH_CONTRAST -> ColorMatrix(
                floatArrayOf(
                    1.22f, 0f, 0f, 0f, -28f,
                    0f, 1.22f, 0f, 0f, -28f,
                    0f, 0f, 1.22f, 0f, -28f,
                    0f, 0f, 0f, 1f, 0f,
                ),
            )
        }
        return ColorMatrixColorFilter(matrix)
    }

    /** Returns the top-most visible unlocked element id at normalized (nx, ny), or null. */
    fun hitTestElement(scene: StudioScene, nx: Float, ny: Float): CanvasElement? {
        return scene.elements
            .sortedByDescending { it.zIndex }
            .firstOrNull { el ->
                if (!el.isVisible || el.isLocked) return@firstOrNull false
                val halfW = when (el.type) {
                    ElementType.TEXT -> el.widthNorm * 0.52f * el.scale
                    else -> 0.16f * el.scale
                }
                val halfH = when (el.type) {
                    ElementType.TEXT -> 0.11f * el.scale
                    else -> 0.22f * el.scale
                }
                abs(nx - el.x) <= halfW && abs(ny - el.y) <= halfH
            }
    }

    private fun transformLocalPoint(lx: Float, ly: Float, cx: Float, cy: Float, scale: Float, deg: Float): FloatArray {
        val rad = Math.toRadians(deg.toDouble())
        val c = cos(rad).toFloat()
        val s = sin(rad).toFloat()
        val sx = lx * scale
        val sy = ly * scale
        return floatArrayOf(cx + sx * c - sy * s, cy + sx * s + sy * c)
    }

    private fun drawVideoLayer(
        canvas: Canvas,
        layer: VideoFrameLayer,
        frameWidth: Float,
        frameHeight: Float,
        timeSec: Float,
    ) {
        val clip = layer.clip
        val bitmap = layer.bitmap
        if (bitmap.isRecycled || bitmap.width <= 0 || bitmap.height <= 0) return

        val destinationWidth = (clip.widthNorm * frameWidth).coerceAtLeast(1f)
        val destinationHeight = (clip.heightNorm * frameHeight).coerceAtLeast(1f)
        val centerX = clip.centerX * frameWidth
        val centerY = clip.centerY * frameHeight
        val destination = RectF(
            centerX - destinationWidth / 2f,
            centerY - destinationHeight / 2f,
            centerX + destinationWidth / 2f,
            centerY + destinationHeight / 2f,
        )

        val sourceAspect = bitmap.width.toFloat() / bitmap.height
        val destinationAspect = destinationWidth / destinationHeight
        val source: Rect
        val layerDestination: RectF

        when (clip.fitMode) {
            VideoLayerFitMode.COVER -> {
                // Fill the layer bounds and crop the excess source area while preserving aspect.
                source = if (sourceAspect > destinationAspect) {
                    val cropWidth = (bitmap.height * destinationAspect).toInt().coerceIn(1, bitmap.width)
                    val left = VideoLayerCropMath.offset(
                        sourceSize = bitmap.width,
                        cropSize = cropWidth,
                        focus = clip.cropFocusX,
                    )
                    Rect(left, 0, left + cropWidth, bitmap.height)
                } else {
                    val cropHeight = (bitmap.width / destinationAspect).toInt().coerceIn(1, bitmap.height)
                    val top = VideoLayerCropMath.offset(
                        sourceSize = bitmap.height,
                        cropSize = cropHeight,
                        focus = clip.cropFocusY,
                    )
                    Rect(0, top, bitmap.width, top + cropHeight)
                }
                layerDestination = destination
            }
            VideoLayerFitMode.CONTAIN -> {
                // Keep every source pixel visible; uncovered areas remain transparent.
                source = Rect(0, 0, bitmap.width, bitmap.height)
                val fittedWidth: Float
                val fittedHeight: Float
                if (sourceAspect > destinationAspect) {
                    fittedWidth = destinationWidth
                    fittedHeight = destinationWidth / sourceAspect
                } else {
                    fittedHeight = destinationHeight
                    fittedWidth = destinationHeight * sourceAspect
                }
                layerDestination = RectF(
                    centerX - fittedWidth / 2f,
                    centerY - fittedHeight / 2f,
                    centerX + fittedWidth / 2f,
                    centerY + fittedHeight / 2f,
                )
            }
            VideoLayerFitMode.STRETCH -> {
                // Use the full source and full layer bounds without aspect-ratio correction.
                source = Rect(0, 0, bitmap.width, bitmap.height)
                layerDestination = destination
            }
        }

        val saveCount = canvas.save()
        if (clip.rotationDeg != 0f) {
            canvas.rotate(clip.rotationDeg.coerceIn(-180f, 180f), centerX, centerY)
        }
        videoLayerPaint.alpha = (VideoClipTimeline.opacityAt(clip, timeSec) * 255f).toInt()
        try {
            canvas.drawBitmap(bitmap, source, layerDestination, videoLayerPaint)
        } finally {
            videoLayerPaint.alpha = 255
            canvas.restoreToCount(saveCount)
        }
    }

    private fun drawBackgroundImageCover(
        canvas: Canvas,
        bitmap: Bitmap,
        width: Float,
        height: Float,
    ) {
        if (bitmap.width <= 0 || bitmap.height <= 0 || width <= 0f || height <= 0f) return
        val bitmapAspect = bitmap.width.toFloat() / bitmap.height
        val targetAspect = width / height
        val sourceRect = if (bitmapAspect > targetAspect) {
            val cropWidth = (bitmap.height * targetAspect).toInt().coerceIn(1, bitmap.width)
            val left = (bitmap.width - cropWidth) / 2
            Rect(left, 0, left + cropWidth, bitmap.height)
        } else {
            val cropHeight = (bitmap.width / targetAspect).toInt().coerceIn(1, bitmap.height)
            val top = (bitmap.height - cropHeight) / 2
            Rect(0, top, bitmap.width, top + cropHeight)
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(bitmap, sourceRect, RectF(0f, 0f, width, height), paint)
    }

    private fun drawBoardBackground(
        canvas: Canvas,
        width: Float,
        height: Float,
        theme: BoardTheme,
        palette: BoardPalette,
        scale: Float,
    ) {
        bgPaint.shader = LinearGradient(0f, 0f, width, height, palette.bgTop, palette.bgBottom, Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, width, height, bgPaint)
        bgPaint.shader = null

        when (theme) {
            BoardTheme.WHITEBOARD -> {
                gridPaint.color = palette.gridLine
                val step = 46f * scale
                var y = step / 2f
                while (y < height) {
                    var x = step / 2f
                    while (x < width) {
                        canvas.drawCircle(x, y, 2f * scale, gridPaint)
                        x += step
                    }
                    y += step
                }
            }
            BoardTheme.NOTEBOOK -> {
                gridPaint.color = palette.gridLine
                gridPaint.strokeWidth = 1.6f * scale
                val step = 46f * scale
                var y = 92f * scale
                while (y < height - 24f * scale) {
                    canvas.drawLine(20f * scale, y, width - 20f * scale, y, gridPaint)
                    y += step
                }
                gridPaint.color = Color.argb(115, 220, 76, 62)
                gridPaint.strokeWidth = 2.4f * scale
                canvas.drawLine(width - 42f * scale, 0f, width - 42f * scale, height, gridPaint)
            }
            BoardTheme.BLUEPRINT -> {
                gridPaint.color = palette.gridLine
                gridPaint.strokeWidth = 1.2f * scale
                val step = 42f * scale
                var x = 0f
                while (x <= width) { canvas.drawLine(x, 0f, x, height, gridPaint); x += step }
                var y = 0f
                while (y <= height) { canvas.drawLine(0f, y, width, y, gridPaint); y += step }
            }
            BoardTheme.CHALKBOARD -> {
                gridPaint.color = Color.argb(16, 255, 255, 255)
                canvas.drawCircle(width * 0.32f, height * 0.4f, width * 0.36f, gridPaint)
                canvas.drawCircle(width * 0.72f, height * 0.6f, width * 0.30f, gridPaint)
            }
        }
        framePaint.color = palette.frameColor
        framePaint.strokeWidth = if (theme == BoardTheme.CHALKBOARD) 18f * scale else 5f * scale
        canvas.drawRect(0f, 0f, width, height, framePaint)
    }

    private fun drawTopBadge(
        canvas: Canvas,
        width: Float,
        scale: Float,
        sceneIndex: Int,
        totalScenes: Int,
        palette: BoardPalette,
        fontStyle: BoardFontStyle,
        language: AppLanguage,
    ) {
        val label = when (language) {
            AppLanguage.AR -> "مشهد ${sceneIndex + 1}/${totalScenes.coerceAtLeast(1)}"
            AppLanguage.TR -> "Sahne ${sceneIndex + 1}/${totalScenes.coerceAtLeast(1)}"
            AppLanguage.EN -> "Scene ${sceneIndex + 1}/${totalScenes.coerceAtLeast(1)}"
        }
        badgeTextPaint.apply {
            typeface = typefaceFor(fontStyle, true)
            textSize = 18f * scale
            color = if (palette.isDarkBoard) Color.rgb(15, 23, 42) else Color.WHITE
        }
        val tw = badgeTextPaint.measureText(label)
        val pw = tw + 28f * scale
        val ph = 34f * scale
        val px = if (language.isRtl) width - 28f * scale - pw else 28f * scale
        val rect = RectF(px, 24f * scale, px + pw, 24f * scale + ph)
        fillPaint.color = if (palette.isDarkBoard) Color.rgb(253, 224, 71) else Color.rgb(20, 33, 61)
        canvas.drawRoundRect(rect, ph / 2f, ph / 2f, fillPaint)
        val fm = badgeTextPaint.fontMetrics
        val baseline = rect.centerY() - (fm.ascent + fm.descent) / 2f
        canvas.drawText(label, rect.centerX() - tw / 2f, baseline, badgeTextPaint)
    }

    /**
     * Reveals an image in alternating horizontal passes while returning the live brush tip.
     * The bitmap itself is never recolored or vectorized, so the completed image keeps its
     * original colors, texture, transparency, and fine details exactly as decoded by Android.
     */
    private fun drawImageReveal(
        canvas: Canvas,
        bitmap: Bitmap,
        sourceRect: Rect,
        bounds: RectF,
        progress: Float,
    ): FloatArray? {
        val reveal = progress.coerceIn(0f, 1f)
        val rowCount = min(sourceRect.height(), 240).coerceAtLeast(1)
        val rowPosition = reveal * rowCount
        val completedRows = rowPosition.toInt().coerceIn(0, rowCount)
        val rowHeight = bounds.height() / rowCount

        if (completedRows > 0) {
            val completedBottom = bounds.top + completedRows * rowHeight
            canvas.save()
            canvas.clipRect(bounds.left, bounds.top, bounds.right, completedBottom)
            canvas.drawBitmap(bitmap, sourceRect, bounds, bitmapPaint)
            canvas.restore()
        }

        if (completedRows >= rowCount) return null

        val rowFraction = (rowPosition - completedRows).coerceIn(0f, 1f)
        val fromLeft = completedRows % 2 == 0
        val rowTop = bounds.top + completedRows * rowHeight
        val rowBottom = if (completedRows == rowCount - 1) bounds.bottom else rowTop + rowHeight
        val visibleWidth = bounds.width() * rowFraction
        val currentLeft = if (fromLeft) bounds.left else bounds.right - visibleWidth
        val currentRight = if (fromLeft) bounds.left + visibleWidth else bounds.right

        if (rowFraction > 0f) {
            canvas.save()
            canvas.clipRect(currentLeft, rowTop, currentRight, rowBottom)
            canvas.drawBitmap(bitmap, null, bounds, bitmapPaint)
            canvas.restore()
        }

        val tipX = if (fromLeft) currentRight else currentLeft
        val tipY = (rowTop + rowBottom) * 0.5f
        return floatArrayOf(tipX, tipY)
    }

    private fun drawSketchStrokes(
        canvas: Canvas,
        bounds: RectF,
        sketchId: String,
        customStrokes: List<CustomStroke>,
        progress: Float,
        primaryColor: Int,
        accentColor: Int,
        baseStrokeWidth: Float,
        isChalk: Boolean,
        cacheKey: String? = null,
    ): FloatArray? {
        val base = if (sketchId.isNotBlank()) {
            cachedSketchPaths.getOrPut(sketchId) { SketchLibrary.buildStrokes(sketchId) }
        } else {
            emptyList()
        }
        fun buildExtraStrokes(): List<SketchStroke> = customStrokes.mapNotNull { cs ->
            if (cs.points.size < 2) return@mapNotNull null
            val p = Path().apply {
                moveTo(cs.points.first().x, cs.points.first().y)
                for (i in 1 until cs.points.size) {
                    val prev = cs.points[i - 1]
                    val curr = cs.points[i]
                    quadTo(prev.x, prev.y, (prev.x + curr.x) / 2f, (prev.y + curr.y) / 2f)
                }
                lineTo(cs.points.last().x, cs.points.last().y)
            }
            SketchStroke(p, useAccent = !cs.isUserDrawn, strokeWidthScale = if (cs.isUserDrawn) 1.0f else 0.75f)
        }
        val extra = cacheKey?.let { key ->
            cachedImageTracePaths.getOrPut(key) { buildExtraStrokes() }
        } ?: buildExtraStrokes()
        val all = base + extra
        if (all.isEmpty()) return null

        matrix.reset()
        matrix.setScale(bounds.width() / 100f, bounds.height() / 100f)
        matrix.postTranslate(bounds.left, bounds.top)

        val lengths = FloatArray(all.size)
        var totalLen = 0f
        for (i in all.indices) {
            workPath.set(all[i].path)
            workPath.transform(matrix)
            var sLen = 0f
            measure.setPath(workPath, false)
            do { sLen += measure.length } while (measure.nextContour())
            lengths[i] = sLen.coerceAtLeast(1f)
            totalLen += lengths[i]
        }

        val targetLen = totalLen * progress.coerceIn(0f, 1f)
        var drawn = 0f
        var tip: FloatArray? = null
        strokePaint.pathEffect = if (isChalk) DashPathEffect(floatArrayOf(10f, 2f), 0f) else null

        for (i in all.indices) {
            val s = all[i]
            val sLen = lengths[i]
            if (drawn >= targetLen && progress < 1f) break
            workPath.set(s.path)
            workPath.transform(matrix)
            strokePaint.color = if (s.useAccent) accentColor else primaryColor
            strokePaint.strokeWidth = baseStrokeWidth * s.strokeWidthScale

            val rem = (targetLen - drawn).coerceAtLeast(0f)
            if (progress >= 1f || rem >= sLen) {
                canvas.drawPath(workPath, strokePaint)
                drawn += sLen
            } else {
                measure.setPath(workPath, false)
                var cLeft = rem
                do {
                    val cLen = measure.length
                    if (cLeft <= 0f) break
                    val dLen = cLeft.coerceAtMost(cLen)
                    segmentPath.reset()
                    measure.getSegment(0f, dLen, segmentPath, true)
                    canvas.drawPath(segmentPath, strokePaint)
                    if (cLeft <= cLen) {
                        measure.getPosTan(dLen, posArr, null)
                        tip = floatArrayOf(posArr[0], posArr[1], if (s.useAccent) 1f else 0f)
                        break
                    }
                    cLeft -= cLen
                } while (measure.nextContour())
                break
            }
        }
        strokePaint.pathEffect = null
        return tip
    }

    private fun appendRegularPolygon(path: Path, bounds: RectF, sides: Int) {
        val centerX = bounds.centerX()
        val centerY = bounds.centerY()
        val radius = min(bounds.width(), bounds.height()) * 0.5f
        for (index in 0 until sides) {
            val angle = -Math.PI / 2.0 + index * 2.0 * Math.PI / sides
            val x = centerX + (radius * cos(angle)).toFloat()
            val y = centerY + (radius * sin(angle)).toFloat()
            if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
    }

    private fun drawVectorShape(
        canvas: Canvas,
        bounds: RectF,
        shapeKind: ShapeKind,
        color: Int,
        strokeWidth: Float,
        progress: Float,
    ): FloatArray? {
        val path = Path()
        when (shapeKind) {
            ShapeKind.ROUND_RECT -> path.addRoundRect(bounds, 22f, 22f, Path.Direction.CW)
            ShapeKind.CIRCLE -> {
                val r = min(bounds.width(), bounds.height()) / 2f
                path.addCircle(bounds.centerX(), bounds.centerY(), r, Path.Direction.CW)
            }
            ShapeKind.ARROW_RIGHT -> {
                val cy = bounds.centerY()
                path.moveTo(bounds.left, cy)
                path.lineTo(bounds.right, cy)
                path.moveTo(bounds.right - bounds.width() * 0.25f, cy - bounds.height() * 0.28f)
                path.lineTo(bounds.right, cy)
                path.lineTo(bounds.right - bounds.width() * 0.25f, cy + bounds.height() * 0.28f)
            }
            ShapeKind.STAR -> {
                val cx = bounds.centerX(); val cy = bounds.centerY()
                val outer = min(bounds.width(), bounds.height()) * 0.5f
                val inner = outer * 0.45f
                for (i in 0 until 10) {
                    val angle = -Math.PI / 2.0 + i * Math.PI / 5.0
                    val r = if (i % 2 == 0) outer else inner
                    val px = cx + (r * cos(angle)).toFloat()
                    val py = cy + (r * sin(angle)).toFloat()
                    if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                }
                path.close()
            }
            ShapeKind.CALLOUT -> {
                val bodyBottom = bounds.bottom - bounds.height() * 0.22f
                path.addRoundRect(RectF(bounds.left, bounds.top, bounds.right, bodyBottom), 22f, 22f, Path.Direction.CW)
                path.moveTo(bounds.left + bounds.width() * 0.25f, bodyBottom)
                path.lineTo(bounds.left + bounds.width() * 0.12f, bounds.bottom)
                path.lineTo(bounds.left + bounds.width() * 0.44f, bodyBottom)
            }
            ShapeKind.TRIANGLE -> appendRegularPolygon(path, bounds, 3)
            ShapeKind.DIAMOND -> appendRegularPolygon(path, bounds, 4)
            ShapeKind.PENTAGON -> appendRegularPolygon(path, bounds, 5)
            ShapeKind.HEXAGON -> appendRegularPolygon(path, bounds, 6)
            ShapeKind.OCTAGON -> appendRegularPolygon(path, bounds, 8)
            ShapeKind.ELLIPSE -> path.addOval(bounds, Path.Direction.CW)
            ShapeKind.PARALLELOGRAM -> {
                val inset = bounds.width() * 0.18f
                path.moveTo(bounds.left + inset, bounds.top)
                path.lineTo(bounds.right, bounds.top)
                path.lineTo(bounds.right - inset, bounds.bottom)
                path.lineTo(bounds.left, bounds.bottom)
                path.close()
            }
            ShapeKind.TRAPEZOID -> {
                val inset = bounds.width() * 0.2f
                path.moveTo(bounds.left + inset, bounds.top)
                path.lineTo(bounds.right - inset, bounds.top)
                path.lineTo(bounds.right, bounds.bottom)
                path.lineTo(bounds.left, bounds.bottom)
                path.close()
            }
            ShapeKind.DOUBLE_ARROW -> {
                val centerY = bounds.centerY()
                val headWidth = bounds.width() * 0.2f
                val headHeight = bounds.height() * 0.42f
                val shaftHalf = bounds.height() * 0.13f
                path.moveTo(bounds.left, centerY)
                path.lineTo(bounds.left + headWidth, centerY - headHeight)
                path.lineTo(bounds.left + headWidth, centerY - shaftHalf)
                path.lineTo(bounds.right - headWidth, centerY - shaftHalf)
                path.lineTo(bounds.right - headWidth, centerY - headHeight)
                path.lineTo(bounds.right, centerY)
                path.lineTo(bounds.right - headWidth, centerY + headHeight)
                path.lineTo(bounds.right - headWidth, centerY + shaftHalf)
                path.lineTo(bounds.left + headWidth, centerY + shaftHalf)
                path.lineTo(bounds.left + headWidth, centerY + headHeight)
                path.close()
            }
            ShapeKind.LINE -> {
                path.moveTo(bounds.left, bounds.centerY())
                path.lineTo(bounds.right, bounds.centerY())
            }
            ShapeKind.CYLINDER -> {
                val cap = bounds.height() * 0.18f
                path.moveTo(bounds.left, bounds.top + cap)
                path.cubicTo(bounds.left, bounds.top - cap * 0.15f, bounds.right, bounds.top - cap * 0.15f, bounds.right, bounds.top + cap)
                path.lineTo(bounds.right, bounds.bottom - cap)
                path.cubicTo(bounds.right, bounds.bottom + cap * 0.15f, bounds.left, bounds.bottom + cap * 0.15f, bounds.left, bounds.bottom - cap)
                path.close()
            }
            ShapeKind.CLOUD -> {
                val width = bounds.width()
                val height = bounds.height()
                val left = bounds.left
                val top = bounds.top
                val right = bounds.right
                val bottom = bounds.bottom
                path.moveTo(left + width * 0.18f, bottom - height * 0.18f)
                path.cubicTo(left - width * 0.04f, bottom - height * 0.22f, left + width * 0.03f, top + height * 0.42f, left + width * 0.24f, top + height * 0.42f)
                path.cubicTo(left + width * 0.29f, top + height * 0.06f, left + width * 0.66f, top + height * 0.08f, left + width * 0.72f, top + height * 0.40f)
                path.cubicTo(right + width * 0.08f, top + height * 0.36f, right + width * 0.08f, bottom - height * 0.16f, right - width * 0.18f, bottom - height * 0.16f)
                path.cubicTo(right - width * 0.30f, bottom + height * 0.10f, left + width * 0.40f, bottom + height * 0.08f, left + width * 0.18f, bottom - height * 0.18f)
                path.close()
            }
            ShapeKind.HEART -> {
                val centerX = bounds.centerX()
                val top = bounds.top
                val bottom = bounds.bottom
                val left = bounds.left
                val right = bounds.right
                path.moveTo(centerX, bottom)
                path.cubicTo(left - bounds.width() * 0.08f, top + bounds.height() * 0.58f, left + bounds.width() * 0.04f, top - bounds.height() * 0.08f, centerX, top + bounds.height() * 0.26f)
                path.cubicTo(right - bounds.width() * 0.04f, top - bounds.height() * 0.08f, right + bounds.width() * 0.08f, top + bounds.height() * 0.58f, centerX, bottom)
                path.close()
            }
            ShapeKind.CROSS -> {
                val centerX = bounds.centerX()
                val centerY = bounds.centerY()
                val halfBar = min(bounds.width(), bounds.height()) * 0.16f
                path.moveTo(centerX - halfBar, bounds.top)
                path.lineTo(centerX + halfBar, bounds.top)
                path.lineTo(centerX + halfBar, centerY - halfBar)
                path.lineTo(bounds.right, centerY - halfBar)
                path.lineTo(bounds.right, centerY + halfBar)
                path.lineTo(centerX + halfBar, centerY + halfBar)
                path.lineTo(centerX + halfBar, bounds.bottom)
                path.lineTo(centerX - halfBar, bounds.bottom)
                path.lineTo(centerX - halfBar, centerY + halfBar)
                path.lineTo(bounds.left, centerY + halfBar)
                path.lineTo(bounds.left, centerY - halfBar)
                path.lineTo(centerX - halfBar, centerY - halfBar)
                path.close()
            }
        }
        strokePaint.color = color
        strokePaint.strokeWidth = strokeWidth
        if (progress >= 1f) {
            canvas.drawPath(path, strokePaint)
            return null
        }
        var totalLen = 0f
        measure.setPath(path, false)
        do { totalLen += measure.length } while (measure.nextContour())
        val target = totalLen * progress.coerceIn(0f, 1f)
        measure.setPath(path, false)
        var left = target
        var tip: FloatArray? = null
        do {
            val cLen = measure.length
            if (left <= 0f) break
            val drawLen = left.coerceAtMost(cLen)
            segmentPath.reset()
            measure.getSegment(0f, drawLen, segmentPath, true)
            canvas.drawPath(segmentPath, strokePaint)
            if (left <= cLen) {
                measure.getPosTan(drawLen, posArr, null)
                tip = floatArrayOf(posArr[0], posArr[1], 1f)
                break
            }
            left -= cLen
        } while (measure.nextContour())
        return tip
    }

    private fun drawRevealedText(
        canvas: Canvas,
        layout: StaticLayout,
        x: Float,
        y: Float,
        width: Float,
        progress: Float,
        isRtl: Boolean,
    ): Pair<Float, Float>? {
        val lineCount = layout.lineCount.coerceAtLeast(1)
        val scaled = progress.coerceIn(0f, 1f) * lineCount
        var activeTip: Pair<Float, Float>? = null

        for (line in 0 until lineCount) {
            val lp = (scaled - line).coerceIn(0f, 1f)
            if (lp <= 0f) break
            val top = y + layout.getLineTop(line)
            val bottom = y + layout.getLineBottom(line)
            val leftEdge = x + layout.getLineLeft(line)
            val rightEdge = x + layout.getLineRight(line).coerceAtMost(width)
            val lineW = (rightEdge - leftEdge).coerceAtLeast(10f)

            canvas.save()
            if (isRtl) {
                val clipLeft = rightEdge - lineW * lp
                canvas.clipRect(clipLeft, top - 6f, x + width + 10f, bottom + 6f)
                if (lp < 1f) activeTip = clipLeft to ((top + bottom) * 0.54f + sin(lp * 28f) * ((bottom - top) * 0.12f))
            } else {
                val clipRight = leftEdge + lineW * lp
                canvas.clipRect(x - 10f, top - 6f, clipRight, bottom + 6f)
                if (lp < 1f) activeTip = clipRight to ((top + bottom) * 0.54f + sin(lp * 28f) * ((bottom - top) * 0.12f))
            }
            canvas.translate(x, y)
            layout.draw(canvas)
            canvas.restore()
        }
        return activeTip
    }
}
