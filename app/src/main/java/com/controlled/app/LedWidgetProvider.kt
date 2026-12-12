package com.controlled.app

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews

/**
 * Widget: tira de colores (de rojo a rosa, y blanco al final) + boton OFF.
 * Tocar un color envia ENCENDIDO + ese color. Tocar OFF solo apaga.
 */
class LedWidgetProvider : AppWidgetProvider() {

    companion object {
        const val ACTION_COLOR = "com.controlled.app.WIDGET_COLOR"
        const val ACTION_OFF = "com.controlled.app.WIDGET_OFF"
        const val EXTRA_CMD = "cmd"

        // id de cada celda de la tira -> comando del color
        private val CELLS = listOf(
        R.id.cell_0 to 0x04,
        R.id.cell_1 to 0x08,
        R.id.cell_2 to 0x0C,
        R.id.cell_3 to 0x10,
        R.id.cell_4 to 0x14,
        R.id.cell_5 to 0x09,
        R.id.cell_6 to 0x05,
        R.id.cell_7 to 0x0D,
        R.id.cell_8 to 0x11,
        R.id.cell_9 to 0x15,
        R.id.cell_10 to 0x0A,
        R.id.cell_11 to 0x06,
        R.id.cell_12 to 0x0E,
        R.id.cell_13 to 0x12,
        R.id.cell_14 to 0x16,
        R.id.cell_15 to 0x07
        )
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val views = RemoteViews(context.packageName, R.layout.widget_led)

        for ((viewId, cmd) in CELLS) {
            views.setOnClickPendingIntent(viewId, pending(context, ACTION_COLOR, cmd))
        }
        views.setOnClickPendingIntent(
            R.id.btn_off,
            pending(context, ACTION_OFF, IrSender.CMD_OFF)
        )

        appWidgetManager.updateAppWidget(appWidgetIds, views)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)

        val action = intent.action
        if (action != ACTION_COLOR && action != ACTION_OFF) return

        val cmd = intent.getIntExtra(EXTRA_CMD, -1)
        if (cmd < 0) return

        val result = goAsync()
        Thread {
            try {
                if (action == ACTION_OFF) {
                    IrSender.send(context, cmd)
                } else {
                    IrSender.sendOnThenColor(context, cmd)
                }
            } finally {
                result.finish()
            }
        }.start()
    }

    private fun pending(context: Context, action: String, cmd: Int): PendingIntent {
        val intent = Intent(context, LedWidgetProvider::class.java).apply {
            this.action = action
            putExtra(EXTRA_CMD, cmd)
        }
        // requestCode distinto por comando para que cada celda tenga su propio PendingIntent
        val requestCode = (if (action == ACTION_OFF) 1000 else 2000) + cmd
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
