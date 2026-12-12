package com.example.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Settings
import com.example.data.ConfigRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
        val appContext = context?.applicationContext ?: return
        val action = intent?.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_MY_PACKAGE_REPLACED &&
            action != "android.intent.action.QUICKBOOT_POWERON"
        ) {
            return
        }

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val config = ConfigRepository(appContext).configFlow.first()
                val canOverlay = Settings.canDrawOverlays(appContext) ||
                    (config.useAccessibilityOverlay && com.example.data.PermissionHelper.isAccessibilityServiceEnabled(appContext))
                if (config.startOnBoot && config.overlayServiceEnabled && canOverlay) {
                    DynamicIslandOverlayService.start(appContext)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
