package com.shadowsiul.alarm.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.view.View
import android.widget.RemoteViews
import com.shadowsiul.alarm.R

class StorageWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        val views = buildViews(context, StorageSpace.read(context))
        for (id in appWidgetIds) {
            appWidgetManager.updateAppWidget(id, views)
        }
    }

    companion object {
        private const val COLOR_FREE = 0xFFF4C95D.toInt()
        private const val COLOR_LOW = 0xFFE07A5F.toInt()

        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, StorageWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isEmpty()) return
            manager.updateAppWidget(component, buildViews(context, StorageSpace.read(context)))
        }

        private fun buildViews(context: Context, snapshot: StorageSnapshot?): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_storage)
            if (snapshot == null) {
                views.setTextViewText(R.id.storage_free, context.getString(R.string.storage_widget_unavailable))
                views.setTextColor(R.id.storage_free, COLOR_LOW)
                views.setTextViewText(R.id.storage_detail, "")
                showUsed(views, used = 0, low = false)
                views.setContentDescription(
                    R.id.widget_root,
                    context.getString(R.string.storage_widget_unavailable),
                )
            } else {
                val freeLabel = StorageSpace.formatBytes(snapshot.freeBytes)
                val totalLabel = StorageSpace.formatBytes(snapshot.totalBytes)
                val used = StorageSpace.usedPercent(snapshot.freeBytes, snapshot.totalBytes)
                val low = StorageSpace.isLow(snapshot.freeBytes, snapshot.totalBytes)
                views.setTextViewText(
                    R.id.storage_free,
                    context.getString(R.string.storage_widget_free, freeLabel),
                )
                views.setTextColor(R.id.storage_free, if (low) COLOR_LOW else COLOR_FREE)
                views.setTextViewText(
                    R.id.storage_detail,
                    context.getString(R.string.storage_widget_detail, totalLabel, used),
                )
                showUsed(views, used, low)
                views.setContentDescription(
                    R.id.widget_root,
                    context.getString(R.string.storage_widget_description_full, freeLabel, totalLabel, used),
                )
            }
            views.setOnClickPendingIntent(R.id.widget_root, storageSettingsIntent(context))
            return views
        }

        private fun showUsed(views: RemoteViews, used: Int, low: Boolean) {
            views.setProgressBar(R.id.storage_used, 100, used, false)
            views.setProgressBar(R.id.storage_used_low, 100, used, false)
            views.setViewVisibility(R.id.storage_used, if (low) View.GONE else View.VISIBLE)
            views.setViewVisibility(R.id.storage_used_low, if (low) View.VISIBLE else View.GONE)
        }

        private fun storageSettingsIntent(context: Context): PendingIntent {
            val intent = Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val resolved = intent.resolveActivity(context.packageManager) != null
            if (!resolved) intent.action = Settings.ACTION_SETTINGS
            return PendingIntent.getActivity(
                context,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }
    }
}
