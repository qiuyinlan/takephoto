package com.localalbum.camera

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.RemoteViews

internal object CategoryCaptureWidget {
    private const val PREFS = "category_capture_widgets"
    const val ACTION_EXTRA = "category_widget_action"
    const val CATEGORY_EXTRA = "category_widget_name"
    const val ACTION_CAPTURE = "capture"

    fun saveCategory(context: Context, widgetId: Int, categoryName: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString("category_$widgetId", categoryName).apply()
    }

    fun update(context: Context, manager: AppWidgetManager, widgetId: Int) {
        val categories = CategoryStore.load(context)
        val categoryName = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString("category_$widgetId", null)
            ?.takeIf { name -> categories.any { it.name == name } }
            ?: categories.firstOrNull()?.name
            ?: context.getString(R.string.widget_default_category)
        val views = RemoteViews(context.packageName, R.layout.category_capture_widget)
        views.setImageViewResource(R.id.widget_icon, R.drawable.ic_category_camera)
        views.setTextViewText(R.id.widget_title, context.getString(R.string.widget_category_name))
        views.setTextViewText(R.id.widget_category_action, context.getString(R.string.widget_action_label, categoryName))
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(ACTION_EXTRA, ACTION_CAPTURE)
            putExtra(CATEGORY_EXTRA, categoryName)
            data = Uri.parse("takephoto://widget/$widgetId")
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            widgetId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)
        manager.updateAppWidget(widgetId, views)
    }

    fun updateAll(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        manager.getAppWidgetIds(ComponentName(context, CategoryCaptureWidgetProvider::class.java))
            .forEach { update(context, manager, it) }
    }

    fun delete(context: Context, widgetIds: IntArray) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().also { editor ->
            widgetIds.forEach { editor.remove("category_$it") }
        }.apply()
    }
}

class CategoryCaptureWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { CategoryCaptureWidget.update(context, manager, it) }
    }

    override fun onDeleted(context: Context, ids: IntArray) = CategoryCaptureWidget.delete(context, ids)
}
