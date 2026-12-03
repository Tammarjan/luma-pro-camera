package com.lumapro.probe

import android.Manifest
import android.app.Activity
import android.content.ContentValues
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class ProbeActivity : Activity() {
    private lateinit var reportView: TextView
    private var latestReport = "No report yet. Tap Run Camera2 Probe."

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 24, 24, 24)
        }
        root.addView(TextView(this).apply {
            text = "LUMA CAMERA2 CAPABILITY PROBE"
            textSize = 20f
        })
        root.addView(Button(this).apply {
            text = "Run Camera2 Probe"
            setOnClickListener {
                if (ContextCompat.checkSelfPermission(this@ProbeActivity, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
                    ActivityCompat.requestPermissions(this@ProbeActivity, arrayOf(Manifest.permission.CAMERA), REQUEST_CAMERA)
                } else runProbe()
            }
        })
        root.addView(Button(this).apply {
            text = "Save report to Downloads"
            setOnClickListener { saveReport() }
        })
        root.addView(Button(this).apply {
            text = "Share report"
            setOnClickListener {
                if (latestReport.startsWith("No report yet")) {
                    Toast.makeText(this@ProbeActivity, "Run the probe first", Toast.LENGTH_SHORT).show()
                } else {
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "text/markdown"
                        putExtra(Intent.EXTRA_SUBJECT, "Redmi Camera2 capability report")
                        putExtra(Intent.EXTRA_TEXT, latestReport)
                    }
                    startActivity(Intent.createChooser(send, "Share Camera2 report"))
                }
            }
        })
        reportView = TextView(this).apply {
            textSize = 12f
            setTextIsSelectable(true)
            text = latestReport
            setPadding(0, 18, 0, 0)
        }
        root.addView(ScrollView(this).apply { addView(reportView) }, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun runProbe() {
        reportView.text = "Reading Camera2 characteristics…"
        Thread {
            val report = runCatching { CapabilityProbe(this).createReport() }
                .getOrElse { "# Probe failed\n\n${it.stackTraceToString()}" }
            runOnUiThread {
                latestReport = report
                reportView.text = report
                Toast.makeText(this, "Camera2 report generated", Toast.LENGTH_SHORT).show()
            }
        }.start()
    }

    private fun saveReport() {
        if (latestReport.startsWith("No report yet")) {
            Toast.makeText(this, "Run the probe first", Toast.LENGTH_SHORT).show()
            return
        }
        runCatching {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, "luma_capability_report.md")
                put(MediaStore.Downloads.MIME_TYPE, "text/markdown")
                if (Build.VERSION.SDK_INT >= 29) put(MediaStore.Downloads.RELATIVE_PATH, "Download/LumaProbe")
            }
            val uri = contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: error("Could not create Downloads file")
            contentResolver.openOutputStream(uri, "w")?.use { it.write(latestReport.toByteArray(Charsets.UTF_8)) } ?: error("Could not write report")
            Toast.makeText(this, "Saved to Downloads/LumaProbe", Toast.LENGTH_LONG).show()
        }.onFailure {
            Toast.makeText(this, "Save failed: ${it.message}", Toast.LENGTH_LONG).show()
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_CAMERA && grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) runProbe()
        else if (requestCode == REQUEST_CAMERA) Toast.makeText(this, "Camera permission is required", Toast.LENGTH_LONG).show()
    }

    companion object { private const val REQUEST_CAMERA = 1001 }
}
