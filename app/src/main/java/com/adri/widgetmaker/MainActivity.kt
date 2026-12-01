package com.adri.widgetmaker

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.*

class MainActivity : Activity() {
    private lateinit var list: LinearLayout
    override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); render() }
    override fun onResume() { super.onResume(); if (::list.isInitialized) render() }
    private fun render() {
        val outer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(24, 28, 24, 24); setBackgroundColor(0xFF121212.toInt()) }
        outer.addView(TextView(this).apply { text="Widget Maker"; textSize=28f; setTextColor(0xFFFFFFFF.toInt()); setTypeface(null, 1) })
        outer.addView(TextView(this).apply { text="Tus widgets"; textSize=17f; setPadding(0, 18, 0, 12); setTextColor(0xFFB0B8D0.toInt()) })
        list = LinearLayout(this).apply { orientation=LinearLayout.VERTICAL }
        outer.addView(list, LinearLayout.LayoutParams(-1, 0, 1f))
        val scroll = ScrollView(this); scroll.addView(outer); setContentView(scroll)
        list.removeAllViews()
        val prefs=getSharedPreferences("widgets", MODE_PRIVATE)
        val ids=AppWidgetManager.getInstance(this).getAppWidgetIds(ComponentName(this, MakerWidgetProvider::class.java))
        val configured=ids.filter { prefs.contains("type_$it") }
        if (configured.isEmpty()) list.addView(TextView(this).apply { text="Todavía no has creado widgets.\n\nMantén pulsada la pantalla de inicio, abre Widgets y elige Widget Maker. Al añadir uno, podrás escoger qué muestra y cómo se ve."; textSize=16f; setTextColor(0xFFD0D5E8.toInt()); setPadding(16,20,16,20) })
        configured.forEach { id ->
            val title=prefs.getString("title_$id", "Mi widget") ?: "Mi widget"
            val kind=prefs.getString("type_$id", "Texto") ?: "Texto"
            val card=LinearLayout(this).apply { orientation=LinearLayout.HORIZONTAL; gravity=Gravity.CENTER_VERTICAL; setPadding(16,14,8,14); setBackgroundColor(0xFF1E2233.toInt()) }
            val label=TextView(this).apply { text="$title\n$kind · Widget #$id"; textSize=15f; setTextColor(0xFFFFFFFF.toInt()) }
            card.addView(label, LinearLayout.LayoutParams(0, -2, 1f))
            card.addView(Button(this).apply { text="Editar"; setOnClickListener { startActivity(Intent(this@MainActivity, WidgetConfigActivity::class.java).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id)) } })
            list.addView(card, LinearLayout.LayoutParams(-1,-2).apply { bottomMargin=10 })
        }
    }
}
