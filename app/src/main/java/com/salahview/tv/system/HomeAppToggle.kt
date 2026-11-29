package com.salahview.tv.system

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager

/** Enables/disables the HOME activity-alias so the owner may choose SalahView as launcher. */
object HomeAppToggle {
    fun apply(context: Context, enabled: Boolean) {
        val component = ComponentName(context, "com.salahview.tv.HomeAlias")
        val desired = if (enabled) PackageManager.COMPONENT_ENABLED_STATE_ENABLED else PackageManager.COMPONENT_ENABLED_STATE_DISABLED
        try {
            if (context.packageManager.getComponentEnabledSetting(component) != desired) {
                context.packageManager.setComponentEnabledSetting(component, desired, PackageManager.DONT_KILL_APP)
            }
        } catch (_: Exception) {
            // Ignore on firmwares that disallow it.
        }
    }
}
