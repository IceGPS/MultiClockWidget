package com.icegps.multiclock.timer

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.icegps.multiclock.widget.ClockWidgetProvider

object TimerIntents {
    const val ACTION = "com.icegps.multiclock.action.TIMER"
    const val EXTRA_OP = "op"
    const val EXTRA_WIDGET = "widget"

    const val OP_STOPWATCH = 1
    const val OP_COUNTDOWN = 2
    const val OP_POMODORO = 3
    const val OP_DIGITS = 4
    const val OP_DISMISS = 5
    const val OP_PLUS = 6
    const val OP_MINUS = 7
    const val OP_ALARM = 8
    const val OP_REVERT = 9
    const val OP_STOP_ALERT = 10

    fun widget(context: Context, widgetId: Int, op: Int): PendingIntent {
        return broadcast(context, widgetId, op, widgetCode(widgetId, op), "w$widgetId")
    }

    fun alarm(context: Context, op: Int): PendingIntent {
        val code = if (op == OP_REVERT) 42_000_002 else 42_000_001
        return broadcast(context, 0, op, code, "alarm")
    }

    fun stopAlert(context: Context): PendingIntent {
        return broadcast(context, 0, OP_STOP_ALERT, 42_000_003, "alert")
    }

    private fun broadcast(context: Context, widgetId: Int, op: Int, requestCode: Int, host: String): PendingIntent {
        val intent = Intent(context, ClockWidgetProvider::class.java).apply {
            action = ACTION
            data = Uri.parse("multiclock://timer/$host/$op")
            putExtra(EXTRA_OP, op)
            putExtra(EXTRA_WIDGET, widgetId)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun widgetCode(widgetId: Int, op: Int): Int {
        val mixed = widgetId.toLong() * 16L + op + 80_000L
        return (mixed and 0x7fff_ffffL).toInt()
    }
}
