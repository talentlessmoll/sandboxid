package com.hexaro.sandboxid

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.hexaro.sandboxid.worker.TrialReminderWorker
import java.util.concurrent.TimeUnit

class SandboxApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
        val request = PeriodicWorkRequestBuilder<TrialReminderWorker>(12, TimeUnit.HOURS).build()
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "sandbox_trial_reminders",
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_COPY_BAR,
                    "Active Persona Copy Bar",
                    NotificationManager.IMPORTANCE_LOW
                ).apply { description = "1-tap copy actions for your active sandbox identity" }
            )
            nm.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_TRIAL_ALERTS,
                    "Trial Expiry Reminders",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply { description = "Alerts before sandbox free trials expire" }
            )
        }
    }

    companion object {
        const val CHANNEL_COPY_BAR = "sandbox_copy_bar"
        const val CHANNEL_TRIAL_ALERTS = "sandbox_trial_alerts"
    }
}
