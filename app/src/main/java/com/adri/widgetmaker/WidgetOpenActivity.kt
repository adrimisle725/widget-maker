package com.adri.widgetmaker

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.webkit.WebView
import android.widget.*

class WidgetOpenActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, -1)
        val p = getSharedPreferences("widgets", MODE_PRIVATE)
        val type = p.getString("type_$id", "Texto") ?: "Texto"
        val uri = p.getString("uri_$id", null)
        val body = p.getString("body_$id", "") ?: ""
        when (type) {
            "HTML" -> { val w = WebView(this); w.settings.javaScriptEnabled = true; w.settings.domStorageEnabled = true; w.loadDataWithBaseURL("https://widget.local/", body, "text/html", "UTF-8", null); setContentView(w) }
            "Texto" -> { val t = TextView(this).apply { text = body; textSize = 18f; setTextColor(0xFFFFFFFF.toInt()); setPadding(32, 48, 32, 48) }; setContentView(ScrollView(this).apply { setBackgroundColor(0xFF121212.toInt()); addView(t) }) }
            else -> {
                if (uri != null) {
                    val mime = try { contentResolver.getType(Uri.parse(uri)) } catch (_: Exception) { null } ?: when (type) { "Foto" -> "image/*"; "Video" -> "video/*"; "Música" -> "audio/*"; else -> "*/*" }
                    val i = Intent(Intent.ACTION_VIEW).apply { setDataAndType(Uri.parse(uri), mime); addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION) }
                    try { startActivity(i) } catch (_: Exception) { Toast.makeText(this, "No hay una app para abrir este archivo", Toast.LENGTH_LONG).show() }
                }
                finish()
            }
        }
    }
}
