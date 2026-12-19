package com.developer.currency.core.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.developer.currency.R
import com.developer.common.Utils
import com.developer.designsystem.icons.flagRes
import io.paperdb.Paper

open class AppWidget : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        render(context, appWidgetManager, appWidgetIds)
    }

    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH) {
            refresh(context)
        }
    }

    companion object {
        private const val ACTION_REFRESH = "com.developer.currency.widget.REFRESH"

        fun refresh(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val appWidgetIds = manager.getAppWidgetIds(ComponentName(context, AppWidget::class.java))
            if (appWidgetIds.isNotEmpty()) {
                render(context, manager, appWidgetIds)
            }
        }

        private fun formatDate(date: String): String =
            runCatching { Utils.getDateFormat(date) }.getOrDefault(date)

        private fun render(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray,
        ) {
            Paper.init(context)
            val book = Paper.book()
            val charCode = book.read<String>("charcode") ?: "USD"
            val nominal = book.read<String>("nominal") ?: "1"
            val value = book.read<String>("value") ?: "—"
            val date = book.read<String>("dat").orEmpty()

            val views = RemoteViews(context.packageName, R.layout.app_widget)
            views.setImageViewResource(R.id.appwidget_image, flagRes(charCode))
            views.setTextViewText(R.id.appwidget_textnominal, "$nominal $charCode")
            views.setTextViewText(R.id.appwidget_textCode, charCode)
            views.setTextViewText(R.id.appwidget_textnominaltj, value)
            views.setTextViewText(R.id.appwidget_textnominalCode, "TJS")
            views.setTextViewText(
                R.id.datet,
                if (date.isBlank()) {
                    context.getString(R.string.widget_title)
                } else {
                    context.getString(R.string.widget_rate_date, formatDate(date))
                },
            )

            val refreshIntent =
                Intent(context, AppWidget::class.java).apply {
                    action = ACTION_REFRESH
                }
            val refreshPendingIntent =
                PendingIntent.getBroadcast(
                    context,
                    0,
                    refreshIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
            views.setOnClickPendingIntent(R.id.updatewidget, refreshPendingIntent)

            appWidgetManager.updateAppWidget(appWidgetIds, views)
        }
    }
}
