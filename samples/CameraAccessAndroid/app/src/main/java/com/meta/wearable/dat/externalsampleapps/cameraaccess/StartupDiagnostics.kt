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
        val email = android.widget.EditText(this).apply { hint = "EDITH email"; inputType = 33 }
        val password = android.widget.EditText(this).apply { hint = "Password"; inputType = 129 }
        val status = TextView(this).apply { text = "Private EDITH backend connection test" }
        layout.addView(email)
        layout.addView(password)
        layout.addView(android.widget.Button(this).apply {
            text = "Connect EDITH"
            setOnClickListener {
                val e = email.text.toString().trim()
                val p = password.text.toString()
                isEnabled = false
                status.text = "Connecting..."
                Thread {
                    try {
                        val base = "https://isntmacnfopdrfdsbdyy.supabase.co"
                        val key = "sb_publishable_tIEBBegrGZOLY2QB9zcIsQ_ZYWVpkSj"
                        fun post(path: String, body: String, token: String?): org.json.JSONObject {
                            val c = java.net.URL(base + path).openConnection() as java.net.HttpURLConnection
                            try {
                                c.requestMethod = "POST"
                                c.connectTimeout = 15000
                                c.readTimeout = 20000
                                c.doOutput = true
                                c.setRequestProperty("apikey", key)
                                c.setRequestProperty("Content-Type", "application/json")
                                if (token != null) c.setRequestProperty("Authorization", "Bearer " + token)
                                c.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
                                val http = c.responseCode
                                if (http !in 200..299) throw IllegalStateException("Connection failed (HTTP " + http + ")")
                                return org.json.JSONObject(c.inputStream.bufferedReader().use { it.readText() })
                            } finally { c.disconnect() }
                        }
                        val login = post("/auth/v1/token?grant_type=password", org.json.JSONObject().put("email", e).put("password", p).toString(), null)
                        val token = login.getString("access_token")
                        post("/functions/v1/edith-realtime", "{}", token)
                        runOnUiThread { password.text.clear(); status.text = "EDITH authentication and AI session verified. Voice transport is not connected yet."; isEnabled = true }
                    } catch (error: Exception) {
                        runOnUiThread { status.text = error.message ?: "Connection failed"; isEnabled = true }
                    }
                }.start()
            }
        })
        layout.addView(status)
        layout.addView(ScrollView(this).apply { addView(label) })
        setContentView(layout)
    }
}
