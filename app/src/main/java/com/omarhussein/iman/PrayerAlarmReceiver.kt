package com.omarhussein.iman

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import org.json.JSONObject
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter

private const val PRAYER_CHANNEL = "iman_prayer_alerts"

fun schedulePrayerAlerts(context: Context, times: Map<String, String>, enabled: Boolean) {
    context.getSharedPreferences("iman_settings", Context.MODE_PRIVATE).edit()
        .putString("prayer_times_json", JSONObject(times).toString()).apply()
    PrayerWidgetProvider.refreshAll(context)
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val names = listOf("الفجر", "الظهر", "العصر", "المغرب", "العشاء")
    names.forEachIndexed { index, name ->
        val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
            putExtra("prayer_name", name)
        }
        val pending = PendingIntent.getBroadcast(
            context, 7200 + index, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pending)
        if (enabled) {
            val raw = times[name]?.take(5) ?: return@forEachIndexed
            val time = runCatching { LocalTime.parse(raw, DateTimeFormatter.ofPattern("HH:mm")) }.getOrNull() ?: return@forEachIndexed
            var next = LocalDateTime.now().withHour(time.hour).withMinute(time.minute).withSecond(0).withNano(0)
            if (!next.isAfter(LocalDateTime.now())) next = next.plusDays(1)
            alarmManager.setInexactRepeating(
                AlarmManager.RTC_WAKEUP,
                next.atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli(),
                AlarmManager.INTERVAL_DAY,
                pending
            )
        }
    }
}

class PrayerAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(PRAYER_CHANNEL, "تنبيهات الصلاة", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "تنبيه عند دخول وقت الصلاة"
                    enableVibration(true)
                }
            )
        }
        val prayerName = intent.getStringExtra("prayer_name") ?: "الصلاة"
        val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)
        val contentIntent = launch?.let {
            PendingIntent.getActivity(context, 8100, it, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        }
        val notification = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(context, PRAYER_CHANNEL)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(context)
        }.setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("حان الآن وقت صلاة $prayerName")
            .setContentText("حيّ على الصلاة")
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()
        manager.notify(9000 + prayerName.hashCode(), notification)
        val prefs = context.getSharedPreferences("iman_settings", Context.MODE_PRIVATE)
        if (prefs.getBoolean("adhan_audio_enabled", false)) {
            val track = AdhanAudioCatalog.selectedTrack(context, prayerName)
            val resourceId = track.resourceId(context)
            if (resourceId != 0) runCatching { AdhanPlaybackService.start(context, prayerName, resourceId) }
        }
    }
}

class PrayerBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val prefs = context.getSharedPreferences("iman_settings", Context.MODE_PRIVATE)
        if (!prefs.getBoolean("prayer_alerts", false)) return
        val city = prefs.getString("city", "القاهرة") ?: "القاهرة"
        val times = runCatching { calculatePrayerTimesLocal(city) }.getOrNull() ?: return
        prefs.edit().putString("prayer_times_json", JSONObject(times).toString())
            .putString("cached_prayer_times", JSONObject(times).toString())
            .putString("cached_prayer_city", city)
            .putString("cached_prayer_date", java.time.LocalDate.now().toString()).apply()
        schedulePrayerAlerts(context, times, true)
    }
}
