package com.example.colortasks

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity

class WidgetConfigActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Получаем ID виджета, который нас вызвал
        val widgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        
        // Запускаем обновление через наш TasksWidget (у которого есть права сети)
        if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            TasksWidget.fetchAndUpdate(this, AppWidgetManager.getInstance(this), widgetId)
        }
        
        // Сразу закрываемся, чтобы пользователь не видел белого экрана
        finish()
    }
}
