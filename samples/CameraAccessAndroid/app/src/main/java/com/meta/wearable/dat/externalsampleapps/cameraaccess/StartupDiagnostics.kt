package com.meta.wearable.dat.externalsampleapps.cameraaccess

import android.app.Application
import android.app.Activity
import android.os.Bundle
import android.widget.TextView
import android.widget.ScrollView
import android.content.Intent
import android.content.ClipboardManager
import android.content.ClipData
import android.content.Context
import java.io.File

class StartupDiagnostics : Application() {
    override fun onCreate() {
        super.onCreate()
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            try {
                File(filesDir, "startup-crash.txt").writeText(error.stackTraceToString())
            } catch (_: Throwable) {}
            previous?.uncaughtException(thread, error)
        }
    }
}

class DiagnosticLauncher : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val file = File(filesDir, "startup-crash.txt")
        val layout = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            setPadding(32, 64, 32, 32)
        }
        val report = if (file.exists()) file.readText() else "No crash recorded yet. Tap Launch VisionClaw. If it closes, reopen this app to see the report."
        val label = TextView(this).apply { text = report; setTextIsSelectable(true) }
        layout.addView(android.widget.Button(this).apply {
            text = "Copy diagnostic report"
            setOnClickListener {
                (getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("Crash report", report))
            }
        })
        layout.addView(android.widget.Button(this).apply {
            text = "Launch VisionClaw"
            setOnClickListener { startActivity(Intent(this@DiagnosticLauncher, MainActivity::class.java)); finish() }
        })
        layout.addView(ScrollView(this).apply { addView(label) })
        setContentView(layout)
    }
}
