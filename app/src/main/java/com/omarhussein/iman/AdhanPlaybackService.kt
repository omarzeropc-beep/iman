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
    data class Track(val id: String, val title: String, val region: String) {
        fun resourceId(context: Context): Int = context.resources.getIdentifier(id, "raw", context.packageName)
    }
    val tracks = listOf(
        Track("adhan_makkah_mala", "علي بن أحمد ملا · الحرم المكي", "مكة المكرمة · السعودية"),
        Track("adhan_makkah_ramadan", "محمد رمضان سعد · الحرم المكي", "مكة المكرمة · السعودية"),
        Track("adhan_makkah_fajr", "أذان الفجر · الحرم المكي", "مكة المكرمة · السعودية"),
        Track("adhan_madinah_1", "أذان الحرم المدني ١", "المدينة المنورة · السعودية"),
        Track("adhan_madinah_2", "أذان الحرم المدني ٢", "المدينة المنورة · السعودية"),
        Track("adhan_madinah_fajr", "أذان الفجر · الحرم المدني", "المدينة المنورة · السعودية"),
        Track("adhan_egypt_fajr", "أذان الفجر · القاهرة", "مصر"),
        Track("adhan_abdulbasit_1", "عبد الباسط عبد الصمد ١", "مصر"),
        Track("adhan_abdulbasit_2", "عبد الباسط عبد الصمد ٢", "مصر"),
        Track("adhan_abdulbasit_fajr", "عبد الباسط عبد الصمد · الفجر", "مصر"),
        Track("adhan_shuaisha", "أبو العينين شعيشع", "القاهرة · مصر"),
        Track("adhan_minshawi", "محمد صديق المنشاوي", "مصر"),
        Track("adhan_mustafa_ismail", "مصطفى إسماعيل", "مصر"),
        Track("adhan_mah_banna", "محمود علي البنا", "القاهرة · مصر"),
        Track("adhan_refaat", "محمد رفعت", "القاهرة · مصر"),
        Track("adhan_nuinaa", "أحمد نعينع", "مصر"),
        Track("adhan_nakshbandi", "الشيخ النقشبندي", "مصر"),
        Track("adhan_alafasy", "مشاري راشد العفاسي", "الكويت"),
        Track("adhan_alafasy_fajr", "مشاري العفاسي · الفجر", "الكويت"),
        Track("adhan_aqsa", "أذان المسجد الأقصى", "القدس · فلسطين"),
        Track("adhan_dubai", "أذان دبي", "الإمارات"),
        Track("adhan_turkey", "أذان تركيا", "تركيا"),
        Track("adhan_indonesia", "أذان إندونيسيا", "إندونيسيا"),
        Track("adhan_morocco", "أذان المغرب", "المغرب"),
        Track("adhan_pakistan", "أذان باكستان", "باكستان"),
        Track("adhan_syria", "أذان سوريا", "سوريا"),
        Track("adhan_tunisia", "أذان تونس", "تونس"),
        Track("adhan_algeria_fajr", "أذان الفجر", "الجزائر"),
        Track("adhan_kuwait", "أذان الكويت", "الكويت"),
        Track("adhan_qatar", "أذان قطر", "قطر")
    )
    fun selectedTrack(context: Context, prayer: String): Track {
        val prefs = context.getSharedPreferences("iman_settings", Context.MODE_PRIVATE)
        val chosen = prefs.getString("adhan_track_$prayer", null) ?: prefs.getString("adhan_track_default", null)
        return tracks.firstOrNull { it.id == chosen }
            ?: tracks.firstOrNull { prayer == "الفجر" && it.id == "adhan_egypt_fajr" }
            ?: tracks.first()
    }
}
class AdhanPlaybackService : Service() {
    private var player: MediaPlayer? = null
    private val channelId = "iman_adhan_playback"
    override fun onBind(intent: Intent?): IBinder? = null
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopPlayer(); stopForeground(STOP_FOREGROUND_REMOVE); stopSelf(); return START_NOT_STICKY
        }
        val prayer = intent?.getStringExtra(EXTRA_PRAYER) ?: "الصلاة"
        val resourceId = intent?.getIntExtra(EXTRA_RESOURCE, 0) ?: 0
        if (resourceId == 0) { stopSelf(); return START_NOT_STICKY }
        createChannel()
        val stopIntent = Intent(this, AdhanPlaybackService::class.java).setAction(ACTION_STOP)
        val stopPending = android.app.PendingIntent.getService(this, 9911, stopIntent,
            android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE)
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) Notification.Builder(this, channelId)
            else @Suppress("DEPRECATION") Notification.Builder(this)
        val notification = builder.setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("أذان صلاة " + prayer).setContentText("جاري تشغيل الأذان المحفوظ · إيمان")
            .setOngoing(true).addAction(android.R.drawable.ic_media_pause, "إيقاف الأذان", stopPending).build()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q)
            startForeground(9100, notification, android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        else startForeground(9100, notification)
        stopPlayer()
        val media = MediaPlayer.create(this, resourceId)
        if (media == null) { stopForeground(STOP_FOREGROUND_REMOVE); stopSelf(); return START_NOT_STICKY }
        player = media
        media.setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
        media.setOnCompletionListener { stopPlayer(); stopForeground(STOP_FOREGROUND_REMOVE); stopSelf() }
        media.setOnErrorListener { _, _, _ -> stopPlayer(); stopForeground(STOP_FOREGROUND_REMOVE); stopSelf(); true }
        media.start()
        return START_NOT_STICKY
    }
    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(channelId, "تشغيل الأذان", NotificationManager.IMPORTANCE_LOW))
    }
    private fun stopPlayer() {
        player?.let { runCatching { if (it.isPlaying) it.stop() }; it.release() }; player = null
    }
    override fun onDestroy() { stopPlayer(); super.onDestroy() }
    companion object {
        private const val ACTION_STOP = "com.omarhussein.iman.STOP_ADHAN"
        private const val EXTRA_PRAYER = "prayer_name"
        private const val EXTRA_RESOURCE = "audio_resource"
        fun start(context: Context, prayer: String, resourceId: Int) {
            val intent = Intent(context, AdhanPlaybackService::class.java)
                .putExtra(EXTRA_PRAYER, prayer).putExtra(EXTRA_RESOURCE, resourceId)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) context.startForegroundService(intent) else context.startService(intent)
        }
    }
}
