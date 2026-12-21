package com.example.engine3d

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.net.Uri
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import com.example.R
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

data class Render3DConfig(
    val yawDeg: Float = 28f,
    val pitchDeg: Float = 18f,
    val zoom: Float = 1.0f,
    val exploded: Float = 0f,
    val xRayMode: Boolean = false,
    val crossSectionY: Float = 1.5f, // +1.5 = no clip, -1.5 = clip all
    val showLabels: Boolean = true,
    val motorAngleRad: Float = 0f,
    val pulseScale: Float = 1f,
    val hiddenPartIds: Set<String> = emptySet(),
    val darkBackdrop: Boolean = true,
)

/**
 * High-performance perspective 3D software renderer running directly on android.graphics.Canvas
 * with depth sorting, directional diffuse + rim lighting, X-Ray alpha, Cross-Section clipping,
 * Exploded View, and PNG snapshot export into Whiteboard scenes.
 */
class Scene3DRenderer(context: Context) {

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeWidth = 1.5f }
    private val facePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val edgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.1f
    }
    private val labelBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val labelTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = ResourcesCompat.getFont(context, R.font.cairo) ?: android.graphics.Typeface.DEFAULT_BOLD
        textAlign = Paint.Align.CENTER
    }
    private val triPath = Path()
    private val lightDir = Vec3(0.45f, 0.72f, 0.85f).normalized()

    private class ProjectedTri(
        val x0: Float, val y0: Float,
        val x1: Float, val y1: Float,
        val x2: Float, val y2: Float,
        val depth: Float,
        val fillColor: Int,
        val strokeColor: Int,
    )

    fun draw(canvas: Canvas, width: Float, height: Float, model: Scene3DModel, config: Render3DConfig) {
        // 1. Atmospheric studio backdrop
        val topCol = if (config.darkBackdrop) Color.rgb(15, 25, 44) else Color.rgb(245, 241, 232)
        val botCol = if (config.darkBackdrop) Color.rgb(28, 45, 74) else Color.rgb(228, 221, 206)
        bgPaint.shader = LinearGradient(0f, 0f, width, height, topCol, botCol, Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, width, height, bgPaint)
        bgPaint.shader = null

        // Subtle drafting grid lines
        gridPaint.color = if (config.darkBackdrop) Color.argb(24, 148, 163, 184) else Color.argb(26, 20, 33, 61)
        val step = (min(width, height) / 10f).coerceAtLeast(24f)
        var gx = step
        while (gx < width) { canvas.drawLine(gx, 0f, gx, height, gridPaint); gx += step }
        var gy = step
        while (gy < height) { canvas.drawLine(0f, gy, width, gy, gridPaint); gy += step }

        val yaw = Math.toRadians(config.yawDeg.toDouble())
        val pitch = Math.toRadians(config.pitchDeg.toDouble())
        val cosY = cos(yaw).toFloat(); val sinY = sin(yaw).toFloat()
        val cosP = cos(pitch).toFloat(); val sinP = sin(pitch).toFloat()
        val motorCos = cos(config.motorAngleRad)
        val motorSin = sin(config.motorAngleRad)

        val cx = width / 2f
        val cy = height / 2f
        val fov = min(width, height) * 1.15f * config.zoom.coerceIn(0.45f, 2.6f)
        val camDist = 4.6f
        val alphaFactor = if (config.xRayMode) 0.44f else 1.0f

        fun transformWorld(p: Vec3, part: Part3D): Vec3 {
            var v = p * config.pulseScale
            if (part.rotatesWithMotor) {
                val rx = v.x * motorCos - v.z * motorSin
                val rz = v.x * motorSin + v.z * motorCos
                v = Vec3(rx, v.y, rz)
            }
            v += part.explodeDir * config.exploded.coerceIn(0f, 1.5f)
            return v
        }

        fun toCamera(w: Vec3): Vec3 {
            val rx = w.x * cosY + w.z * sinY
            val rz1 = -w.x * sinY + w.z * cosY
            val ry = w.y * cosP - rz1 * sinP
            val rz = w.y * sinP + rz1 * cosP
            return Vec3(rx, ry, rz)
        }

        fun project(cam: Vec3): Pair<Float, Float>? {
            val z = camDist - cam.z
            if (z < 0.25f) return null
            val scale = fov / z
            return (cx + cam.x * scale) to (cy - cam.y * scale)
        }

        val projected = ArrayList<ProjectedTri>(2048)

        for (part in model.parts) {
            if (part.id in config.hiddenPartIds) continue
            for (t in part.triangles) {
                val wa = transformWorld(t.a, part)
                val wb = transformWorld(t.b, part)
                val wc = transformWorld(t.c, part)

                // Real Cross-Section clip plane
                if ((wa.y + wb.y + wc.y) / 3f > config.crossSectionY) continue

                val ca = toCamera(wa)
                val cb = toCamera(wb)
                val cc = toCamera(wc)
                val pa = project(ca) ?: continue
                val pb = project(cb) ?: continue
                val pc = project(cc) ?: continue

                // Lighting using camera-space normal
                val n = (cb - ca).cross(cc - ca).normalized()
                val diff = abs(n.dot(lightDir)).coerceIn(0.18f, 1f)
                val rim = (1f - abs(n.z)).coerceIn(0f, 1f) * 0.25f
                val shade = (0.30f + diff * 0.72f + rim).coerceIn(0.22f, 1.25f)

                val r = (Color.red(t.colorArgb) * shade).toInt().coerceIn(0, 255)
                val g = (Color.green(t.colorArgb) * shade).toInt().coerceIn(0, 255)
                val b = (Color.blue(t.colorArgb) * shade).toInt().coerceIn(0, 255)
                val a = (255 * alphaFactor).toInt().coerceIn(40, 255)
                val fillCol = Color.argb(a, r, g, b)
                val strokeCol = if (config.xRayMode) {
                    Color.argb(120, min(r + 60, 255), min(g + 60, 255), min(b + 60, 255))
                } else {
                    Color.argb(38, 15, 23, 42)
                }

                projected.add(
                    ProjectedTri(
                        pa.first, pa.second, pb.first, pb.second, pc.first, pc.second,
                        depth = (ca.z + cb.z + cc.z) / 3f,
                        fillColor = fillCol,
                        strokeColor = strokeCol,
                    )
                )
            }
        }

        // Back-to-front painter's sort
        projected.sortBy { it.depth }

        for (pt in projected) {
            triPath.reset()
            triPath.moveTo(pt.x0, pt.y0)
            triPath.lineTo(pt.x1, pt.y1)
            triPath.lineTo(pt.x2, pt.y2)
            triPath.close()
            facePaint.color = pt.fillColor
            canvas.drawPath(triPath, facePaint)
            edgePaint.color = pt.strokeColor
            canvas.drawPath(triPath, edgePaint)
        }

        // Draw crisp part callout labels
        if (config.showLabels) {
            labelTextPaint.textSize = (min(width, height) * 0.032f).coerceIn(18f, 26f)
            val fm = labelTextPaint.fontMetrics
            for (part in model.parts) {
                if (part.id in config.hiddenPartIds || part.id == "bonds") continue
                val anchorW = transformWorld(part.labelAnchor, part)
                if (anchorW.y > config.crossSectionY + 0.15f) continue
                val pt = project(toCamera(anchorW)) ?: continue
                val tw = labelTextPaint.measureText(part.labelAr)
                val padX = 12f
                val h = fm.descent - fm.ascent + 8f
                val left = (pt.first - tw / 2f - padX).coerceIn(8f, width - tw - padX * 2 - 8f)
                val top = (pt.second - h / 2f).coerceIn(8f, height - h - 8f)
                labelBgPaint.color = if (config.darkBackdrop) Color.argb(200, 15, 23, 42) else Color.argb(220, 255, 255, 255)
                canvas.drawRoundRect(left, top, left + tw + padX * 2, top + h, h / 2f, h / 2f, labelBgPaint)
                labelTextPaint.color = if (config.darkBackdrop) Color.WHITE else Color.rgb(20, 33, 61)
                canvas.drawText(part.labelAr, left + tw / 2f + padX, top - fm.ascent + 4f, labelTextPaint)
            }
        }
    }

    /** Captures the live 3D scene to a crisp PNG file so it can be inserted onto the Whiteboard timeline. */
    fun renderSnapshotToUri(context: Context, model: Scene3DModel, config: Render3DConfig, sizePx: Int = 840): Uri {
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        draw(c, sizePx.toFloat(), sizePx.toFloat(), model, config)
        val dir = File(context.filesDir, "images").apply { mkdirs() }
        val file = File(dir, "3d_${model.id}_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { out ->
            bmp.compress(Bitmap.CompressFormat.PNG, 95, out)
        }
        bmp.recycle()
        return Uri.fromFile(file)
    }
}
