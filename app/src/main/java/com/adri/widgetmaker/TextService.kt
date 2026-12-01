package com.adri.widgetmaker

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import android.widget.RemoteViewsService

class TextService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory = Factory(applicationContext, intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, -1))
    class Factory(val c: Context, val id: Int) : RemoteViewsFactory {
        var lines = listOf<String>()
        private fun load() { lines = (c.getSharedPreferences("widgets", 0).getString("body_$id", "") ?: "").split("\n") }
        override fun onCreate() { load() }
        override fun onDataSetChanged() { load() }
        override fun onDestroy() {}
        override fun getCount() = lines.size
        override fun getViewAt(p: Int): RemoteViews {
            val v = RemoteViews(c.packageName, R.layout.text_item)
            v.setTextViewText(R.id.item_text, lines[p].ifEmpty { " " })
            v.setOnClickFillInIntent(R.id.item_text, Intent())
            return v
        }
        override fun getLoadingView(): RemoteViews? = null
        override fun getViewTypeCount() = 1
        override fun getItemId(p: Int) = p.toLong()
        override fun hasStableIds() = true
    }
}
