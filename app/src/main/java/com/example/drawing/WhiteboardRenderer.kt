package com.example.drawing

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PathMeasure
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.model.BoardFontStyle
import com.example.model.BoardTheme
import com.example.model.CustomStroke
import com.example.model.WhiteboardScene
import kotlin.math.min
import kotlin.math.sin

class WhiteboardRenderer(context: Context) {

    private val cairoTypeface: Typeface =
        ResourcesCompat.getFont(context, R.font.cairo) ?: Typeface.DEFAULT_BOLD
    private val readexTypeface: Typeface =
        ResourcesCompat.getFont(context, R.font.readex_pro) ?: Typeface.DEFAULT
    private val amiriTypeface: Typeface =
        ResourcesCompat.getFont(context, R.font.amiri) ?: Typeface.SERIF

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val cardBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val highlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val badgeTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG)
    private val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG)
    private val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG)
    private val bulletPaint = TextPaint(Paint.ANTI_ALIAS_FLAG)
    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }

    private val workPath = Path()
    private val segmentPath = Path()
    private val measure = PathMeasure()
    private val posArr = FloatArray(2)
    private val matrix = Matrix()

    // Cached static sketch paths by id
    private val cachedSketchPaths = mutableMapOf<String, List<SketchStroke>>()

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
        val bodyInk: Int,
        val mutedInk: Int,
        val sketchBg: Int,
        val isDarkBoard: Boolean,
        val isChalk: Boolean,
    )

    private fun paletteFor(theme: BoardTheme): BoardPalette = when (theme) {
        BoardTheme.WHITEBOARD -> BoardPalette(
            bgTop = Color.rgb(253, 251, 246),
            bgBottom = Color.rgb(245, 239, 227),
            gridLine = Color.argb(26, 20, 33, 61),
            frameColor = Color.rgb(218, 207, 186),
            primaryInk = Color.rgb(20, 33, 61),
            bodyInk = Color.rgb(51, 65, 85),
            mutedInk = Color.rgb(100, 116, 139),
            sketchBg = Color.argb(175, 255, 255, 255),
            isDarkBoard = false,
            isChalk = false,
        )
        BoardTheme.CHALKBOARD -> BoardPalette(
            bgTop = Color.rgb(28, 63, 50),
            bgBottom = Color.rgb(19, 44, 35),
            gridLine = Color.argb(22, 244, 246, 240),
            frameColor = Color.rgb(139, 94, 60),
            primaryInk = Color.rgb(246, 247, 241),
            bodyInk = Color.rgb(220, 230, 222),
            mutedInk = Color.rgb(163, 188, 173),
            sketchBg = Color.argb(38, 255, 255, 255),
            isDarkBoard = true,
            isChalk = true,
        )
        BoardTheme.NOTEBOOK -> BoardPalette(
            bgTop = Color.rgb(255, 254, 250),
            bgBottom = Color.rgb(249, 246, 236),
            gridLine = Color.argb(46, 59, 130, 246),
            frameColor = Color.rgb(220, 76, 62),
            primaryInk = Color.rgb(23, 37, 84),
            bodyInk = Color.rgb(30, 58, 95),
            mutedInk = Color.rgb(100, 116, 139),
            sketchBg = Color.argb(145, 255, 255, 255),
            isDarkBoard = false,
            isChalk = false,
        )
        BoardTheme.BLUEPRINT -> BoardPalette(
            bgTop = Color.rgb(18, 46, 84),
            bgBottom = Color.rgb(13, 33, 62),
            gridLine = Color.argb(48, 147, 197, 253),
            frameColor = Color.argb(140, 147, 197, 253),
            primaryInk = Color.rgb(240, 249, 255),
            bodyInk = Color.rgb(191, 219, 254),
            mutedInk = Color.rgb(147, 197, 253),
            sketchBg = Color.argb(35, 147, 197, 253),
            isDarkBoard = true,
            isChalk = false,
        )
    }

    private fun resolveAccentColor(scene: WhiteboardScene, palette: BoardPalette): Int {
        val raw = scene.accent.colorHex.toInt()
        if (!palette.isDarkBoard) return raw
        // Brighten dark ink accents on chalkboard/blueprint for crisp legibility
        return when (scene.accent.id) {
            "navy" -> Color.rgb(253, 224, 71)
            "teal" -> Color.rgb(94, 234, 212)
            "amber" -> Color.rgb(252, 211, 77)
            "coral" -> Color.rgb(253, 164, 175)
            "indigo" -> Color.rgb(165, 180, 252)
            "emerald" -> Color.rgb(110, 231, 183)
            else -> Color.rgb(253, 224, 71)
        }
    }

    /**
     * Draws a single complete frame of a scene onto [canvas] at normalized [progress] (0f..1f).
     */
    fun drawSceneFrame(
        canvas: Canvas,
        width: Float,
        height: Float,
        scene: WhiteboardScene,
        sceneIndex: Int,
        totalScenes: Int,
        progress: Float,
        boardTheme: BoardTheme,
        fontStyle: BoardFontStyle,
        showHand: Boolean,
        projectTitle: String = "",
    ) {
        val p = progress.coerceIn(0f, 1f)
        val palette = paletteFor(boardTheme)
        val accent = resolveAccentColor(scene, palette)
        val scale = min(width / 1280f, height / 720f).coerceAtLeast(0.25f)

        // 1. Background texture
        drawBoardBackground(canvas, width, height, boardTheme, palette, scale)

        // 2. Scene number pill & subtle header brand bar
        val pad = 52f * scale
        drawTopChrome(canvas, width, pad, scale, sceneIndex, totalScenes, projectTitle, accent, palette, fontStyle)

        // Layout: Arabic RTL — Text column on RIGHT (58%), Sketch illustration panel on LEFT (38%)
        val contentTop = 108f * scale
        val contentBottom = height - 48f * scale
        val contentHeight = contentBottom - contentTop

        val sketchBoxSize = min(contentHeight * 0.86f, width * 0.34f)
        val sketchLeft = pad
        val sketchTop = contentTop + (contentHeight - sketchBoxSize) / 2f
        val sketchRect = RectF(sketchLeft, sketchTop, sketchLeft + sketchBoxSize, sketchTop + sketchBoxSize)

        // Sketch backdrop frame with gentle hand-drawn border
        cardBgPaint.color = palette.sketchBg
        canvas.drawRoundRect(sketchRect, 28f * scale, 28f * scale, cardBgPaint)
        framePaint.color = Color.argb(if (palette.isDarkBoard) 90 else 55, Color.red(accent), Color.green(accent), Color.blue(accent))
        framePaint.strokeWidth = 2.5f * scale
        framePaint.pathEffect = DashPathEffect(floatArrayOf(12f * scale, 8f * scale), 0f)
        canvas.drawRoundRect(sketchRect, 28f * scale, 28f * scale, framePaint)
        framePaint.pathEffect = null

        val textLeft = sketchRect.right + 44f * scale
        val textRight = width - pad
        val textWidth = (textRight - textLeft).coerceAtLeast(100f)

        // Phase timelines
        val sketchProgress = (p / 0.40f).coerceIn(0f, 1f)
        val titleProgress = ((p - 0.36f) / 0.22f).coerceIn(0f, 1f)
        val bodyProgress = ((p - 0.56f) / 0.22f).coerceIn(0f, 1f)
        val bulletsProgress = ((p - 0.74f) / 0.16f).coerceIn(0f, 1f)

        // 3. Draw animated illustration strokes + custom strokes
        var handX = -1f
        var handY = -1f
        var handInk = accent
        var handActive = false

        val innerPad = sketchBoxSize * 0.11f
        val drawRect = RectF(
            sketchRect.left + innerPad,
            sketchRect.top + innerPad,
            sketchRect.right - innerPad,
            sketchRect.bottom - innerPad,
        )
        val tipFromSketch = drawAnimatedSketch(
            canvas = canvas,
            bounds = drawRect,
            sketchId = scene.sketchId,
            customStrokes = scene.customStrokes,
            progress = sketchProgress,
            primaryColor = palette.primaryInk,
            accentColor = accent,
            baseStrokeWidth = 6.2f * scale,
            isChalk = palette.isChalk,
        )
        if (tipFromSketch != null && p < 0.40f) {
            handX = tipFromSketch[0]
            handY = tipFromSketch[1]
            handInk = if (tipFromSketch[2] > 0.5f) accent else palette.primaryInk
            handActive = true
        }

        // 4. Right column: Arabic RTL Title + Highlighter underline + Explanation + Key Points
        var cursorY = contentTop + 26f * scale

        // Title layout
        titlePaint.apply {
            typeface = typefaceFor(fontStyle, bold = true)
            textSize = 48f * scale
            color = palette.primaryInk
            textAlign = Paint.Align.LEFT
        }
        val titleLayout = StaticLayout.Builder
            .obtain(scene.title, 0, scene.title.length, titlePaint, textWidth.toInt())
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setTextDirection(TextDirectionHeuristics.FIRSTSTRONG_RTL)
            .setLineSpacing(6f * scale, 1.05f)
            .setMaxLines(2)
            .build()

        if (titleProgress > 0f) {
            val tip = drawRevealedTextRtl(
                canvas = canvas,
                layout = titleLayout,
                x = textLeft,
                y = cursorY,
                width = textWidth,
                progress = titleProgress,
            )
            if (p in 0.36f..0.58f && tip != null) {
                handX = tip.first
                handY = tip.second
                handInk = palette.primaryInk
                handActive = true
            }
        }
        cursorY += titleLayout.height + 10f * scale

        // Highlighter underline stroke under title
        val lineProgress = ((titleProgress - 0.55f) / 0.45f).coerceIn(0f, 1f)
        if (lineProgress > 0f) {
            highlightPaint.color = Color.argb(if (palette.isDarkBoard) 180 else 155, Color.red(accent), Color.green(accent), Color.blue(accent))
            highlightPaint.strokeWidth = 10f * scale
            val ulLen = min(textWidth * 0.72f, 340f * scale)
            val ulStart = textRight
            val ulEnd = ulStart - ulLen * lineProgress
            canvas.drawLine(ulStart, cursorY + 4f * scale, ulEnd, cursorY + 2f * scale, highlightPaint)
        }
        cursorY += 32f * scale

        // Explanation body text
        bodyPaint.apply {
            typeface = typefaceFor(fontStyle, bold = false)
            textSize = 27f * scale
            color = palette.bodyInk
        }
        if (scene.explanation.isNotBlank()) {
            val bodyLayout = StaticLayout.Builder
                .obtain(scene.explanation, 0, scene.explanation.length, bodyPaint, textWidth.toInt())
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setTextDirection(TextDirectionHeuristics.FIRSTSTRONG_RTL)
                .setLineSpacing(10f * scale, 1.15f)
                .setMaxLines(5)
                .build()

            if (bodyProgress > 0f) {
                val tip = drawRevealedTextRtl(
                    canvas = canvas,
                    layout = bodyLayout,
                    x = textLeft,
                    y = cursorY,
                    width = textWidth,
                    progress = bodyProgress,
                )
                if (p in 0.56f..0.78f && tip != null) {
                    handX = tip.first
                    handY = tip.second
                    handInk = palette.bodyInk
                    handActive = true
                }
            }
            cursorY += bodyLayout.height + 28f * scale
        }

        // Bullet key points
        if (scene.keyPoints.isNotEmpty() && cursorY < contentBottom - 40f * scale) {
            bulletPaint.apply {
                typeface = typefaceFor(fontStyle, bold = true)
                textSize = 23f * scale
                color = palette.primaryInk
            }
            val count = scene.keyPoints.size
            for ((idx, point) in scene.keyPoints.withIndex()) {
                val segStart = idx.toFloat() / count
                val segEnd = (idx + 1).toFloat() / count
                val kpProg = ((bulletsProgress - segStart) / (segEnd - segStart)).coerceIn(0f, 1f)
                if (kpProg <= 0f) break

                val kpLayout = StaticLayout.Builder
                    .obtain(point, 0, point.length, bulletPaint, (textWidth - 36f * scale).toInt().coerceAtLeast(60))
                    .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                    .setTextDirection(TextDirectionHeuristics.FIRSTSTRONG_RTL)
                    .setMaxLines(2)
                    .build()

                // Colored marker dot on the RIGHT side (RTL)
                dotPaint.color = accent
                val dotX = textRight - 10f * scale
                val dotY = cursorY + kpLayout.getLineBaseline(0) - 8f * scale
                canvas.drawCircle(dotX, dotY, 7f * scale * kpProg.coerceAtMost(1f), dotPaint)

                val tip = drawRevealedTextRtl(
                    canvas = canvas,
                    layout = kpLayout,
                    x = textLeft,
                    y = cursorY,
                    width = textWidth - 30f * scale,
                    progress = kpProg,
                )
                if (p in 0.74f..0.90f && kpProg < 1f && tip != null) {
                    handX = tip.first
                    handY = tip.second
                    handInk = accent
                    handActive = true
                }
                cursorY += kpLayout.height + 16f * scale
            }
        }

        // 5. Thin bottom progress bar inside the video frame
        val barY = height - 18f * scale
        highlightPaint.color = Color.argb(35, Color.red(palette.primaryInk), Color.green(palette.primaryInk), Color.blue(palette.primaryInk))
        highlightPaint.strokeWidth = 6f * scale
        canvas.drawLine(pad, barY, width - pad, barY, highlightPaint)
        highlightPaint.color = accent
        val totalProg = ((sceneIndex + p) / totalScenes.coerceAtLeast(1)).coerceIn(0f, 1f)
        // RTL progress fills right to left
        canvas.drawLine(width - pad, barY, width - pad - (width - pad * 2) * totalProg, barY, highlightPaint)

        // 6. Animated drawing hand following exact active point
        if (showHand && handActive && handX >= 0f && p < 0.94f) {
            val fadeAlpha = when {
                p < 0.04f -> p / 0.04f
                p > 0.88f -> (0.94f - p) / 0.06f
                else -> 1f
            }.coerceIn(0f, 1f)
            val exitOffset = (1f - fadeAlpha) * 45f * scale
            HandDrawer.drawHand(
                canvas = canvas,
                tipX = handX,
                tipY = handY + exitOffset,
                scale = scale * 1.15f,
                inkColor = handInk,
                isChalk = palette.isChalk,
                wobblePhase = p * 38f,
                alpha = fadeAlpha,
            )
        }
    }

    /**
     * Draws a standalone sketch preview (used in Sketch Gallery & Scene Picker).
     */
    fun drawSketchPreview(
        canvas: Canvas,
        width: Float,
        height: Float,
        sketchId: String,
        primaryColor: Int,
        accentColor: Int,
        progress: Float,
        showHand: Boolean,
        isChalk: Boolean = false,
        customStrokes: List<CustomStroke> = emptyList(),
    ) {
        val side = min(width, height)
        val pad = side * 0.14f
        val bounds = RectF(
            (width - side) / 2f + pad,
            (height - side) / 2f + pad,
            (width + side) / 2f - pad,
            (height + side) / 2f - pad,
        )
        val tip = drawAnimatedSketch(
            canvas = canvas,
            bounds = bounds,
            sketchId = sketchId,
            customStrokes = customStrokes,
            progress = progress.coerceIn(0f, 1f),
            primaryColor = primaryColor,
            accentColor = accentColor,
            baseStrokeWidth = (side * 0.036f).coerceAtLeast(3f),
            isChalk = isChalk,
        )
        if (showHand && tip != null && progress in 0.01f..0.98f) {
            val scale = (side / 360f).coerceIn(0.32f, 1.3f)
            HandDrawer.drawHand(
                canvas = canvas,
                tipX = tip[0],
                tipY = tip[1],
                scale = scale,
                inkColor = if (tip[2] > 0.5f) accentColor else primaryColor,
                isChalk = isChalk,
                wobblePhase = progress * 24f,
                alpha = if (progress > 0.9f) (1f - progress) * 10f else 1f,
            )
        }
    }

    private fun drawBoardBackground(
        canvas: Canvas,
        width: Float,
        height: Float,
        theme: BoardTheme,
        palette: BoardPalette,
        scale: Float,
    ) {
        bgPaint.shader = LinearGradient(
            0f, 0f, width, height,
            palette.bgTop, palette.bgBottom,
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, 0f, width, height, bgPaint)
        bgPaint.shader = null

        when (theme) {
            BoardTheme.WHITEBOARD -> {
                gridPaint.color = palette.gridLine
                val step = 44f * scale
                val r = 2.0f * scale
                var y = step / 2f
                while (y < height) {
                    var x = step / 2f
                    while (x < width) {
                        canvas.drawCircle(x, y, r, gridPaint)
                        x += step
                    }
                    y += step
                }
            }
            BoardTheme.NOTEBOOK -> {
                gridPaint.color = palette.gridLine
                gridPaint.strokeWidth = 1.6f * scale
                val step = 44f * scale
                var y = 110f * scale
                while (y < height - 24f * scale) {
                    canvas.drawLine(24f * scale, y, width - 24f * scale, y, gridPaint)
                    y += step
                }
                // Red RTL margin line on right side
                gridPaint.color = Color.argb(120, 220, 76, 62)
                gridPaint.strokeWidth = 2.4f * scale
                canvas.drawLine(width - 42f * scale, 0f, width - 42f * scale, height, gridPaint)
            }
            BoardTheme.BLUEPRINT -> {
                gridPaint.color = palette.gridLine
                gridPaint.strokeWidth = 1.2f * scale
                val step = 42f * scale
                var x = 0f
                while (x <= width) {
                    canvas.drawLine(x, 0f, x, height, gridPaint)
                    x += step
                }
                var y = 0f
                while (y <= height) {
                    canvas.drawLine(0f, y, width, y, gridPaint)
                    y += step
                }
            }
            BoardTheme.CHALKBOARD -> {
                // Soft chalk dust haze in center
                gridPaint.color = Color.argb(16, 255, 255, 255)
                canvas.drawCircle(width * 0.35f, height * 0.42f, width * 0.38f, gridPaint)
                canvas.drawCircle(width * 0.72f, height * 0.58f, width * 0.32f, gridPaint)
            }
        }

        // Outer wooden/frame border
        framePaint.color = palette.frameColor
        framePaint.strokeWidth = if (theme == BoardTheme.CHALKBOARD) 18f * scale else 6f * scale
        canvas.drawRect(0f, 0f, width, height, framePaint)
    }

    private fun drawTopChrome(
        canvas: Canvas,
        width: Float,
        pad: Float,
        scale: Float,
        sceneIndex: Int,
        totalScenes: Int,
        projectTitle: String,
        accent: Int,
        palette: BoardPalette,
        fontStyle: BoardFontStyle,
    ) {
        val badgeText = "المشهد ${sceneIndex + 1} / ${totalScenes.coerceAtLeast(1)}"
        badgeTextPaint.apply {
            typeface = typefaceFor(fontStyle, bold = true)
            textSize = 20f * scale
            color = if (palette.isDarkBoard) Color.rgb(15, 23, 42) else Color.WHITE
        }
        val tw = badgeTextPaint.measureText(badgeText)
        val pillW = tw + 36f * scale
        val pillH = 42f * scale
        val pillRect = RectF(width - pad - pillW, 34f * scale, width - pad, 34f * scale + pillH)
        badgePaint.color = accent
        canvas.drawRoundRect(pillRect, pillH / 2f, pillH / 2f, badgePaint)
        val fm = badgeTextPaint.fontMetrics
        val baseline = pillRect.centerY() - (fm.ascent + fm.descent) / 2f
        canvas.drawText(badgeText, pillRect.centerX() - tw / 2f, baseline, badgeTextPaint)

        if (projectTitle.isNotBlank()) {
            badgeTextPaint.apply {
                typeface = typefaceFor(fontStyle, bold = false)
                textSize = 20f * scale
                color = palette.mutedInk
            }
            val clipped = if (projectTitle.length > 34) projectTitle.take(32) + "…" else projectTitle
            canvas.drawText(clipped, pad, baseline, badgeTextPaint)
        }
    }

    /**
     * Returns floatArrayOf(tipX, tipY, useAccentFlag) while animating, or null when finished.
     */
    private fun drawAnimatedSketch(
        canvas: Canvas,
        bounds: RectF,
        sketchId: String,
        customStrokes: List<CustomStroke>,
        progress: Float,
        primaryColor: Int,
        accentColor: Int,
        baseStrokeWidth: Float,
        isChalk: Boolean,
    ): FloatArray? {
        val baseStrokes = cachedSketchPaths.getOrPut(sketchId) {
            SketchLibrary.buildStrokes(sketchId)
        }

        val scaleX = bounds.width() / 100f
        val scaleY = bounds.height() / 100f
        matrix.reset()
        matrix.setScale(scaleX, scaleY)
        matrix.postTranslate(bounds.left, bounds.top)

        val extraStrokes = customStrokes.mapNotNull { cs ->
            if (cs.points.size < 2) return@mapNotNull null
            val path = Path().apply {
                moveTo(cs.points.first().x, cs.points.first().y)
                for (i in 1 until cs.points.size) {
                    val prev = cs.points[i - 1]
                    val curr = cs.points[i]
                    quadTo(prev.x, prev.y, (prev.x + curr.x) / 2f, (prev.y + curr.y) / 2f)
                }
                lineTo(cs.points.last().x, cs.points.last().y)
            }
            SketchStroke(path = path, useAccent = !cs.isUserDrawn, strokeWidthScale = if (cs.isUserDrawn) 1.0f else 0.72f)
        }

        val allStrokes = baseStrokes + extraStrokes
        if (allStrokes.isEmpty()) return null

        // Calculate proportional path lengths
        val lengths = FloatArray(allStrokes.size)
        var totalLen = 0f
        for (i in allStrokes.indices) {
            workPath.set(allStrokes[i].path)
            workPath.transform(matrix)
            var sLen = 0f
            measure.setPath(workPath, false)
            do {
                sLen += measure.length
            } while (measure.nextContour())
            lengths[i] = sLen.coerceAtLeast(1f)
            totalLen += lengths[i]
        }

        val targetLen = totalLen * progress.coerceIn(0f, 1f)
        var drawnSoFar = 0f
        var tipResult: FloatArray? = null

        strokePaint.pathEffect = if (isChalk) {
            DashPathEffect(floatArrayOf(10f, 2.2f), 0f)
        } else {
            null
        }

        for (i in allStrokes.indices) {
            val s = allStrokes[i]
            val strokeLen = lengths[i]
            if (drawnSoFar >= targetLen && progress < 1f) break

            workPath.set(s.path)
            workPath.transform(matrix)
            strokePaint.color = if (s.useAccent) accentColor else primaryColor
            strokePaint.strokeWidth = baseStrokeWidth * s.strokeWidthScale

            val remaining = (targetLen - drawnSoFar).coerceAtLeast(0f)
            if (progress >= 1f || remaining >= strokeLen) {
                canvas.drawPath(workPath, strokePaint)
                drawnSoFar += strokeLen
            } else {
                // Draw partial contours progressively and track exact nib point
                measure.setPath(workPath, false)
                var contourLeft = remaining
                do {
                    val cLen = measure.length
                    if (contourLeft <= 0f) break
                    val drawLen = contourLeft.coerceAtMost(cLen)
                    segmentPath.reset()
                    measure.getSegment(0f, drawLen, segmentPath, true)
                    canvas.drawPath(segmentPath, strokePaint)
                    if (contourLeft <= cLen) {
                        measure.getPosTan(drawLen, posArr, null)
                        tipResult = floatArrayOf(posArr[0], posArr[1], if (s.useAccent) 1f else 0f)
                        contourLeft = 0f
                        break
                    } else {
                        contourLeft -= cLen
                    }
                } while (measure.nextContour())
                break
            }
        }
        strokePaint.pathEffect = null
        return tipResult
    }

    /**
     * Reveals multi-line Arabic text line by line from RIGHT to LEFT and returns the live writing tip.
     */
    private fun drawRevealedTextRtl(
        canvas: Canvas,
        layout: StaticLayout,
        x: Float,
        y: Float,
        width: Float,
        progress: Float,
    ): Pair<Float, Float>? {
        val lineCount = layout.lineCount.coerceAtLeast(1)
        val scaled = progress.coerceIn(0f, 1f) * lineCount
        var activeTip: Pair<Float, Float>? = null

        for (line in 0 until lineCount) {
            val lineProg = (scaled - line).coerceIn(0f, 1f)
            if (lineProg <= 0f) break
            val top = y + layout.getLineTop(line)
            val bottom = y + layout.getLineBottom(line)
            val leftEdge = x + layout.getLineLeft(line)
            val rightEdge = x + layout.getLineRight(line).coerceAtMost(width)
            val lineWidth = (rightEdge - leftEdge).coerceAtLeast(10f)
            val revealLeft = rightEdge - lineWidth * lineProg

            canvas.save()
            canvas.clipRect(revealLeft, top - 6f, x + width + 10f, bottom + 6f)
            canvas.translate(x, y)
            layout.draw(canvas)
            canvas.restore()

            if (lineProg < 1f) {
                val bob = sin(lineProg * 28f) * ((bottom - top) * 0.14f)
                activeTip = revealLeft to ((top + bottom) * 0.54f + bob)
            }
        }
        return activeTip
    }
}
