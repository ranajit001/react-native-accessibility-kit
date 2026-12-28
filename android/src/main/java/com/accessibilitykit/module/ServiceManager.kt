package com.accessibilitykit.module

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import com.accessibilitykit.KitAccessibilityService

/** These work while the service is off, so they do not need the service itself. */
internal class ServiceManager(private val context: Context) {
    fun isConnected(): Boolean = KitAccessibilityService.instance != null

    // Checks whether the user has enabled the accessibility service in Android Settings.
    fun isServiceEnabled(): Boolean {
        val manager = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager
        val services = manager.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
        val serviceId = ComponentName(context, KitAccessibilityService::class.java).flattenToShortString()
        return services.any { it.id == serviceId }
    }

    /** Always true: when the settings cannot open, Android throws an error instead. */
    fun openAccessibilitySettings(): Boolean {
        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        return true
    }
}
