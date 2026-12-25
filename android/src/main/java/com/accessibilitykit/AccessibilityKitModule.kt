package com.accessibilitykit

import com.facebook.react.bridge.Promise
import com.facebook.react.bridge.ReactApplicationContext

/**
 * The Kotlin side of the package: runs when TypeScript calls a native method.
 *
 * Kotlin used in this file:
 * - `package`: the Kotlin namespace of this file.
 * - `ReactApplicationContext`: gives access to the Android application context.
 * - `NativeAccessibilityKitSpec`: abstract class that codegen creates from `Spec`.
 * - `companion object`: holds class-level members, like `static` in TypeScript.
 * - `override`: implements a method inherited from the abstract class.
 * - `Promise`: sends the result back to TypeScript later.
 * - `promise.resolve()`: returns a successful result.
 * - `promise.reject()`: returns an error.
 */






class AccessibilityKitModule(
    reactContext: ReactApplicationContext
) : NativeAccessibilityKitSpec(reactContext) {

    companion object {
        const val NAME = "AccessibilityKit"
    }

    override fun getName(): String = NAME

    // Test native communication
    override fun sayHello(promise: Promise) {
        promise.resolve("Hello from AccessibilityKit!")
    }

    // Service management
    override fun isServiceEnabled(promise: Promise) {
        // TODO: Check accessibility service status
        notImplemented(promise)
    }

    override fun openAccessibilitySettings(promise: Promise) {
        // TODO: Open Android accessibility settings
        notImplemented(promise)
    }

    // Action
    override fun globalAction(action: String, promise: Promise) {
        // TODO: Perform system navigation
        notImplemented(promise)
    }

    override fun click(x: Double, y: Double, promise: Promise) {
        // TODO: Perform screen tap
        notImplemented(promise)
    }

    override fun type(text: String, promise: Promise) {
        // TODO: Enter text into focused input
        notImplemented(promise)
    }

    override fun swipe(
        x1: Double,
        y1: Double,
        x2: Double,
        y2: Double,
        promise: Promise
    ) {
        // TODO: Perform swipe gesture
        notImplemented(promise)
    }

    // Perception
    override fun getElements(promise: Promise) {
        // TODO: Retrieve accessibility tree elements
        notImplemented(promise)
    }

    // Capture
    override fun takeScreenshot(promise: Promise) {
        // TODO: Capture screen
        notImplemented(promise)
    }

    // Internal helpers
    private fun notImplemented(promise: Promise) {
        promise.reject(
            "NOT_IMPLEMENTED",
            "This method has not been implemented yet."
        )
    }
}
