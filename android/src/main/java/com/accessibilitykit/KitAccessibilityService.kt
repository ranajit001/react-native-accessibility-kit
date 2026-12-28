package com.accessibilitykit

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.util.Log
import android.view.accessibility.AccessibilityEvent

/**
 * The service Android starts when the user turns it on in Settings > Accessibility.
 *
 * DOCS: https://developer.android.com/guide/topics/ui/accessibility/service
 */
class KitAccessibilityService : AccessibilityService() {

    companion object {
        // The running service, or null when it is off. The module uses this to reach it.
        @Volatile
        var instance: KitAccessibilityService? = null
            private set
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        Log.d("AccessibilityKit", "Service connected")
    }

    // Required by Android. Perception reads the active window on demand.
    override fun onAccessibilityEvent(event: AccessibilityEvent) {}

    // Required by Android. Nothing to interrupt, because we give no spoken feedback.
    override fun onInterrupt() {}

    override fun onUnbind(intent: Intent?): Boolean {
        if (instance === this) instance = null
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        if (instance === this) instance = null
        super.onDestroy()
    }
}
