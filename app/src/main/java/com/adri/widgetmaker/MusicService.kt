package com.adri.widgetmaker

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.IBinder

class MusicService : Service() {
    companion object { var player: MediaPlayer? = null; var currentId = -1 }
    override fun onBind(i: Intent?): IBinder? = null
    private fun setState(id: Int, playing: Boolean) {
        getSharedPreferences("widgets", MODE_PRIVATE).edit().putBoolean("playing_$id", playing).apply()
        MakerWidgetProvider.render(this, AppWidgetManager.getInstance(this), id)
    }
    private fun release() {
        try { player?.stop() } catch (_: Exception) {}
        player?.release(); player = null
        if (currentId != -1) setState(currentId, false)
        currentId = -1
    }
    override fun onStartCommand(i: Intent?, f: Int, s: Int): Int {
        val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        val b = if (Build.VERSION.SDK_INT >= 26) { nm.createNotificationChannel(NotificationChannel("music", "Música", NotificationManager.IMPORTANCE_LOW)); Notification.Builder(this, "music") } else Notification.Builder(this)
        val n = b.setSmallIcon(android.R.drawable.ic_media_play).setContentTitle("Widget Maker").setContentText("Música del widget").build()
        if (Build.VERSION.SDK_INT >= 29) startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK) else startForeground(1, n)
        val id = i?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, -1) ?: -1
        if (i?.action == "STOP" || id == -1) { release(); stopForeground(true); stopSelf(); return START_NOT_STICKY }
        val uri = getSharedPreferences("widgets", MODE_PRIVATE).getString("uri_$id", null)
        if (uri == null) { stopForeground(true); stopSelf(); return START_NOT_STICKY }
        try {
            if (currentId != id || player == null) {
                release()
                player = MediaPlayer().apply {
                    setDataSource(this@MusicService, Uri.parse(uri)); prepare(); start()
                    setOnCompletionListener { release(); stopForeground(true); stopSelf() }
                }
                currentId = id; setState(id, true)
            } else {
                val p = player!!
                if (p.isPlaying) { p.pause(); setState(id, false) } else { p.start(); setState(id, true) }
            }
        } catch (e: Exception) { release(); stopForeground(true); stopSelf() }
        return START_NOT_STICKY
    }
    override fun onDestroy() { release(); super.onDestroy() }
}
