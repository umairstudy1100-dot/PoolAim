package com.poolaim

import android.app.*
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.*
import android.os.Build
import android.os.IBinder
import android.view.*
import android.widget.*

class OverlayService : Service() {
    private lateinit var wm: WindowManager
    private lateinit var aim: AimView
    private val views = mutableListOf<View>()
    private val colors = intArrayOf(0xFF00E5FF.toInt(), 0xFF39FF14.toInt(), 0xFFFF5252.toInt(), 0xFFFFFFFF.toInt(), 0xFFFFEB3B.toInt())
    private var ci = 0
    private val prefs by lazy { getSharedPreferences("aim", Context.MODE_PRIVATE) }

    override fun onBind(i: Intent?): IBinder? = null

    override fun onStartCommand(i: Intent?, f: Int, id: Int): Int {
        if (i?.action == "STOP") { stopSelf(); return START_NOT_STICKY }
        if (views.isEmpty()) {
            startFg()
            wm = getSystemService(WINDOW_SERVICE) as WindowManager
            build()
        }
        return START_NOT_STICKY
    }

    private fun startFg() {
        val ch = "aim"
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(ch, "Aim overlay", NotificationManager.IMPORTANCE_LOW))
        val stop = PendingIntent.getService(this, 0, Intent(this, OverlayService::class.java).setAction("STOP"),
            PendingIntent.FLAG_IMMUTABLE)
        val n = Notification.Builder(this, ch).setContentTitle("Pool Aim running")
            .setSmallIcon(android.R.drawable.ic_menu_compass)
            .addAction(Notification.Action.Builder(null, "Stop", stop).build()).build()
        if (Build.VERSION.SDK_INT >= 34) startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        else startForeground(1, n)
    }

    private fun lp(w: Int, h: Int, touch: Boolean) = WindowManager.LayoutParams(
        w, h, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
            (if (touch) 0 else WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE),
        PixelFormat.TRANSLUCENT).apply { gravity = Gravity.TOP or Gravity.START }

    private fun add(v: View, p: WindowManager.LayoutParams) { wm.addView(v, p); views.add(v) }

    private fun build() {
        aim = AimView(this).apply {
            length = prefs.getFloat("len", 3000f); thickness = prefs.getFloat("th", 4f)
            alphaPct = prefs.getInt("al", 80); bounces = prefs.getInt("bn", 2)
            inset = prefs.getFloat("in", 0.08f); ci = prefs.getInt("ci", 0) % colors.size
            color = colors[ci]
        }
        add(aim, lp(-1, -1, false))
        handle(true, "#FFFFFF"); handle(false, "#39FF14")
        panel()
    }

    private fun handle(isCue: Boolean, hex: String) {
        val s = 100
        val v = object : View(this) {
            val q = Paint(Paint.ANTI_ALIAS_FLAG)
            override fun onDraw(c: Canvas) {
                q.style = Paint.Style.STROKE; q.strokeWidth = 5f; q.color = Color.parseColor(hex)
                c.drawCircle(width / 2f, height / 2f, width / 2f - 6, q)
                c.drawCircle(width / 2f, height / 2f, 4f, q)
            }
        }
        val p = lp(s, s, true)
        p.x = (if (isCue) prefs.getFloat("ax", 300f) else prefs.getFloat("bx", 600f)).toInt() - s / 2
        p.y = (if (isCue) prefs.getFloat("ay", 800f) else prefs.getFloat("by", 500f)).toInt() - s / 2
        fun sync() {
            val cx = p.x + s / 2f; val cy = p.y + s / 2f
            if (isCue) { aim.ax = cx; aim.ay = cy } else { aim.bx = cx; aim.by = cy }
            aim.invalidate()
            prefs.edit().putFloat(if (isCue) "ax" else "bx", cx).putFloat(if (isCue) "ay" else "by", cy).apply()
        }
        var ox = 0f; var oy = 0f; var sx = 0; var sy = 0
        v.setOnTouchListener { _, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> { ox = e.rawX; oy = e.rawY; sx = p.x; sy = p.y }
                MotionEvent.ACTION_MOVE -> { p.x = sx + (e.rawX - ox).toInt(); p.y = sy + (e.rawY - oy).toInt()
                    wm.updateViewLayout(v, p); sync() }
            }
            true
        }
        add(v, p); sync()
    }

    private fun seek(label: String, max: Int, cur: Int, on: (Int) -> Unit): View {
        val l = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        l.addView(TextView(this).apply { text = label; setTextColor(Color.WHITE); textSize = 11f })
        l.addView(SeekBar(this).apply {
            this.max = max; progress = cur.coerceIn(0, max)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar?, v: Int, u: Boolean) { on(v); aim.invalidate() }
                override fun onStartTrackingTouch(s: SeekBar?) {}
                override fun onStopTrackingTouch(s: SeekBar?) {}
            })
        })
        return l
    }

    private fun panel() {
        val body = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        body.addView(seek("Length", 5000, aim.length.toInt()) { aim.length = it.toFloat(); prefs.edit().putFloat("len", aim.length).apply() })
        body.addView(seek("Thickness", 20, aim.thickness.toInt()) { aim.thickness = it.coerceAtLeast(1).toFloat(); prefs.edit().putFloat("th", aim.thickness).apply() })
        body.addView(seek("Transparency", 100, aim.alphaPct) { aim.alphaPct = it.coerceAtLeast(5); prefs.edit().putInt("al", aim.alphaPct).apply() })
        body.addView(seek("Bounces", 5, aim.bounces) { aim.bounces = it; prefs.edit().putInt("bn", it).apply() })
        body.addView(seek("Table edge", 25, (aim.inset * 100).toInt()) { aim.inset = it / 100f; prefs.edit().putFloat("in", aim.inset).apply() })
        body.addView(Button(this).apply { text = "Color"; setOnClickListener {
            ci = (ci + 1) % colors.size; aim.color = colors[ci]; aim.invalidate(); prefs.edit().putInt("ci", ci).apply() } })
        body.addView(Button(this).apply { text = "Close"; setOnClickListener { stopSelf() } })

        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setBackgroundColor(Color.parseColor("#CC0A1230")); setPadding(16, 8, 16, 8)
        }
        box.addView(Button(this).apply { text = "≡ Aim"; setOnClickListener {
            body.visibility = if (body.visibility == View.VISIBLE) View.GONE else View.VISIBLE } })
        box.addView(body)
        body.visibility = View.GONE
        val p = lp(520, -2, true).apply { gravity = Gravity.TOP or Gravity.END; y = 40 }
        add(box, p)
    }

    override fun onDestroy() {
        views.forEach { try { wm.removeView(it) } catch (_: Exception) {} }
        views.clear(); super.onDestroy()
    }
}
