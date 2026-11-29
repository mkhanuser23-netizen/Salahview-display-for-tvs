package com.salahview.tv.system

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.salahview.core.settings.SettingsCodec
import com.salahview.core.store.AtomicJsonFile
import com.salahview.tv.ui.MainActivity
import java.io.File

/**
 * Starts SalahView after boot when the owner enabled auto-start.
 *
 * Android 10+ restricts activity starts from the background; many Android TV builds
 * (including Android 9 Mi Box firmware) still allow it after BOOT_COMPLETED, others do
 * not. The fully reliable option is "Offer as Home app" (see docs). Failure is silent.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED && intent.action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        val settings = AtomicJsonFile(File(context.filesDir, "settings.json")).read(SettingsCodec::decodeOrNull) ?: return
        if (!settings.setupCompleted || !settings.kiosk.autoStartOnBoot) return
        if (intent.action == Intent.ACTION_MY_PACKAGE_REPLACED && !settings.kiosk.enabled) return
        try {
            context.startActivity(
                Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            )
        } catch (_: Exception) {
            // Background start not permitted on this firmware.
        }
    }
}
