package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.repository.PreferencesRepository
import com.example.util.DateUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class HydrationReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = PreferencesRepository(context.applicationContext).preferencesFlow.first()
                if (!prefs.remindersEnabled) return@launch

                val nowMinutes = DateUtils.currentMinutesOfDay()
                val inWindow = if (prefs.reminderStartMinutes <= prefs.reminderEndMinutes) {
                    nowMinutes in prefs.reminderStartMinutes..prefs.reminderEndMinutes
                } else {
                    nowMinutes >= prefs.reminderStartMinutes || nowMinutes <= prefs.reminderEndMinutes
                }

                if (inWindow) {
                    HydrationNotificationHelper.showHydrationReminder(context.applicationContext)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
