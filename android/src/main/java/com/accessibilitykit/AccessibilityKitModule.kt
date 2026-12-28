package com.accessibilitykit

import android.os.Build
import android.os.Handler
import android.os.Looper
import com.accessibilitykit.module.*
import com.facebook.react.bridge.Promise
import com.facebook.react.bridge.ReactApplicationContext
import com.facebook.react.bridge.ReadableArray
import com.facebook.react.bridge.ReadableMap
import java.util.concurrent.Executors

class AccessibilityKitModule(
    reactContext: ReactApplicationContext
) : NativeAccessibilityKitSpec(reactContext) {

    companion object {
        const val NAME = "AccessibilityKit"
    }

    private val serviceManager = ServiceManager(reactContext)
    private val perception = Perception()
    private val configurableScreenshot = ConfigurableScreenshot()
    private val mainHandler = Handler(Looper.getMainLooper())

    // Does slow work in the background, so that the app does not freeze.
    private val backgroundExecutor = Executors.newSingleThreadExecutor()

    override fun getName(): String = NAME

    // Called when React Native shuts the module down.
    override fun invalidate() {
        perception.shutdown()
        configurableScreenshot.shutdown()
        backgroundExecutor.shutdown()
        super.invalidate()
    }

    // Every API runs inside this, so every error reaches TypeScript in the same way.
    private fun catchErrors(promise: Promise, errorCode: String, block: () -> Unit) {
        try {
            block()
        } catch (e: KitException) {
            promise.reject(e.code, e.message) // an error with its own code
        } catch (e: Exception) {
            promise.reject(errorCode, e)
        }
    }

    // For APIs that need the service. Get the live service on the host app's main thread.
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

            catchErrors(promise, errorCode) { block(service) }
        }
    }

    // The same, but for slow work such as files and contacts.
    private fun withServiceInBackground(
        promise: Promise,
        errorCode: String,
        block: (KitAccessibilityService) -> Unit
    ) {
        withService(promise, errorCode) { service ->
            backgroundExecutor.execute {
                catchErrors(promise, errorCode) { block(service) }
            }
        }
    }

    // ---------- Service (not in withService, because these must also work while the service is off) ----------

    override fun isConnected(promise: Promise) {
        catchErrors(promise, "SERVICE_CHECK_ERROR") {
            promise.resolve(serviceManager.isConnected())
        }
    }

    override fun isServiceEnabled(promise: Promise) {
        catchErrors(promise, "SERVICE_CHECK_ERROR") {
            promise.resolve(serviceManager.isServiceEnabled())
        }
    }

    override fun openAccessibilitySettings(promise: Promise) {
        catchErrors(promise, "SETTINGS_ERROR") {
            promise.resolve(serviceManager.openAccessibilitySettings())
        }
    }

    // Test native communication
    override fun sayHello(promise: Promise) {
        promise.resolve("Hello from AccessibilityKit!")
    }

    // ---------- Global ----------

    override fun globalAction(action: Double, promise: Promise) {
        withService(promise, "GLOBAL_ACTION_ERROR") { service ->
            promise.resolve(GlobalActions.globalAction(service, action))
        }
    }

    // ---------- Cursor ----------

    override fun tap(x: Double, y: Double, promise: Promise) {
        withService(promise, "TAP_ERROR") { service ->
            Cursor.tap(service, x, y, promise)
        }
    }

    override fun doubleTap(x: Double, y: Double, promise: Promise) {
        withService(promise, "DOUBLE_TAP_ERROR") { service ->
            Cursor.doubleTap(service, x, y, promise)
        }
    }

    override fun longPress(x: Double, y: Double, durationMs: Double?, promise: Promise) {
        withService(promise, "LONG_PRESS_ERROR") { service ->
            Cursor.longPress(service, x, y, durationMs?.toLong(), promise)
        }
    }

    override fun scrollUp(promise: Promise) {
        withService(promise, "SCROLL_ERROR") { service ->
            Cursor.scrollUp(service, promise)
        }
    }

    override fun scrollDown(promise: Promise) {
        withService(promise, "SCROLL_ERROR") { service ->
            Cursor.scrollDown(service, promise)
        }
    }

    override fun scrollLeft(promise: Promise) {
        withService(promise, "SCROLL_ERROR") { service ->
            Cursor.scrollLeft(service, promise)
        }
    }

    override fun scrollRight(promise: Promise) {
        withService(promise, "SCROLL_ERROR") { service ->
            Cursor.scrollRight(service, promise)
        }
    }

    override fun gesture(touches: ReadableArray, useScreenRatio: Boolean, promise: Promise) {
        withService(promise, "GESTURE_ERROR") { service ->
            Cursor.gesture(service, touches, useScreenRatio, promise)
        }
    }

    // ---------- Keyboard ----------

    override fun type(text: String, promise: Promise) {
        withService(promise, "TYPE_ERROR") { service ->
            promise.resolve(Keyboard.type(service, text))
        }
    }

    override fun pressEnter(promise: Promise) {
        // Android added this action in version 11 (API 30).
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            promise.reject("NOT_SUPPORTED", "pressEnter needs Android 11 or newer.")
            return
        }

        withService(promise, "PRESS_ENTER_ERROR") { service ->
            promise.resolve(Keyboard.pressEnter(service))
        }
    }

    // ---------- Perception ----------

    override fun getScreenTree(promise: Promise) {
        withService(promise, "GET_SCREEN_TREE_ERROR") { service ->
            perception.getScreenTree(service, promise)
        }
    }

    override fun clickNode(nodeId: Double, promise: Promise) {
        withService(promise, "CLICK_NODE_ERROR") { service ->
            perception.clickNode(service, nodeId, promise)
        }
    }

    // ---------- Optimized screenshot interaction ----------

    override fun takeScreenshot(
        format: String, quality: Double, maxDimension: Double?, promise: Promise
    ) {
        // Android added this API in version 11 (API 30).
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            promise.reject("NOT_SUPPORTED", "Screenshots need Android 11 or newer.")
            return
        }

        withService(promise, "SCREENSHOT_ERROR") { service ->
            configurableScreenshot.takeScreenshot(service, format, quality.toInt(), maxDimension?.toInt(), promise)
        }
    }

    // ---------- App ----------

    override fun getInstalledApps(promise: Promise) {
        withServiceInBackground(promise, "GET_APPS_ERROR") { service ->
            promise.resolve(Apps.getInstalledApps(service))
        }
    }

    override fun launchApp(packageName: String, promise: Promise) {
        withService(promise, "LAUNCH_ERROR") { service ->
            promise.resolve(Apps.launch(service, packageName))
        }
    }

    override fun openIntent(
        action: String, data: String?, type: String?, packageName: String?, extras: ReadableMap?, promise: Promise
    ) {
        withService(promise, "OPEN_INTENT_ERROR") { service ->
            promise.resolve(Apps.openIntent(service, action, data, type, packageName, extras))
        }
    }

    // ---------- Device ----------

    override fun getDeviceState(promise: Promise) {
        withService(promise, "DEVICE_STATE_ERROR") { service ->
            promise.resolve(Device.getState(service))
        }
    }

    override fun setVolume(level: Double, stream: String, promise: Promise) {
        withService(promise, "VOLUME_ERROR") { service ->
            promise.resolve(Device.setVolume(service, level, stream))
        }
    }

    override fun setBrightness(level: Double, promise: Promise) {
        withService(promise, "BRIGHTNESS_ERROR") { service ->
            promise.resolve(Device.setBrightness(service, level))
        }
    }

    override fun setFlashlight(on: Boolean, promise: Promise) {
        withService(promise, "FLASHLIGHT_ERROR") { service ->
            promise.resolve(Device.setFlashlight(service, on))
        }
    }

    // ---------- Notification ----------

    override fun getNotifications(promise: Promise) {
        withService(promise, "NOTIFICATION_ERROR") { _ ->
            promise.resolve(Notifications.getAll())
        }
    }

    override fun dismissNotification(key: String, promise: Promise) {
        withService(promise, "NOTIFICATION_ERROR") { _ ->
            promise.resolve(Notifications.dismiss(key))
        }
    }

    override fun performNotificationAction(
        key: String, actionIndex: Double?, reply: String?, promise: Promise
    ) {
        withService(promise, "NOTIFICATION_ERROR") { service ->
            promise.resolve(Notifications.performAction(service, key, actionIndex?.toInt(), reply))
        }
    }

    // ---------- Media ----------

    override fun getMediaSessions(promise: Promise) {
        withService(promise, "MEDIA_ERROR") { service ->
            promise.resolve(Media.getSessions(service))
        }
    }

    override fun performMediaAction(packageName: String, action: String, promise: Promise) {
        withService(promise, "MEDIA_ERROR") { service ->
            promise.resolve(Media.performAction(service, packageName, action))
        }
    }

    // ---------- Communication ----------

    override fun searchContacts(query: String, promise: Promise) {
        withServiceInBackground(promise, "CONTACTS_ERROR") { service ->
            promise.resolve(Communication.searchContacts(service, query))
        }
    }

    // ---------- File ----------

    override fun listFiles(path: String, promise: Promise) {
        withServiceInBackground(promise, "FILE_ERROR") { service ->
            promise.resolve(Files.list(service, path))
        }
    }

    override fun readFile(path: String, promise: Promise) {
        withServiceInBackground(promise, "FILE_ERROR") { service ->
            promise.resolve(Files.read(service, path))
        }
    }

    override fun writeFile(path: String, text: String, append: Boolean, promise: Promise) {
        withServiceInBackground(promise, "FILE_ERROR") { service ->
            promise.resolve(Files.write(service, path, text, append))
        }
    }

    override fun manageFile(operation: String, path: String, target: String?, promise: Promise) {
        withServiceInBackground(promise, "FILE_ERROR") { service ->
            promise.resolve(Files.manage(service, operation, path, target))
        }
    }
}
