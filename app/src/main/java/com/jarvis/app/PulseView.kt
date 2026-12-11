package com.jarvis.app

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.*
import android.view.View

class PulseView(context: Context) : View(context) {
    var label: String = "Jarvis"
        set(value) { field = value; invalidate() }

    private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 5f
        color = Color.parseColor("#00E5FF")
    }
    private val core = Paint(Paint.ANTI_ALIAS_FLAG)
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textAlign = Paint.Align.CENTER
        textSize = resources.displayMetrics.density * 20f
    }
    private val anim = ValueAnimator.ofFloat(0f, 1f).apply {
        duration = 1400
        repeatCount = ValueAnimator.INFINITE
        addUpdateListener { invalidate() }
    }

    fun start() = anim.start()
    fun stop() = anim.cancel()

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        val base = minOf(w, h) * 0.12f
        core.shader = RadialGradient(
            w / 2f, h / 2f, base,
            Color.argb(220, 0, 229, 255),
            Color.argb(40, 0, 90, 200),
            Shader.TileMode.CLAMP
        )
    }

    override fun onDraw(c: Canvas) {
        c.drawColor(Color.argb(170, 0, 8, 20))
        val cx = width / 2f
        val cy = height / 2f
        val base = minOf(width, height) * 0.12f
        val t = anim.animatedFraction
        val breathe = 1f + 0.06f * Math.sin(t * 2 * Math.PI).toFloat()
        c.drawCircle(cx, cy, base * breathe, core)
        for (i in 0..2) {
            val p = (t + i / 3f) % 1f
            ring.alpha = ((1f - p) * 255).toInt()
            c.drawCircle(cx, cy, base + p * base * 3f, ring)
        }
        c.drawText(label, cx, cy + base * 4.8f, text)
    }
}
