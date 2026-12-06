package com.example.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import java.util.concurrent.TimeUnit

object HydrationReminderScheduler {
    private const val REQUEST_CODE = 7701

    fun syncSchedule(
        context: Context,
        enabled: Boolean,
        intervalMinutes: Int
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context.applicationContext, HydrationReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context.applicationContext,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        alarmManager.cancel(pendingIntent)

        if (enabled) {
            HydrationNotificationHelper.ensureChannel(context.applicationContext)
            val intervalMillis = TimeUnit.MINUTES.toMillis(intervalMinutes.coerceAtLeast(30).toLong())
            val firstTriggerMillis = System.currentTimeMillis() + intervalMillis
            alarmManager.setInexactRepeating(
                AlarmManager.RTC_WAKEUP,
                firstTriggerMillis,
                intervalMillis,
                pendingIntent
            )
        }
    }

    fun sendTestNotification(context: Context) {
        HydrationNotificationHelper.showHydrationReminder(context.applicationContext, isTest = true)
    }
}
