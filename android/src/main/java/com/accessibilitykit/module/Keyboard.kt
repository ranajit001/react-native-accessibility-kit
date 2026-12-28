package com.accessibilitykit.module

import android.os.Build
import android.os.Bundle
import android.view.accessibility.AccessibilityNodeInfo
import androidx.annotation.RequiresApi
import com.accessibilitykit.KitAccessibilityService

/** Miko's keyboard. Everything here acts on the selected input: the one with the text cursor. */
internal object Keyboard {

    /** Replaces the text of the selected input. */
    fun type(service: KitAccessibilityService, text: String): Boolean {
        val arguments = Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text)
        }
        return performInputAction(service, AccessibilityNodeInfo.ACTION_SET_TEXT, arguments)
    }

    /** Presses the Enter key: Search, Send, Go or Next, depending on the app. */
    @RequiresApi(Build.VERSION_CODES.R)
    fun pressEnter(service: KitAccessibilityService): Boolean =
        performInputAction(service, AccessibilityNodeInfo.AccessibilityAction.ACTION_IME_ENTER.id)

    /** The common function behind the keyboard. False when no input is selected. */
    private fun performInputAction(
        service: KitAccessibilityService,
        action: Int,
        arguments: Bundle? = null
    ): Boolean {
        val input = service.findFocus(AccessibilityNodeInfo.FOCUS_INPUT) ?: return false
        return input.isEditable && input.performAction(action, arguments)
    }
}
