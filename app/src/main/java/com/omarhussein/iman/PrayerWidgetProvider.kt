package com.omarhussein.iman

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import org.json.JSONObject

class PrayerWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { id -> updateWidget(context, manager, id) }
    }

    companion object {
        fun refreshAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, PrayerWidgetProvider::class.java))
            ids.forEach { updateWidget(context, manager, it) }
        }

        private fun updateWidget(context: Context, manager: AppWidgetManager, id: Int) {
            val prefs = context.getSharedPreferences("iman_settings", Context.MODE_PRIVATE)
            val city = prefs.getString("city", "القاهرة") ?: "القاهرة"
            val raw = prefs.getString("prayer_times_json", null)
            val times = runCatching {
                val json = JSONObject(raw ?: "{}")
                listOf("الفجر", "الظهر", "العصر", "المغرب", "العشاء").joinToString("   •   ") { name ->
                    name + "  " + json.optString(name, "--:--").take(5)
                }
            }.getOrDefault("افتح التطبيق لتحديث المواقيت")
            val views = RemoteViews(context.packageName, R.layout.widget_prayer_times)
            views.setTextViewText(R.id.widget_city, "مواقيت الصلاة · " + city)
            views.setTextViewText(R.id.widget_times, times)
            val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)
            if (launch != null) {
                val pending = PendingIntent.getActivity(context, 7400 + id, launch, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                views.setOnClickPendingIntent(R.id.widget_root, pending)
            }
            manager.updateAppWidget(id, views)
        }
    }
}
