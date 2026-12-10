package com.example.colortasks

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity

class WidgetConfigActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        val widgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        
        // Если нас вызвали для добавления виджета (а не для обновления)
        if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            // Говорим системе: "Всё ок, виджет можно ставить!"
            val resultValue = Intent()
            resultValue.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
            setResult(RESULT_OK, resultValue)
            
            // Запускаем загрузку данных
            TasksWidget.fetchAndUpdate(this, AppWidgetManager.getInstance(this), widgetId)
        }
        
        // Закрываем экран
        finish()
    }
}
