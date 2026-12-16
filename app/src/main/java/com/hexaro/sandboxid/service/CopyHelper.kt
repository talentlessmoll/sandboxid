package com.hexaro.sandboxid.service

import android.Manifest
import android.app.PendingIntent
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.hexaro.sandboxid.MainActivity
import com.hexaro.sandboxid.R
import com.hexaro.sandboxid.SandboxApplication
import com.hexaro.sandboxid.core.TotpGenerator
import com.hexaro.sandboxid.model.Persona

object CopyHelper {
    private const val COPY_BAR_NOTIFICATION_ID = 2026

    fun copy(context: Context, label: String, value: String, showToast: Boolean = true) {
        if (value.isBlank()) return
        val cm = context.getSystemService(ClipboardManager::class.java)
        cm.setPrimaryClip(ClipData.newPlainText(label, value))
        if (showToast) {
            Toast.makeText(context, "$label copied", Toast.LENGTH_SHORT).show()
        }
    }

    fun showCopyBarNotification(context: Context, persona: Persona) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            Toast.makeText(context, "Grant notification permission for Copy Bar", Toast.LENGTH_SHORT).show()
            return
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPi = PendingIntent.getActivity(
            context,
            100,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = persona.serviceName.ifBlank { "Active SandboxID" }
        val builder = NotificationCompat.Builder(context, SandboxApplication.CHANNEL_COPY_BAR)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(persona.email)
            .setContentIntent(openPi)
            .setOngoing(false)
            .addAction(0, "Copy Email", actionPendingIntent(context, 101, "Email", persona.email))
            .addAction(0, "Copy Pass", actionPendingIntent(context, 102, "Password", persona.password))

        val totp = TotpGenerator.generate(persona.totpSecret)
        if (totp != null) {
            builder.addAction(0, "Copy 2FA", actionPendingIntent(context, 103, "2FA Code", totp.code))
        } else if (persona.username.isNotBlank()) {
            builder.addAction(0, "Copy Handle", actionPendingIntent(context, 104, "Handle", persona.username))
        }

        NotificationManagerCompat.from(context).notify(COPY_BAR_NOTIFICATION_ID, builder.build())
        Toast.makeText(context, "Copy Bar pinned to notifications", Toast.LENGTH_SHORT).show()
    }

    private fun actionPendingIntent(context: Context, reqCode: Int, label: String, value: String): PendingIntent {
        val intent = Intent(context, CopyActionReceiver::class.java).apply {
            putExtra(CopyActionReceiver.EXTRA_LABEL, label)
            putExtra(CopyActionReceiver.EXTRA_VALUE, value)
        }
        return PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
