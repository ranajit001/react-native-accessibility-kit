package com.accessibilitykit

import com.facebook.react.bridge.Arguments
import com.facebook.react.bridge.Promise
import com.facebook.react.bridge.ReactApplicationContext
import com.facebook.react.bridge.WritableArray
import com.facebook.react.bridge.WritableMap

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import android.view.accessibility.AccessibilityNodeInfo
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper

import android.graphics.Path
import android.graphics.Rect
import android.accessibilityservice.GestureDescription

import android.graphics.Bitmap
import android.net.Uri
import android.view.Display
import android.view.ViewConfiguration
import androidx.annotation.RequiresApi
import java.io.File
import java.util.concurrent.Executors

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

        // How long the finger stays on the screen, in milliseconds.
        private const val TAP_DURATION_MS = 50L
    }

    // Runs code on Android's main thread.
    private val mainHandler = Handler(Looper.getMainLooper())

    // Saves screenshots in the background, so the app does not freeze.
    private val screenshotExecutor = Executors.newSingleThreadExecutor()

    // The real items of the latest screen tree. TypeScript only gets their ids.
    // Ids are never reused, so an id from an old tree cannot hit the wrong item.
    private val nodesById = mutableMapOf<Int, AccessibilityNodeInfo>()
    private var nextNodeId = 1

    override fun getName(): String = NAME

    // Called when React Native shuts the module down.
    override fun invalidate() {
        screenshotExecutor.shutdown()
        super.invalidate()
    }

    // Test native communication
    override fun sayHello(promise: Promise) {
        promise.resolve("Hello from AccessibilityKit!")
    }

    // Service management
    override fun isServiceEnabled(promise: Promise) {
        try {
            // Get Android's system service that manages accessibility.
            val manager = reactApplicationContext
                .getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager

            // Retrieve all currently enabled accessibility services,
            // regardless of their feedback type.
            val services = manager.getEnabledAccessibilityServiceList(
                AccessibilityServiceInfo.FEEDBACK_ALL_MASK
            )

            // Create a unique identifier for our accessibility service
            // using the host application's package and our service class.
            val serviceId = ComponentName(
                reactApplicationContext,
                KitAccessibilityService::class.java
            ).flattenToShortString()

            // Check whether our service exists in the enabled services list.
            // Kotlin's any() works like JavaScript's some().
            val enabled = services.any { it.id == serviceId }

            // Return true or false to the TypeScript caller.
            promise.resolve(enabled)

        } catch (e: Exception) {
            // Reject the JavaScript Promise if something goes wrong.
            promise.reject("SERVICE_CHECK_ERROR", e)
        }
    }

    override fun openAccessibilitySettings(promise: Promise) {
        try {
            // Identifies Android's accessibility settings screen.
            val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)

            // Allows launching an activity from the application context.
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

            // Actually open it.
            reactApplicationContext.startActivity(intent)

            promise.resolve(null)
        } catch (e: Exception) {
            promise.reject("SETTINGS_ERROR", e)
        }
    }

    // Action
    override fun globalAction(action: String, promise: Promise) {

        // Execute the operation on Android's main thread.
        mainHandler.post {
            try {
                // Get the currently connected accessibility service.
                val service = KitAccessibilityService.instance

                if (service == null) {
                    promise.reject(
                        "SERVICE_NOT_CONNECTED",
                        "Accessibility service is not connected."
                    )
                    return@post
                }

                // Convert the TypeScript action into an Android action ID.
                val actionId = when (action) {
                    "home" -> AccessibilityService.GLOBAL_ACTION_HOME
                    "back" -> AccessibilityService.GLOBAL_ACTION_BACK
                    "recents" -> AccessibilityService.GLOBAL_ACTION_RECENTS
                    "notifications" -> AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS
                    "quickSettings" -> AccessibilityService.GLOBAL_ACTION_QUICK_SETTINGS
                    "powerDialog" -> AccessibilityService.GLOBAL_ACTION_POWER_DIALOG

                    else -> {
                        promise.reject("INVALID_ACTION", "Unknown action: $action")
                        return@post
                    }
                }

                // Ask Android to perform the requested action.
                val success = service.performGlobalAction(actionId)

                // Return the result to TypeScript.
                promise.resolve(success)

            } catch (e: Exception) {
                promise.reject("GLOBAL_ACTION_ERROR", e)
            }
        }
    }

    /** Taps the screen at (x, y), in screen pixels. */
    override fun click(x: Double, y: Double, promise: Promise) {
        withService(promise, "CLICK_ERROR") { service ->
            // A tap is a gesture that touches one point and does not move.
            val path = Path().apply { moveTo(x.toFloat(), y.toFloat()) }

            performGesture(service, path, TAP_DURATION_MS, promise)
        }
    }

    /** Presses an item from the latest screen tree, without using its position. */
    override fun clickNode(id: Double, promise: Promise) {
        withService(promise, "CLICK_NODE_ERROR") {
            val node = nodesById[id.toInt()]

            if (node == null) {
                promise.resolve(false)
                return@withService
            }

            // Lists reuse their rows, so check that the item still shows the same thing.
            val labelBefore = labelOf(node)
            val isSame = node.refresh() && labelOf(node) == labelBefore

            // A text is often not clickable itself, but the box around it is.
            val target = generateSequence(node) { it.parent }.firstOrNull { it.isClickable }

            promise.resolve(
                isSame && target != null && target.isEnabled &&
                    target.performAction(AccessibilityNodeInfo.ACTION_CLICK)
            )
        }
    }

    /** Writes text into an input from the latest screen tree. It replaces the old text. */
    override fun typeInto(id: Double, text: String, promise: Promise) {
        withService(promise, "TYPE_INTO_ERROR") {
            val node = nodesById[id.toInt()]

            // refresh() updates the item, and returns false when it is no longer on screen.
            if (node == null || !node.refresh() || !node.isEditable) {
                promise.resolve(false)
                return@withService
            }

            // Select it too, so that pressEnter() works afterwards.
            node.performAction(AccessibilityNodeInfo.ACTION_FOCUS)

            promise.resolve(setText(node, text))
        }
    }

    /** Holds a finger at (x, y), in screen pixels. */
    override fun longPress(x: Double, y: Double, promise: Promise) {
        withService(promise, "LONG_PRESS_ERROR") { service ->
            val path = Path().apply { moveTo(x.toFloat(), y.toFloat()) }

            // Users can change how long a long press takes, so ask Android and add a little.
            val duration = ViewConfiguration.getLongPressTimeout() + 200L

            performGesture(service, path, duration, promise)
        }
    }

    /**
     * Writes text into the selected input. It replaces the text already there.
     * Returns false when no text input is selected.
     */
    override fun type(text: String, promise: Promise) {
        withService(promise, "TYPE_ERROR") { service ->
            val input = findSelectedInput(service)

            if (input == null) {
                promise.resolve(false)
                return@withService
            }

            promise.resolve(setText(input, text))
        }
    }

    /**
     * Presses the keyboard's Enter key (Search, Send, Go...) in the selected input.
     * Returns false when no text input is selected.
     */
    override fun pressEnter(promise: Promise) {
        // Android added this action in version 11 (API 30).
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            promise.reject("NOT_SUPPORTED", "pressEnter needs Android 11 or newer.")
            return
        }

        withService(promise, "PRESS_ENTER_ERROR") { service ->
            val enter = AccessibilityNodeInfo.AccessibilityAction.ACTION_IME_ENTER.id
            promise.resolve(findSelectedInput(service)?.performAction(enter) ?: false)
        }
    }

    /** Drags a finger from (x1, y1) to (x2, y2), in screen pixels. */
    override fun swipe(
        x1: Double,
        y1: Double,
        x2: Double,
        y2: Double,
        durationMs: Double,
        promise: Promise
    ) {
        withService(promise, "SWIPE_ERROR") { service ->
            val path = Path().apply {
                moveTo(x1.toFloat(), y1.toFloat()) // finger down
                lineTo(x2.toFloat(), y2.toFloat()) // drag to here
            }

            performGesture(service, path, durationMs.toLong(), promise)
        }
    }

    // Perception
    /** Returns the app's package name and the visible items as a tree. */
    override fun getScreenTree(promise: Promise) {
        withService(promise, "GET_SCREEN_TREE_ERROR") { service ->
            val root = service.rootInActiveWindow

            if (root == null) {
                promise.reject("NO_ACTIVE_WINDOW", "No readable window is active.")
                return@withService
            }

            // Forget the items of the previous tree.
            nodesById.clear()

            val nodes = Arguments.createArray()
            collectTree(root, nodes)

            // These names must match IScreenTree in types.ts.
            val tree = Arguments.createMap().apply {
                putString("packageName", root.packageName?.toString())
                putArray("nodes", nodes)
            }

            promise.resolve(tree)
        }
    }

    /** Waits for the screen to change and settle. Returns false if nothing changed in time. */
    override fun waitForChange(timeoutMs: Double, promise: Promise) {
        withService(promise, "WAIT_ERROR") { service ->
            service.waitForChange(timeoutMs.toLong()) { changed ->
                promise.resolve(changed)
            }
        }
    }

    // Capture
    /** Saves a PNG in the app's cache folder and returns its file:// address. */
    override fun takeScreenshot(promise: Promise) {
        // Android added this API in version 11 (API 30).
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            promise.reject("NOT_SUPPORTED", "Screenshots need Android 11 or newer.")
            return
        }

        withService(promise, "SCREENSHOT_ERROR") { service ->
            service.takeScreenshot(
                Display.DEFAULT_DISPLAY,
                screenshotExecutor,
                object : AccessibilityService.TakeScreenshotCallback {
                    override fun onSuccess(screenshot: AccessibilityService.ScreenshotResult) {
                        try {
                            promise.resolve(saveScreenshot(screenshot))
                        } catch (e: Exception) {
                            promise.reject("SCREENSHOT_ERROR", e)
                        }
                    }

                    override fun onFailure(errorCode: Int) {
                        // For example, Android refuses screenshots taken too quickly.
                        promise.reject(
                            "SCREENSHOT_ERROR",
                            "Android could not take the screenshot (code $errorCode)."
                        )
                    }
                }
            )
        }
    }

    // Internal helpers
    /**
     * Runs `block` on the main thread with the connected service.
     * Rejects the promise if the service is off or `block` fails.
     */
    private fun withService(
        promise: Promise,
        errorCode: String,
        block: (KitAccessibilityService) -> Unit
    ) {
        mainHandler.post {
            val service = KitAccessibilityService.instance

            if (service == null) {
                promise.reject(
                    "SERVICE_NOT_CONNECTED",
                    "Accessibility service is not connected."
                )
                return@post
            }

            try {
                block(service)
            } catch (e: Exception) {
                promise.reject(errorCode, e)
            }
        }
    }

    /** Finds the text input that has the cursor, or null. */
    private fun findSelectedInput(service: KitAccessibilityService): AccessibilityNodeInfo? =
        service.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)?.takeIf { it.isEditable }

    /** Replaces the text of an input. Returns false when the input does not accept it. */
    private fun setText(input: AccessibilityNodeInfo, text: String): Boolean {
        // Android takes the new text inside a Bundle (a set of key-value pairs).
        val arguments = Bundle().apply {
            putCharSequence(
                AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE,
                text
            )
        }

        return input.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, arguments)
    }

    /** What the user sees or hears for this item. */
    private fun labelOf(node: AccessibilityNodeInfo): String =
        "${node.text}|${node.contentDescription}"

    /** Sends a finger movement to Android. Returns true once it has finished. */
    private fun performGesture(
        service: KitAccessibilityService,
        path: Path,
        durationMs: Long,
        promise: Promise
    ) {
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, durationMs))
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

    /**
     * Adds this node to `siblings`, with the nodes inside it as its children.
     *
     * A node that carries no information (such as a layout container) is skipped,
     * and its children take its place. This keeps the tree small.
     */
    private fun collectTree(node: AccessibilityNodeInfo, siblings: WritableArray) {
        // An empty input reports its hint as its text. Android 8+ can tell them apart.
        val canReadHint = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
        val isShowingHint = canReadHint && node.isShowingHintText
        val text = if (isShowingHint) null else node.text?.toString()
        val hint = if (canReadHint) node.hintText?.toString() else null
        val description = node.contentDescription?.toString()

        val isUseful = node.isVisibleToUser && (
            !text.isNullOrEmpty() ||
                !description.isNullOrEmpty() ||
                node.isClickable ||
                node.isCheckable ||
                node.isEditable ||
                node.isScrollable
            )

        // Where this node's children go: into its own list, or up to its parent's list.
        val children = if (isUseful) Arguments.createArray() else siblings

        for (index in 0 until node.childCount) {
            // A child can disappear while we read the screen, so it may be null.
            node.getChild(index)?.let { collectTree(it, children) }
        }

        if (!isUseful) return

        val id = nextNodeId++
        nodesById[id] = node

        // These names must match IScreenTreeNode in types.ts.
        val element = Arguments.createMap().apply {
            putInt("id", id)
            // "android.widget.Button" becomes "Button".
            putString("type", node.className?.toString()?.substringAfterLast('.') ?: "View")
            putString("text", text)
            putString("contentDescription", description)
            putMap("bounds", readBounds(node))
            putBoolean("clickable", node.isClickable)
            putString("hint", hint)
            if (node.isCheckable) putBoolean("checked", node.isChecked) else putNull("checked")
            putBoolean("enabled", node.isEnabled)
            putBoolean("editable", node.isEditable)
            putBoolean("scrollable", node.isScrollable)
            putArray("children", children)
        }

        siblings.pushMap(element)
    }

    /** Returns the position of a node, in screen pixels. */
    private fun readBounds(node: AccessibilityNodeInfo): WritableMap {
        val rect = Rect()
        node.getBoundsInScreen(rect)

        return Arguments.createMap().apply {
            putInt("left", rect.left)
            putInt("top", rect.top)
            putInt("right", rect.right)
            putInt("bottom", rect.bottom)
        }
    }

    /** Writes the screenshot to a PNG file and returns its file:// address. */
    @RequiresApi(Build.VERSION_CODES.R)
    private fun saveScreenshot(screenshot: AccessibilityService.ScreenshotResult): String {
        // `use` closes the image memory when we are done, even after an error.
        return screenshot.hardwareBuffer.use { buffer ->
            val bitmap = Bitmap.wrapHardwareBuffer(buffer, screenshot.colorSpace)
                ?: throw IllegalStateException("Could not read the screenshot.")

            val file = File.createTempFile(
                "accessibility_kit_",
                ".png",
                reactApplicationContext.cacheDir
            )

            file.outputStream().use { output ->
                val saved = bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
                check(saved) { "Could not save the screenshot." }
            }

            Uri.fromFile(file).toString()
        }
    }
}
