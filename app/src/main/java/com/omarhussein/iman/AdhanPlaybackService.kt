package com.omarhussein.iman

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Build
import android.os.IBinder

object AdhanAudioCatalog {
    data class Track(val prayer: String, val url: String)
    val tracks = listOf(
        Track("الفجر", "https://archive.org/download/adhan.recordings.from.doha.qatar/Adhan_Doha_Qatar_01_Fajr_Adhan.mp3"),
        Track("الظهر", "https://archive.org/download/adhan.recordings.from.doha.qatar/Adhan_Doha_Qatar_02_Dhuhr_Adhan.mp3"),
        Track("العصر", "https://archive.org/download/adhan.recordings.from.doha.qatar/Adhan_Doha_Qatar_03_Asr_Adhan.mp3"),
        Track("المغرب", "https://archive.org/download/adhan.recordings.from.doha.qatar/Adhan_Doha_Qatar_04_Maghrib_Adhan.mp3"),
        Track("العشاء", "https://archive.org/download/adhan.recordings.from.doha.qatar/Adhan_Doha_Qatar_05_Isha_Adhan.mp3")
    )
    fun urlForPrayer(prayer: String): String? = tracks.firstOrNull { it.prayer == prayer }?.url
}

class AdhanPlaybackService : Service() {
    private var player: MediaPlayer? = null
    private val channelId = "iman_adhan_playback"
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopPlayer()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }
        val prayer = intent?.getStringExtra(EXTRA_PRAYER) ?: "الصلاة"
        val url = intent?.getStringExtra(EXTRA_URL)
        if (url.isNullOrBlank()) { stopSelf(); return START_NOT_STICKY }
        createChannel()
        val stopIntent = Intent(this, AdhanPlaybackService::class.java).setAction(ACTION_STOP)
        val stopPending = android.app.PendingIntent.getService(this, 9911, stopIntent,
            android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE)
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) Notification.Builder(this, channelId)
            else @Suppress("DEPRECATION") Notification.Builder(this)
        val notification = builder.setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("أذان صلاة " + prayer)
            .setContentText("جاري تشغيل الأذان · إيمان")
            .setOngoing(true)
            .addAction(android.R.drawable.ic_media_pause, "إيقاف الأذان", stopPending)
            .build()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(9100, notification, android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        } else startForeground(9100, notification)
        stopPlayer()
        val media = MediaPlayer()
        player = media
        media.setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
        media.setOnPreparedListener { it.start() }
        media.setOnCompletionListener {
            stopPlayer()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
        media.setOnErrorListener { _, _, _ ->
            stopPlayer()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            true
        }
        try { media.setDataSource(url); media.prepareAsync() }
        catch (_: Exception) {
            stopPlayer()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
        return START_NOT_STICKY
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(channelId, "تشغيل الأذان", NotificationManager.IMPORTANCE_LOW))
        }
    }
    private fun stopPlayer() {
        player?.let { runCatching { if (it.isPlaying) it.stop() }; it.release() }
        player = null
    }
    override fun onDestroy() { stopPlayer(); super.onDestroy() }

    companion object {
        private const val ACTION_STOP = "com.omarhussein.iman.STOP_ADHAN"
        private const val EXTRA_PRAYER = "prayer_name"
        private const val EXTRA_URL = "audio_url"
        fun start(context: Context, prayer: String, url: String) {
            val intent = Intent(context, AdhanPlaybackService::class.java)
                .putExtra(EXTRA_PRAYER, prayer).putExtra(EXTRA_URL, url)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) context.startForegroundService(intent)
            else context.startService(intent)
        }
    }
}
