package com.example.colortasks

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.widget.RemoteViews
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.Executors

class TasksWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { fetchAndUpdate(context, manager, it) }
    }

    companion object {
        // ТВОЙ URL FIREBASE
        private const val FIREBASE_URL = "https://colortasks-17d40-default-rtdb.firebaseio.com/schedule.json"
        private val client = OkHttpClient()
        private val executor = Executors.newSingleThreadExecutor()

        fun fetchAndUpdate(context: Context, manager: AppWidgetManager, widgetId: Int) {
            executor.execute {
                try {
                    val req = Request.Builder().url(FIREBASE_URL).build()
                    val resp = client.newCall(req).execute().body?.string() ?: "{}"
                    val json = JSONObject(resp)
                    val tasksArr = json.optJSONArray("tasks")
                    val tasks = if (tasksArr != null) (0 until tasksArr.length()).map { tasksArr.getString(it) } else emptyList()
                    val colorHex = json.optString("color", "#FF5722")
                    val color = try { Color.parseColor(colorHex) } catch (e: Exception) { Color.parseColor("#FF5722") }

                    val views = RemoteViews(context.packageName, R.layout.widget_layout)
                    views.setInt(R.id.widget_root, "setBackgroundColor", color)
                    val text = if (tasks.isEmpty()) "Пусто. Пиши боту: /add Дело" else tasks.joinToString("\n", prefix = "• ")
                    views.setTextViewText(R.id.widget_body, text)
                    
                    val intent = Intent(context, TasksWidget::class.java).apply {
                        action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                        putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, intArrayOf(widgetId))
                    }
                    val pi = PendingIntent.getBroadcast(context, widgetId, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                    views.setOnClickPendingIntent(R.id.widget_root, pi)
                    
                    manager.updateAppWidget(widgetId, views)
                } catch (e: Exception) {
                    val views = RemoteViews(context.packageName, R.layout.widget_layout)
                    views.setTextViewText(R.id.widget_body, "Ошибка сети. Тапни для повтора.")
                    manager.updateAppWidget(widgetId, views)
                }
            }
        }
    }
}
