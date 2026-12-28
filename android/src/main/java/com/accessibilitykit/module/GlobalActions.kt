package com.accessibilitykit.module

import com.accessibilitykit.KitAccessibilityService

internal object GlobalActions {
    fun globalAction(service: KitAccessibilityService, action: Double): Boolean {
        return service.performGlobalAction(action.toInt())
    }
}
