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
        // Ссылка на твою базу Firebase
        private const val FIREBASE_URL = "https://colortasks-17d40-default-rtdb.firebaseio.com/schedule.json"
        
        // Твой личный прокси в Cloudflare (я убрал лишние кавычки)
        private const val MY_PROXY = "https://ancient-bonus-84ef.vovalovepenis.workers.dev"
        
        private val executor = Executors.newSingleThreadExecutor()

        fun fetchAndUpdate(context: Context, manager: AppWidgetManager, widgetId: Int) {
            executor.execute {
                var errorText = ""
                try {
                    // Кодируем ссылку, чтобы прокси её понял
                    val encodedUrl = java.net.URLEncoder.encode(FIREBASE_URL, "UTF-8")
                    // Стучимся на твой прокси
                    val url = URL("$MY_PROXY/?url=$encodedUrl")
                    
                    val conn = url.openConnection() as HttpURLConnection
                    conn.requestMethod = "GET"
                    conn.connectTimeout = 10000
                    conn.readTimeout = 10000
                    
                    if (conn.responseCode == 200) {
                        val response = conn.inputStream.bufferedReader().use { it.readText() }
                        val json = JSONObject(response)
                        val tasksArr = json.optJSONArray("tasks")
                        val tasks = if (tasksArr != null) (0 until tasksArr.length()).map { tasksArr.getString(it) } else emptyList()
                        val colorHex = json.optString("color", "#FF5722")
                        val color = try { Color.parseColor(colorHex) } catch (e: Exception) { Color.parseColor("#FF5722") }

                        val views = RemoteViews(context.packageName, R.layout.widget_layout)
                        views.setInt(R.id.widget_root, "setBackgroundColor", color)
                        
                        // Формируем текст для виджета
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
                        errorText = "Proxy HTTP ${conn.responseCode}"
                    }
                } catch (e: Exception) {
                    errorText = e.localizedMessage ?: "Unknown Error"
                }

                // Если ошибка — показываем на виджете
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
