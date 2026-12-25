package com.dayarc.journal.widgets

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import kotlin.math.cos
import kotlin.math.sin

/**
 * Renders the signature Day Arc (dashed sun-path, solid clay progress, sun
 * disc, horizon line) to a bitmap for RemoteViews — RemoteViews cannot host
 * Compose Canvas, and a pre-rendered bitmap is cheaper on low-end launchers
 * than any live view. Rendered at 2x and downscaled by the launcher.
 */
object DayArcBitmap {
    private const val CLAY = 0xFFB4552D.toInt()
    private const val HAIRLINE = 0xFFE7DECF.toInt()
    private const val MUTED = 0xFF6E675C.toInt()
    private const val PAPER = 0xFFFAF6EF.toInt()

    /**
     * @param progress 0f..1f along the arc (morning=0, evening=1).
     * @param widthPx target width; height is derived (~0.42 * width).
     */
    fun render(progress: Float, widthPx: Int = 720): Bitmap {
        val w = widthPx.coerceAtLeast(240)
        val h = (w * 0.42f).toInt()
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val pad = w * 0.06f
        val horizonY = h - pad * 0.9f
        val rect = RectF(pad, pad * 0.4f, w - pad, horizonY + (h - pad * 1.3f))

        val dashed = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; strokeWidth = w * 0.006f
            color = HAIRLINE; pathEffect = DashPathEffect(floatArrayOf(w * 0.018f, w * 0.014f), 0f)
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawArc(rect, 180f, 180f, false, dashed)

        val p = progress.coerceIn(0f, 1f)
        if (p > 0.01f) {
            val solid = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE; strokeWidth = w * 0.009f
                color = CLAY; strokeCap = Paint.Cap.ROUND
            }
            canvas.drawArc(rect, 180f, 180f * p, false, solid)
        }

        // Horizon
        val horizon = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; strokeWidth = w * 0.004f; color = HAIRLINE
        }
        canvas.drawLine(pad * 0.6f, horizonY, w - pad * 0.6f, horizonY, horizon)

        // Sun disc at progress point (angle 180 -> 0 across the arc)
        val angle = Math.toRadians(180.0 - 180.0 * p)
        val cx = rect.centerX() + (rect.width() / 2f) * cos(angle).toFloat()
        val cy = rect.centerY() - (rect.height() / 2f) * sin(angle).toFloat()
        val halo = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = CLAY; alpha = 46 }
        canvas.drawCircle(cx, cy, w * 0.034f, halo)
        val sun = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = CLAY }
        canvas.drawCircle(cx, cy, w * 0.020f, sun)
        val core = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = PAPER }
        canvas.drawCircle(cx, cy, w * 0.008f, core)

        // Endpoints
        val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = MUTED }
        canvas.drawCircle(rect.left, horizonY, w * 0.008f, dot)
        canvas.drawCircle(rect.right, horizonY, w * 0.008f, dot)
        return bmp
    }
}
