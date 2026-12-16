package com.hexaro.sandboxid.worker

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.hexaro.sandboxid.MainActivity
import com.hexaro.sandboxid.R
import com.hexaro.sandboxid.SandboxApplication
import com.hexaro.sandboxid.data.VaultRepository
import com.hexaro.sandboxid.model.PersonaStatus
import java.util.concurrent.TimeUnit

class TrialReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : Worker(appContext, params) {

    override fun doWork(): Result {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(applicationContext, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return Result.success()
        }

        val now = System.currentTimeMillis()
        val windowMs = TimeUnit.HOURS.toMillis(36)
        val repo = VaultRepository.getInstance(applicationContext)
        val expiring = repo.personas.value.filter { persona ->
            persona.status == PersonaStatus.ACTIVE &&
                persona.trialExpiresAt != null &&
                persona.trialExpiresAt in (now - TimeUnit.HOURS.toMillis(12))..(now + windowMs)
        }

        if (expiring.isEmpty()) return Result.success()

        val intent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            applicationContext,
            901,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val nm = NotificationManagerCompat.from(applicationContext)
        expiring.forEachIndexed { idx, p ->
            val label = p.serviceName.ifBlank { p.email }
            val hoursLeft = ((p.trialExpiresAt!! - now) / TimeUnit.HOURS.toMillis(1)).coerceAtLeast(0)
            val body = if (hoursLeft == 0L) {
                "Trial for $label expires soon (${p.email}). Cancel or burn it!"
            } else {
                "Trial for $label expires in ~${hoursLeft}h (${p.email})."
            }
            val notif = NotificationCompat.Builder(applicationContext, SandboxApplication.CHANNEL_TRIAL_ALERTS)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle("SandboxID Trial Expiring")
                .setContentText(body)
                .setContentIntent(pi)
                .setAutoCancel(true)
                .build()
            nm.notify(4000 + idx, notif)
        }
        return Result.success()
    }
}
