package com.controlled.app

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews

/**
 * Widget discreto: ON | OFF | abrir la app.
 * Tocar una zona vacia del widget tambien abre la app.
 */
class LedWidgetProvider : AppWidgetProvider() {

    companion object {
        const val ACTION_SEND = "com.controlled.app.WIDGET_SEND"
        const val EXTRA_CMD = "cmd"
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val views = RemoteViews(context.packageName, R.layout.widget_led)

        views.setOnClickPendingIntent(R.id.btn_on, sendIntent(context, IrSender.CMD_ON))
        views.setOnClickPendingIntent(R.id.btn_off, sendIntent(context, IrSender.CMD_OFF))

        val open = openAppIntent(context)
        views.setOnClickPendingIntent(R.id.btn_app, open)
        views.setOnClickPendingIntent(R.id.widget_root, open)

        appWidgetManager.updateAppWidget(appWidgetIds, views)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action != ACTION_SEND) return
        val cmd = intent.getIntExtra(EXTRA_CMD, -1)
        if (cmd < 0) return
        IrSender.sendAsync(context, cmd)
    }

    private fun sendIntent(context: Context, cmd: Int): PendingIntent {
        val intent = Intent(context, LedWidgetProvider::class.java).apply {
            action = ACTION_SEND
            putExtra(EXTRA_CMD, cmd)
        }
        return PendingIntent.getBroadcast(
            context,
            1000 + cmd,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun openAppIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
        }
        return PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
