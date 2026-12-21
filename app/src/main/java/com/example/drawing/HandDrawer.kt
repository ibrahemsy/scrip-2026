package com.example.drawing

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import kotlin.math.sin

object HandDrawer {

    private val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(42, 15, 23, 42)
        style = Paint.Style.FILL
    }
    private val skinPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(241, 200, 170)
        style = Paint.Style.FILL
    }
    private val skinShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(222, 175, 144)
        style = Paint.Style.FILL
    }
    private val outlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(92, 62, 46)
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
    }
    private val barrelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(248, 246, 240)
        style = Paint.Style.FILL
    }
    private val barrelDarkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(20, 33, 61)
        style = Paint.Style.FILL
    }
    private val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val nibPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val sleevePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(20, 33, 61)
        style = Paint.Style.FILL
    }
    private val cuffPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(251, 248, 241)
        style = Paint.Style.FILL
    }

    /**
     * Draws a crisp illustrated hand holding a whiteboard marker (or chalk stick)
     * whose exact tip touches (tipX, tipY).
     */
    fun drawHand(
        canvas: Canvas,
        tipX: Float,
        tipY: Float,
        scale: Float,
        inkColor: Int,
        isChalk: Boolean,
        wobblePhase: Float,
        alpha: Float = 1f,
    ) {
        if (alpha <= 0.02f) return
        val alphaInt = (alpha.coerceIn(0f, 1f) * 255).toInt()
        val tilt = -2f + sin(wobblePhase) * 2.2f

        canvas.save()
        canvas.translate(tipX, tipY)
        canvas.scale(scale, scale)
        canvas.rotate(tilt)

        // Subtle layer alpha if fading out
        val useLayer = alphaInt < 250
        if (useLayer) {
            canvas.saveLayerAlpha(RectF(-40f, -40f, 290f, 290f), alphaInt)
        }

        // Soft cast shadow beneath nib & barrel
        canvas.save()
        canvas.translate(6f, 10f)
        val shadowPath = Path().apply {
            moveTo(0f, 0f)
            lineTo(18f, 6f)
            lineTo(148f, 100f)
            quadTo(175f, 150f, 185f, 220f)
            lineTo(118f, 220f)
            quadTo(88f, 158f, 52f, 118f)
            lineTo(8f, 24f)
            close()
        }
        canvas.drawPath(shadowPath, shadowPaint)
        canvas.restore()

        // Marker / chalk tool angled at ~42 degrees down-right from nib (0,0)
        canvas.save()
        canvas.rotate(42f)
        if (isChalk) {
            nibPaint.color = inkColor
            canvas.drawRoundRect(RectF(0f, -5.5f, 82f, 5.5f), 3f, 3f, nibPaint)
            outlinePaint.strokeWidth = 1.6f
            outlinePaint.color = Color.argb(120, 40, 40, 40)
            canvas.drawRoundRect(RectF(0f, -5.5f, 82f, 5.5f), 3f, 3f, outlinePaint)
        } else {
            // Felt nib tip
            nibPaint.color = inkColor
            val tip = Path().apply {
                moveTo(0f, -1.6f)
                lineTo(14f, -4.5f)
                lineTo(14f, 4.5f)
                lineTo(0f, 1.6f)
                close()
            }
            canvas.drawPath(tip, nibPaint)

            // Tapered grip collar
            val collar = Path().apply {
                moveTo(13f, -4.5f)
                lineTo(30f, -9f)
                lineTo(30f, 9f)
                lineTo(13f, 4.5f)
                close()
            }
            canvas.drawPath(collar, barrelDarkPaint)

            // Cream marker barrel
            canvas.drawRoundRect(RectF(28f, -10.5f, 148f, 10.5f), 4f, 4f, barrelPaint)

            // Active color stripe band
            accentPaint.color = inkColor
            canvas.drawRect(RectF(36f, -10.2f, 54f, 10.2f), accentPaint)

            // End cap
            canvas.drawRoundRect(RectF(132f, -11f, 154f, 11f), 5f, 5f, barrelDarkPaint)

            // Clean outline
            outlinePaint.color = Color.rgb(30, 41, 59)
            outlinePaint.strokeWidth = 1.8f
            canvas.drawRoundRect(RectF(28f, -10.5f, 148f, 10.5f), 4f, 4f, outlinePaint)
        }
        canvas.restore()

        // Stylized hand gripping the marker
        outlinePaint.color = Color.rgb(120, 82, 58)
        outlinePaint.strokeWidth = 2.0f

        // Back curled fingers shadow base (palm)
        val palmPath = Path().apply {
            moveTo(46f, 70f)
            quadTo(62f, 56f, 88f, 58f)
            quadTo(126f, 64f, 146f, 112f)
            quadTo(164f, 152f, 174f, 186f)
            lineTo(108f, 200f)
            quadTo(86f, 156f, 60f, 132f)
            quadTo(36f, 106f, 46f, 70f)
            close()
        }
        canvas.drawPath(palmPath, skinPaint)
        canvas.drawPath(palmPath, outlinePaint)

        // Tucked middle/ring finger curve
        val curledFinger = Path().apply {
            moveTo(58f, 92f)
            quadTo(84f, 84f, 92f, 102f)
            quadTo(96f, 118f, 74f, 124f)
            quadTo(56f, 124f, 52f, 108f)
            close()
        }
        canvas.drawPath(curledFinger, skinShadowPaint)
        canvas.drawPath(curledFinger, outlinePaint)

        // Index finger resting along top of barrel
        val indexFinger = Path().apply {
            moveTo(32f, 24f)
            quadTo(44f, 18f, 66f, 36f)
            quadTo(92f, 56f, 108f, 74f)
            quadTo(116f, 86f, 100f, 92f)
            quadTo(80f, 86f, 58f, 62f)
            quadTo(34f, 40f, 32f, 24f)
            close()
        }
        canvas.drawPath(indexFinger, skinPaint)
        canvas.drawPath(indexFinger, outlinePaint)

        // Thumb wrapping across the front
        val thumb = Path().apply {
            moveTo(22f, 52f)
            quadTo(28f, 42f, 48f, 50f)
            quadTo(76f, 62f, 86f, 86f)
            quadTo(80f, 100f, 62f, 92f)
            quadTo(36f, 80f, 22f, 58f)
            close()
        }
        canvas.drawPath(thumb, skinPaint)
        canvas.drawPath(thumb, outlinePaint)

        // Shirt cuff & sleeve
        val cuff = Path().apply {
            moveTo(100f, 186f)
            lineTo(178f, 168f)
            lineTo(186f, 192f)
            lineTo(106f, 212f)
            close()
        }
        canvas.drawPath(cuff, cuffPaint)
        canvas.drawPath(cuff, outlinePaint)

        val sleeve = Path().apply {
            moveTo(104f, 206f)
            lineTo(188f, 186f)
            lineTo(226f, 320f)
            lineTo(132f, 340f)
            close()
        }
        canvas.drawPath(sleeve, sleevePaint)

        // Accent button on sleeve cuff
        accentPaint.color = Color.rgb(245, 158, 11)
        canvas.drawCircle(128f, 224f, 4.5f, accentPaint)

        if (useLayer) {
            canvas.restore()
        }
        canvas.restore()
    }
}
