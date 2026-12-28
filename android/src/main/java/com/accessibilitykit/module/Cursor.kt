package com.accessibilitykit.module

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.accessibilityservice.GestureDescription.StrokeDescription
import android.graphics.Path
import android.graphics.Point
import android.hardware.display.DisplayManager
import android.view.Display
import android.view.ViewConfiguration
import com.accessibilitykit.KitAccessibilityService
import com.facebook.react.bridge.Promise
import com.facebook.react.bridge.ReadableArray

/** Miko's cursor: everything that touches the screen. Each method ends in performGesture. */
internal object Cursor {

    // How long the finger stays on the screen, in milliseconds.
    private const val TAP_DURATION_MS = 50L
    private const val SCROLL_DURATION_MS = 300L

    // The pause between the two taps of a double tap.
    private const val DOUBLE_TAP_GAP_MS = 100L

    // ---------- Taps ----------

    /** Taps the screen at (x, y), in screen pixels. */
    fun tap(service: KitAccessibilityService, x: Double, y: Double, promise: Promise) {
        // A tap touches one point and does not move.
        val path = Path().apply { moveTo(x.toFloat(), y.toFloat()) }

        performGesture(service, promise, StrokeDescription(path, 0, TAP_DURATION_MS))
    }

    fun doubleTap(service: KitAccessibilityService, x: Double, y: Double, promise: Promise) {
        val path = Path().apply { moveTo(x.toFloat(), y.toFloat()) }

        performGesture(
            service,
            promise,
            StrokeDescription(path, 0, TAP_DURATION_MS),
            StrokeDescription(path, TAP_DURATION_MS + DOUBLE_TAP_GAP_MS, TAP_DURATION_MS)
        )
    }

    /** Holds a finger at (x, y). Without durationMs, just long enough for a long press. */
    fun longPress(
        service: KitAccessibilityService, x: Double, y: Double, durationMs: Long?, promise: Promise
    ) {
        val path = Path().apply { moveTo(x.toFloat(), y.toFloat()) }

        performGesture(service, promise, StrokeDescription(path, 0, durationMs ?: longPressMs()))
    }

    // ---------- Scrolls ----------

    // The content moves opposite to the finger: to see what is below, the finger moves up.
    fun scrollUp(service: KitAccessibilityService, promise: Promise) =
        scroll(service, promise, 0.5f, 0.3f, 0.5f, 0.7f)

    fun scrollDown(service: KitAccessibilityService, promise: Promise) =
        scroll(service, promise, 0.5f, 0.7f, 0.5f, 0.3f)

    fun scrollLeft(service: KitAccessibilityService, promise: Promise) =
        scroll(service, promise, 0.2f, 0.5f, 0.8f, 0.5f)

    fun scrollRight(service: KitAccessibilityService, promise: Promise) =
        scroll(service, promise, 0.8f, 0.5f, 0.2f, 0.5f)

    /** Drags a finger from (x1, y1) to (x2, y2), as ratios of the screen from 0 to 1. */
    private fun scroll(
        service: KitAccessibilityService, promise: Promise, x1: Float, y1: Float, x2: Float, y2: Float
    ) {
        val screen = screenSize(service)
        val path = Path().apply {
            moveTo(x1 * screen.x, y1 * screen.y) // finger down
            lineTo(x2 * screen.x, y2 * screen.y) // drag to here
        }

        performGesture(service, promise, StrokeDescription(path, 0, SCROLL_DURATION_MS))
    }

    // ---------- Any other gesture ----------

    /**
     * Runs a gesture that TypeScript describes as a list of ITouch, one for each finger. Points are
     * pixels, or ratios of the screen from 0 to 1 when useScreenRatio is true.
     */
    fun gesture(
        service: KitAccessibilityService, 
        touches: ReadableArray, 
        useScreenRatio: Boolean, 
        promise: Promise
    ) {
        val screen = screenSize(service)
        val scaleX = if (useScreenRatio) screen.x else 1
        val scaleY = if (useScreenRatio) screen.y else 1

        val strokes = Array(touches.size()) { index ->
            val touch = touches.getMap(index)!!
            val path = readPath(touch.getArray("points")!!, scaleX, scaleY)
            val durationMs =
                if (touch.isNull("durationMs")) longPressMs() else touch.getDouble("durationMs").toLong()
            StrokeDescription(path, touch.getDouble("startMs").toLong(), durationMs)
        }

        // `*` passes the items of the array one by one, like `...` in TypeScript.
        performGesture(service, promise, *strokes)
    }

    // ---------- Internal helpers ----------

    /**
     * The whole screen in pixels: x is the width and y is the height. displayMetrics cannot be used
     * here, because it leaves out the system bars.
     */
    @Suppress("DEPRECATION") // the newer API needs Android 11
    private fun screenSize(service: KitAccessibilityService) = Point().also { size ->
        service.getSystemService(DisplayManager::class.java)
            .getDisplay(Display.DEFAULT_DISPLAY)
            .getRealSize(size)
    }

    // Users can change how long a long press takes, so ask Android and add a little.
    private fun longPressMs() = ViewConfiguration.getLongPressTimeout() + 200L

    /** Turns [{ x, y }, ...] into a line. With one point, the finger stays still. */
    private fun readPath(points: ReadableArray, scaleX: Int, scaleY: Int) = Path().apply {
        for (index in 0 until points.size()) {
            val point = points.getMap(index)!!
            val x = (point.getDouble("x") * scaleX).toFloat()
            val y = (point.getDouble("y") * scaleY).toFloat()
            if (index == 0) moveTo(x, y) else lineTo(x, y)
        }
    }

    /**
     * Sends finger movements to Android. Returns true once they have finished.
     * Each stroke is one finger on the screen: its path, when it starts and how long it takes.
     */
    private fun performGesture(
        service: KitAccessibilityService,
        promise: Promise,
        vararg strokes: StrokeDescription
    ) {
        val gesture = GestureDescription.Builder()
            .apply { strokes.forEach { addStroke(it) } }
            .build()

        val callback = object : AccessibilityService.GestureResultCallback() {
            override fun onCompleted(gestureDescription: GestureDescription?) {
                promise.resolve(true)
            }

            // For example, the user touched the screen at the same time.
            override fun onCancelled(gestureDescription: GestureDescription?) {
                promise.resolve(false)
            }
        }

        // When Android does not accept the gesture, the callback is never called.
        val accepted = service.dispatchGesture(gesture, callback, null)
        if (!accepted) promise.resolve(false)
    }
}


// Path
//     Where should my finger go?

// StrokeDescription
//     When should it start?
//     How long should it take?

// GestureDescription
//     What should all the fingers do together?

// dispatchGesture()
//     Perform it on the actual screen.


    //                     Cursor.kt
    //                         │
    //     ┌───────────┬───────┼───────────┐
    //     │           │       │           │
    //    tap      doubleTap longPress   scroll
    //     │           │       │           │
    //     │           │       │           │
    //  1 point     1 point  1 point    2 points
    //  1 stroke   2 strokes 1 stroke   1 stroke
    //   50 ms      200 ms   variable    300 ms
    //     │           │       │           │
    //     └───────────┴───────┴───────────┘
    //                         │
    //               Custom gesture()
    //                         │
    //                         ▼
    //                 performGesture()
    //                         │
    //                         ▼
    //             GestureDescription.Builder
    //                         │
    //                         ▼
    //                dispatchGesture()
    //                         │
    //                         ▼
    //                  Android OS
    //                         │
    //                  ┌──────┴──────┐
    //                  ▼             ▼
    //              Completed      Cancelled
    //                  │             │
    //                  ▼             ▼
    //                 true          false