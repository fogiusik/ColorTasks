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
import java.util.*
import java.util.concurrent.Executors

class TasksWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { fetchAndUpdate(context, manager, it) }
    }

    companion object {
        private const val FIREBASE_URL = "https://colortasks-17d40-default-rtdb.firebaseio.com/schedule.json"
        private const val MY_PROXY = "https://ancient-bonus-84ef.vovalovepenis.workers.dev"
        
        private val executor = Executors.newSingleThreadExecutor()

        fun fetchAndUpdate(context: Context, manager: AppWidgetManager, widgetId: Int) {
            executor.execute {
                var errorText = ""
                try {
                    val encodedUrl = java.net.URLEncoder.encode(FIREBASE_URL, "UTF-8")
                    val url = URL("$MY_PROXY/?url=$encodedUrl")
                    
                    val conn = url.openConnection() as HttpURLConnection
                    conn.requestMethod = "GET"
                    conn.connectTimeout = 10000
                    conn.readTimeout = 10000
                    
                    if (conn.responseCode == 200) {
                        val response = conn.inputStream.bufferedReader().use { it.readText() }
                        val json = JSONObject(response)
                        
                        val colorHex = json.optString("color", "#FF5722")
                        val color = try { Color.parseColor(colorHex) } catch (e: Exception) { Color.parseColor("#FF5722") }

                        // 1. Парсим расписание на сегодня
                        val calendar = Calendar.getInstance()
                        val dayOfWeek = calendar.get(Calendar.DAY_OF_WEEK)
                        val todayRu = when (dayOfWeek) {
                            Calendar.MONDAY -> "Пн"
                            Calendar.TUESDAY -> "Вт"
                            Calendar.WEDNESDAY -> "Ср"
                            Calendar.THURSDAY -> "Чт"
                            Calendar.FRIDAY -> "Пт"
                            Calendar.SATURDAY -> "Сб"
                            else -> "Вс"
                        }

                        val scheduleList = mutableListOf<String>()
                        val daysObj = json.optJSONObject("days")
                        if (daysObj != null) {
                            val todayArr = daysObj.optJSONArray(todayRu)
                            if (todayArr != null) {
                                for (i in 0 until todayArr.length()) {
                                    val item = todayArr.getJSONObject(i)
                                    scheduleList.add("⏰ ${item.optString("start")}-${item.optString("end")} ${item.optString("subject")}")
                                }
                            }
                        }
                        
                        val scheduleText = if (scheduleList.isEmpty()) "Сегодня пар нет" else scheduleList.joinToString("\n")

                        // 2. Парсим задачи
                        val tasksArr = json.optJSONArray("tasks")
                        val tasksList = if (tasksArr != null) (0 until tasksArr.length()).map { tasksArr.getString(it) } else emptyList()
                        val tasksText = if (tasksList.isEmpty()) "Задач нет" else tasksList.joinToString("\n", prefix = "• ")

                        // 3. Обновляем виджет
                        val views = RemoteViews(context.packageName, R.layout.widget_layout)
                        views.setInt(R.id.widget_root, "setBackgroundColor", color)
                        views.setTextViewText(R.id.widget_schedule, "📅 $todayRu:\n$scheduleText")
                        views.setTextViewText(R.id.widget_tasks, "📝 Задачи:\n$tasksText")
                        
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

                // Если ошибка
                val views = RemoteViews(context.packageName, R.layout.widget_layout)
                views.setInt(R.id.widget_root, "setBackgroundColor", Color.parseColor("#B71C1C"))
                views.setTextViewText(R.id.widget_schedule, "Ошибка: $errorText")
                views.setTextViewText(R.id.widget_tasks, "Тапни для повтора.")
                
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
