package com.example.colortasks

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.widget.RemoteViews
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

class TasksWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { fetchAndUpdate(context, manager, it) }
    }

    companion object {
        // ТУТ ТВОЙ IP И ДОМЕН
        private const val FIREBASE_IP = "34.120.160.131" 
        private val HOST_DOMAIN = "colortasks-17d40-default-rtdb.firebaseio.com"
        private val executor = Executors.newSingleThreadExecutor()

        fun fetchAndUpdate(context: Context, manager: AppWidgetManager, widgetId: Int) {
            executor.execute {
                var errorText = ""
                try {
                    // Стучимся напрямую на IP
                    val url = URL("https://$FIREBASE_IP/schedule.json")
                    val conn = url.openConnection() as HttpURLConnection
                    conn.requestMethod = "GET"
                    conn.connectTimeout = 8000
                    conn.readTimeout = 8000
                    // Передаем домен в заголовке, чтобы сервер Firebase понял, к кому мы пришли
                    conn.setRequestProperty("Host", HOST_DOMAIN) 
                    
                    if (conn.responseCode == 200) {
                        val response = conn.inputStream.bufferedReader().use { it.readText() }
                        val json = JSONObject(response)
                        val tasksArr = json.optJSONArray("tasks")
                        val tasks = if (tasksArr != null) (0 until tasksArr.length()).map { tasksArr.getString(it) } else emptyList()
                        val colorHex = json.optString("color", "#FF5722")
                        val color = try { Color.parseColor(colorHex) } catch (e: Exception) { Color.parseColor("#FF5722") }

                        val views = RemoteViews(context.packageName, R.layout.widget_layout)
                        views.setInt(R.id.widget_root, "setBackgroundColor", color)
                        val text = if (tasks.isEmpty()) "Пусто. Пиши боту: /add Дело" else tasks.joinToString("\n", prefix = "• ")
                        views.setTextViewText(R.id.widget_body, text)
                        
                        val intent = Intent(context, WidgetConfigActivity::class.java).apply {
                            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                        }
                        val pi = PendingIntent.getActivity(context, widgetId, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                        views.setOnClickPendingIntent(R.id.widget_root, pi)
                        
                        manager.updateAppWidget(widgetId, views)
                        return@execute
                    } else {
                        errorText = "HTTP ${conn.responseCode}"
                    }
                } catch (e: Exception) {
                    errorText = e.localizedMessage ?: "Unknown Error"
                }

                // Если ошибка — показываем её
                val views = RemoteViews(context.packageName, R.layout.widget_layout)
                views.setInt(R.id.widget_root, "setBackgroundColor", Color.parseColor("#B71C1C"))
                views.setTextViewText(R.id.widget_body, "Ошибка: $errorText\nТапни для повтора.")
                
                val intent = Intent(context, WidgetConfigActivity::class.java).apply {
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                }
                val pi = PendingIntent.getActivity(context, widgetId, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                views.setOnClickPendingIntent(R.id.widget_root, pi)
                
                manager.updateAppWidget(widgetId, views)
            }
        }
    }
}
