package com.hexaro.sandboxid.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class CopyActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val label = intent.getStringExtra(EXTRA_LABEL) ?: "Value"
        val value = intent.getStringExtra(EXTRA_VALUE) ?: return
        CopyHelper.copy(context, label, value, showToast = true)
    }

    companion object {
        const val EXTRA_LABEL = "extra_label"
        const val EXTRA_VALUE = "extra_value"
    }
}
