package com.localalbum.camera

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.View
import android.widget.RemoteViews

internal object CategoryCaptureWidget {
    private const val PREFS = "category_capture_widgets"
    const val ACTION_EXTRA = "category_widget_action"
    const val CATEGORY_EXTRA = "category_widget_name"
    const val WIDGET_ID_EXTRA = "category_widget_id"
    const val ACTION_SELECT_CATEGORY = "select-category"
    const val ACTION_CAPTURE = "capture"

    fun saveCategory(context: Context, widgetId: Int, categoryName: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString("category_$widgetId", categoryName)
            .putBoolean("category_confirmed_$widgetId", true)
            .apply()
    }

    fun confirmCategory(context: Context, widgetId: Int, categoryName: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString("category_$widgetId", categoryName)
            .putBoolean("category_confirmed_$widgetId", true)
            .apply()
    }

    fun savedCategory(context: Context, widgetId: Int): String? =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("category_$widgetId", null)

    fun update(context: Context, manager: AppWidgetManager, widgetId: Int) {
        val categories = CategoryStore.load(context)
        val selectedCategory = savedCategory(context, widgetId)
            ?.takeIf { name -> categories.any { it.name == name } }
        val hasConfirmedCategory = selectedCategory != null && context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean("category_confirmed_$widgetId", false)
        val views = RemoteViews(context.packageName, R.layout.category_capture_widget)
        val options = manager.getAppWidgetOptions(widgetId)
        val minHeight = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT)
        views.setViewVisibility(
            R.id.widget_category_action,
            if (minHeight in 1 until 68) View.GONE else View.VISIBLE,
        )
        views.setImageViewResource(R.id.widget_icon, R.drawable.ic_category_camera)
        views.setTextViewText(
            R.id.widget_category_action,
            selectedCategory ?: context.getString(R.string.widget_choose_category),
        )
        fun intentFor(action: String, path: String, category: String? = null): PendingIntent {
            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(ACTION_EXTRA, action)
                putExtra(WIDGET_ID_EXTRA, widgetId)
                if (category != null) putExtra(CATEGORY_EXTRA, category)
                data = Uri.parse("takephoto://widget/$widgetId/$path")
            }
            return PendingIntent.getActivity(
                context,
                widgetId * 10 + if (action == ACTION_CAPTURE) 1 else 0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }
        val widgetIntent = if (hasConfirmedCategory) {
            intentFor(ACTION_CAPTURE, "capture", selectedCategory)
        } else {
            intentFor(ACTION_SELECT_CATEGORY, "select")
        }
        views.setOnClickPendingIntent(R.id.widget_root, widgetIntent)
        views.setOnClickPendingIntent(R.id.widget_category_action, widgetIntent)
        views.setOnClickPendingIntent(R.id.widget_icon, widgetIntent)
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
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            CategoryCaptureWidget.updateAll(context)
        } else {
            super.onReceive(context, intent)
        }
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { CategoryCaptureWidget.update(context, manager, it) }
    }

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, widgetId: Int, newOptions: android.os.Bundle) {
        CategoryCaptureWidget.update(context, manager, widgetId)
    }

    override fun onDeleted(context: Context, ids: IntArray) = CategoryCaptureWidget.delete(context, ids)
}
