package com.adri.widgetmaker

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.view.View
import android.widget.RemoteViews

class MakerWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) { ids.forEach { render(context, manager, it) } }
    override fun onDeleted(context: Context, ids: IntArray) {
        val e = context.getSharedPreferences("widgets", Context.MODE_PRIVATE).edit()
        ids.forEach { id -> listOf("type", "title", "body", "uri", "img", "name", "playing").forEach { e.remove("${it}_$id") } }
        e.apply()
    }
    companion object {
        fun render(context: Context, manager: AppWidgetManager, id: Int) {
            val p = context.getSharedPreferences("widgets", Context.MODE_PRIVATE)
            val v = RemoteViews(context.packageName, R.layout.widget_layout)
            val type = p.getString("type_$id", null)
            val title = p.getString("title_$id", "") ?: ""
            val img = p.getString("img_$id", null)
            val playing = p.getBoolean("playing_$id", false)
            fun show(viewId: Int, on: Boolean) = v.setViewVisibility(viewId, if (on) View.VISIBLE else View.GONE)
            show(R.id.widget_image, false); show(R.id.widget_list, false); show(R.id.widget_music, false)
            show(R.id.widget_title, true); show(R.id.widget_body, true)
            when (type) {
                null -> { v.setTextViewText(R.id.widget_title, "Widget Maker"); v.setTextViewText(R.id.widget_body, "Haz clic para configurar") }
                "Foto", "HTML" -> {
                    val bmp = img?.let { BitmapFactory.decodeFile(it) }
                    if (bmp != null) { v.setImageViewBitmap(R.id.widget_image, bmp); show(R.id.widget_image, true); show(R.id.widget_title, false); show(R.id.widget_body, false) }
                    else { v.setTextViewText(R.id.widget_title, title); v.setTextViewText(R.id.widget_body, "Toca para abrir") }
                }
                "Video" -> {
                    val bmp = img?.let { BitmapFactory.decodeFile(it) }
                    if (bmp != null) { v.setImageViewBitmap(R.id.widget_image, bmp); show(R.id.widget_image, true) }
                    show(R.id.widget_title, false); v.setTextViewText(R.id.widget_body, "▶  $title · toca para reproducir")
                }
                "Archivo" -> { v.setTextViewText(R.id.widget_title, "📄 $title"); v.setTextViewText(R.id.widget_body, "Toca para abrir") }
                "Música" -> {
                    v.setTextViewText(R.id.widget_title, "♫ $title"); v.setTextViewText(R.id.widget_body, if (playing) "Reproduciendo" else "Listo para reproducir")
                    show(R.id.widget_music, true)
                    v.setImageViewResource(R.id.btn_play, if (playing) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play)
                    val flag = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    fun svc(action: String, code: Int): PendingIntent {
                        val i = Intent(context, MusicService::class.java).setAction(action).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                        return if (Build.VERSION.SDK_INT >= 26) PendingIntent.getForegroundService(context, id * 10 + code, i, flag) else PendingIntent.getService(context, id * 10 + code, i, flag)
                    }
                    v.setOnClickPendingIntent(R.id.btn_play, svc("TOGGLE", 1))
                    v.setOnClickPendingIntent(R.id.btn_stop, svc("STOP", 2))
                }
                "Texto" -> {
                    show(R.id.widget_title, false); show(R.id.widget_body, false); show(R.id.widget_list, true)
                    val si = Intent(context, TextService::class.java).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                    si.data = Uri.parse(si.toUri(Intent.URI_INTENT_SCHEME))
                    v.setRemoteAdapter(R.id.widget_list, si)
                }
            }
            val click = if (type == null) Intent(context, WidgetConfigActivity::class.java) else Intent(context, WidgetOpenActivity::class.java)
            click.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id).setData(Uri.parse("widget://$id")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            v.setOnClickPendingIntent(R.id.widget_root, PendingIntent.getActivity(context, id, click, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
            if (type == "Texto") {
                val mutable = if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0
                v.setPendingIntentTemplate(R.id.widget_list, PendingIntent.getActivity(context, id + 100000, click, PendingIntent.FLAG_UPDATE_CURRENT or mutable))
            }
            manager.updateAppWidget(id, v)
            if (type == "Texto") manager.notifyAppWidgetViewDataChanged(id, R.id.widget_list)
        }
    }
}
