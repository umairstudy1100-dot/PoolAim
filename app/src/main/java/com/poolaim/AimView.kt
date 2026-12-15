package com.poolaim

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.view.View
import kotlin.math.hypot

class AimView(c: Context) : View(c) {
    var ax = 300f; var ay = 800f      // cue ball handle
    var bx = 600f; var by = 500f      // aim point handle
    var length = 3000f
    var thickness = 4f
    var alphaPct = 80
    var color = 0xFF00E5FF.toInt()
    var bounces = 2
    var inset = 0.08f                 // table edge inset (fraction of screen)
    private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND }

    override fun onDraw(cv: Canvas) {
        var dx = bx - ax; var dy = by - ay
        val n = hypot(dx, dy); if (n < 1f) return
        dx /= n; dy /= n
        val l = width * inset; val r = width * (1 - inset)
        val t = height * inset * 1.5f; val bt = height * (1 - inset * 1.5f)
        p.color = color; p.alpha = alphaPct * 255 / 100; p.strokeWidth = thickness
        var x = ax; var y = ay; var rem = length
        for (i in 0..bounces) {
            val tx = if (dx > 0) (r - x) / dx else if (dx < 0) (l - x) / dx else Float.MAX_VALUE
            val ty = if (dy > 0) (bt - y) / dy else if (dy < 0) (t - y) / dy else Float.MAX_VALUE
            val d = minOf(maxOf(minOf(tx, ty), 0f), rem)
            val nx = x + dx * d; val ny = y + dy * d
            cv.drawLine(x, y, nx, ny, p)
            cv.drawCircle(nx, ny, thickness * 2, p)   // collision / bounce marker
            rem -= d
            if (rem <= 0.5f) break
            if (tx <= ty) dx = -dx else dy = -dy
            x = nx; y = ny
        }
    }
}
