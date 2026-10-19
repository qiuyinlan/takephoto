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

internal object OrganizerWidgetActions {
    const val EXTRA = "organizer_widget_action"
    const val PHOTOS = "organize-photos"
    const val VIDEOS = "organize-videos"
    const val GAME = "organize-game-photos"
}

private object OrganizerWidgetUpdater {
    fun updatePhotoVideo(context: Context, manager: AppWidgetManager, widgetId: Int) {
        val views = RemoteViews(context.packageName, R.layout.photo_video_organizer_widget)
        views.setOnClickPendingIntent(
            R.id.widget_photos_action,
            pendingIntent(context, widgetId, OrganizerWidgetActions.PHOTOS),
        )
        views.setOnClickPendingIntent(
            R.id.widget_videos_action,
            pendingIntent(context, widgetId, OrganizerWidgetActions.VIDEOS),
        )
        manager.updateAppWidget(widgetId, views)
    }

    fun updateGame(context: Context, manager: AppWidgetManager, widgetId: Int) {
        val views = RemoteViews(context.packageName, R.layout.game_photo_organizer_widget)
        val minHeight = manager.getAppWidgetOptions(widgetId)
            .getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT)
        views.setViewVisibility(
            R.id.widget_game_action,
            if (minHeight in 1 until 68) View.GONE else View.VISIBLE,
        )
        views.setOnClickPendingIntent(
            R.id.widget_root,
            pendingIntent(context, widgetId, OrganizerWidgetActions.GAME),
        )
        manager.updateAppWidget(widgetId, views)
    }

    fun updatePhotoVideoAll(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        manager.getAppWidgetIds(ComponentName(context, PhotoVideoOrganizerWidgetProvider::class.java))
            .forEach { updatePhotoVideo(context, manager, it) }
    }

    fun updateGameAll(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        manager.getAppWidgetIds(ComponentName(context, GamePhotoOrganizerWidgetProvider::class.java))
            .forEach { updateGame(context, manager, it) }
    }

    private fun pendingIntent(context: Context, widgetId: Int, action: String): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(OrganizerWidgetActions.EXTRA, action)
            data = Uri.parse("takephoto://organizer-widget/$widgetId/$action")
        }
        return PendingIntent.getActivity(
            context,
            widgetId * 10 + action.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}

class PhotoVideoOrganizerWidgetProvider : AppWidgetProvider() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            OrganizerWidgetUpdater.updatePhotoVideoAll(context)
        } else {
            super.onReceive(context, intent)
        }
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { OrganizerWidgetUpdater.updatePhotoVideo(context, manager, it) }
    }

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, widgetId: Int, newOptions: android.os.Bundle) {
        OrganizerWidgetUpdater.updatePhotoVideo(context, manager, widgetId)
    }
}

class GamePhotoOrganizerWidgetProvider : AppWidgetProvider() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            OrganizerWidgetUpdater.updateGameAll(context)
        } else {
            super.onReceive(context, intent)
        }
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { OrganizerWidgetUpdater.updateGame(context, manager, it) }
    }

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, widgetId: Int, newOptions: android.os.Bundle) {
        OrganizerWidgetUpdater.updateGame(context, manager, widgetId)
    }
}
