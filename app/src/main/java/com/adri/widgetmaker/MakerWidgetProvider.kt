package com.adri.widgetmaker

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.RemoteViews

class MakerWidgetProvider : AppWidgetProvider() {
    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, o: android.os.Bundle) { render(context, manager, id) }
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) { ids.forEach { render(context, manager, it) } }
    companion object {
        fun render(context: Context, manager: AppWidgetManager, id: Int) {
            val p=context.getSharedPreferences("widgets", Context.MODE_PRIVATE)
            val v=RemoteViews(context.packageName, R.layout.widget_layout)
            val type=p.getString("type_$id", null)
            val title=p.getString("title_$id", "Haz clic para configurar") ?: "Haz clic para configurar"
            val body=p.getString("body_$id", "") ?: ""
            val uri=p.getString("uri_$id", null)
            v.setTextViewText(R.id.widget_title, if(type==null) "Widget Maker" else title)
            v.setTextViewText(R.id.widget_body, if(type==null) "Haz clic para configurar" else when(type) { "Música" -> "♫  $body"; "HTML" -> "HTML · toca para abrir"; "Foto" -> "Foto"; "Video" -> "▶ Video · toca para ver"; "Archivo" -> "Toca para abrir el archivo"; else -> body })
            val img=p.getString("img_$id", null)
            var bmp: android.graphics.Bitmap? = null
            if (img!=null) bmp=android.graphics.BitmapFactory.decodeFile(img)
            if (bmp!=null) { v.setImageViewBitmap(R.id.widget_image, bmp); v.setViewVisibility(R.id.widget_image, android.view.View.VISIBLE); if(type=="HTML"||type=="Foto") { v.setViewVisibility(R.id.widget_title, android.view.View.GONE); v.setViewVisibility(R.id.widget_body, android.view.View.GONE) } } else { v.setViewVisibility(R.id.widget_image, android.view.View.GONE); v.setViewVisibility(R.id.widget_title, android.view.View.VISIBLE); v.setViewVisibility(R.id.widget_body, android.view.View.VISIBLE) }
            val click=if(type==null) Intent(context, WidgetConfigActivity::class.java).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id) else Intent(context, WidgetOpenActivity::class.java).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id)
            click.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val pi=PendingIntent.getActivity(context,id,click,PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            v.setOnClickPendingIntent(R.id.widget_root,pi)
            manager.updateAppWidget(id,v)
        }
        fun refreshAll(context: Context) { val m=AppWidgetManager.getInstance(context); m.getAppWidgetIds(ComponentName(context,MakerWidgetProvider::class.java)).forEach { render(context,m,it) } }
    }
}
