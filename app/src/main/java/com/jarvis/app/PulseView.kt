package com.jarvis.app

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.*
import android.view.View

class PulseView(context: Context) : View(context) {
    private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 6f
        color = Color.CYAN
    }
    private val core = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(90, 0, 200, 255)
    }
    private val anim = ValueAnimator.ofFloat(0f, 1f).apply {
        duration = 1200
        repeatCount = ValueAnimator.INFINITE
        addUpdateListener { invalidate() }
    }

    fun start() = anim.start()
    fun stop() = anim.cancel()

    override fun onDraw(c: Canvas) {
        c.drawColor(Color.argb(140, 0, 0, 0))
        val cx = width / 2f
        val cy = height / 2f
        val base = minOf(width, height) * 0.12f
        val t = anim.animatedFraction
        c.drawCircle(cx, cy, base, core)
        for (i in 0..2) {
            val p = (t + i / 3f) % 1f
            ring.alpha = ((1f - p) * 255).toInt()
            c.drawCircle(cx, cy, base + p * base * 3f, ring)
        }
    }
}
