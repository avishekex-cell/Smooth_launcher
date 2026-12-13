package com.aqua.launcher

import android.content.Context
import android.graphics.*
import android.os.SystemClock
import android.view.View
import kotlin.random.Random

/**
 * Uncapped water-drop animation: redraws on every display vsync (60/90/120/144Hz = the panel's max),
 * fully time-based (smooth at any fps), zero allocations per frame, and sleeps completely when idle.
 */
class WaterDropView(c: Context) : View(c) {
    private class Drop(val x: Float, val y: Float, val t0: Long)

    private val drops = ArrayList<Drop>(MAX)
    private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val bg = Paint()
    private var animating = false
    private val d = resources.displayMetrics.density
    private val autoDrop = Runnable {
        if (width > 0) addDrop(Random.nextFloat() * width, height * (0.15f + Random.nextFloat() * 0.75f))
    }

    init { setLayerType(LAYER_TYPE_HARDWARE, null) }

    override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) {
        bg.shader = LinearGradient(0f, 0f, 0f, h.toFloat(),
            intArrayOf(0xFF031B34.toInt(), 0xFF0B4F7A.toInt(), 0xFF0E7C9B.toInt()),
            floatArrayOf(0f, 0.6f, 1f), Shader.TileMode.CLAMP)
    }

    fun addDrop(x: Float, y: Float) {
        if (drops.size >= MAX) drops.removeAt(0)
        drops.add(Drop(x, y, SystemClock.uptimeMillis()))
        removeCallbacks(autoDrop)
        if (!animating && isShown) { animating = true; postInvalidateOnAnimation() }
    }

    private fun scheduleAuto() { removeCallbacks(autoDrop); postDelayed(autoDrop, 1200L + Random.nextLong(1300)) }

    override fun onVisibilityAggregated(visible: Boolean) {
        super.onVisibilityAggregated(visible)
        if (visible) {
            if (drops.isNotEmpty()) { animating = true; postInvalidateOnAnimation() } else scheduleAuto()
        } else { animating = false; removeCallbacks(autoDrop) }
    }

    override fun onDraw(canvas: Canvas) {
        canvas.drawPaint(bg)
        val now = SystemClock.uptimeMillis()
        val it = drops.iterator()
        while (it.hasNext()) {
            val dr = it.next()
            val age = now - dr.t0
            if (age > FALL + LIFE) { it.remove(); continue }
            if (age < FALL) {
                val p = age / FALL.toFloat()
                fill.color = Color.argb(210, 190, 235, 255)
                canvas.drawCircle(dr.x, dr.y - (1f - p) * 140f * d, 5f * d * (0.6f + 0.4f * p), fill)
            } else {
                val p = (age - FALL) / LIFE.toFloat()
                val e = 1f - (1f - p) * (1f - p)
                for (i in 0..2) {
                    val pp = (e - i * 0.14f).coerceIn(0f, 1f)
                    if (pp <= 0f) continue
                    ring.strokeWidth = (3.5f - i) * d * (1f - pp * 0.6f)
                    ring.color = Color.argb(((1f - pp) * 150).toInt(), 200, 240, 255)
                    canvas.drawCircle(dr.x, dr.y, pp * 90f * d, ring)
                }
            }
        }
        if (drops.isNotEmpty() && animating) postInvalidateOnAnimation()   // every vsync, no cap
        else { animating = false; scheduleAuto() }
    }

    companion object { const val MAX = 7; const val FALL = 260L; const val LIFE = 1500L }
}
