package com.poolaim

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.parseColor("#0A1230"))
            setPadding(48, 48, 48, 48)
        }
        root.addView(TextView(this).apply {
            text = "POOL AIM ASSISTANT"; textSize = 24f
            setTextColor(Color.parseColor("#00E5FF")); gravity = Gravity.CENTER
        })
        fun btn(t: String, c: String, f: () -> Unit) = Button(this).apply {
            text = t; setTextColor(Color.BLACK); setBackgroundColor(Color.parseColor(c))
            setOnClickListener { f() }
        }.also {
            root.addView(it, LinearLayout.LayoutParams(-1, 160).apply { topMargin = 32 })
        }
        btn("1. Overlay permission", "#00E5FF") {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
        }
        btn("2. START", "#39FF14") {
            if (!Settings.canDrawOverlays(this)) {
                Toast.makeText(this, "Pehle overlay permission do", Toast.LENGTH_LONG).show()
            } else {
                if (Build.VERSION.SDK_INT >= 33)
                    requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
                startForegroundService(Intent(this, OverlayService::class.java))
            }
        }
        btn("STOP", "#FF5252") { stopService(Intent(this, OverlayService::class.java)) }
        setContentView(root)
    }
}
