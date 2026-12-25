package com.accessibilitykit

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.util.Log
import android.content.Intent
import android.os.Handler
import android.os.Looper



/**
 * The service Android starts when the user turns it on in Settings > Accessibility.
 *
 * - `AccessibilityService()`: Android's built-in base class for accessibility services.
 * - `onServiceConnected()`: called when Android connects the service.
 * - `onAccessibilityEvent()`: receives the accessibility events the service asked for.
 * - `onInterrupt()`: called when Android wants to interrupt the service's feedback.
 * - `Log.d()`: writes a debug message to Logcat, like `console.log()`.

  * - DOCS :  https://developer.android.com/guide/topics/ui/accessibility/service

 */



class KitAccessibilityService : AccessibilityService() {

        companion object {
    @Volatile
    var instance: KitAccessibilityService? = null
        private set

    // The screen counts as settled after this long without a change.
    private const val SETTLE_MS = 300L
}

    private val handler = Handler(Looper.getMainLooper())

    // Everyone who is waiting for the screen to change right now.
    private val waiters = mutableSetOf<ChangeWaiter>()

override fun onServiceConnected() {
    super.onServiceConnected()

    instance = this

    Log.d("AccessibilityKit", "Service connected")
}

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Android calls this each time something happens on the screen.
        if (event != null && isScreenChange(event)) {
            waiters.forEach { it.onChange() }
        }
    }

    /** Calls `onDone` once the screen has changed and settled, or the time runs out. */
    fun waitForChange(timeoutMs: Long, onDone: (Boolean) -> Unit) {
        ChangeWaiter(onDone).start(timeoutMs)
    }

    /** Is this event a real change of the screen? */
    private fun isScreenChange(event: AccessibilityEvent): Boolean =
        when (event.eventType) {
            // A new screen, dialog or panel opened, or something scrolled.
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED,
            AccessibilityEvent.TYPE_VIEW_SCROLLED -> true

            // Something inside the screen changed. The status bar does this all the
            // time (clock, network speed), so its changes are ignored.
            AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED ->
                event.packageName != "com.android.systemui"

            else -> false
        }

    /** One call to waitForChange that has not finished yet. */
    private inner class ChangeWaiter(private val onDone: (Boolean) -> Unit) {
        private var changed = false

        // Two timers that can end the wait: out of time, or the screen has settled.
        private val onTimeout = Runnable { finish() }
        private val onSettled = Runnable { finish() }

        fun start(timeoutMs: Long) {
            waiters.add(this)
            handler.postDelayed(onTimeout, timeoutMs)
        }

        fun onChange() {
            changed = true

            // Still changing, so start the settle timer again.
            handler.removeCallbacks(onSettled)
            handler.postDelayed(onSettled, SETTLE_MS)
        }

        private fun finish() {
            handler.removeCallbacks(onTimeout)
            handler.removeCallbacks(onSettled)
            waiters.remove(this)
            onDone(changed)
        }
    }

    override fun onInterrupt() {
        // Handle feedback interruptions later
    }

    override fun onUnbind(intent: Intent?): Boolean {
    if (instance === this) instance = null

    return super.onUnbind(intent)
}

override fun onDestroy() {
    if (instance === this) instance = null

    super.onDestroy()
}
}
