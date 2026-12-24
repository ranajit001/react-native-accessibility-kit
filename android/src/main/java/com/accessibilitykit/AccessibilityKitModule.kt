package com.accessibilitykit

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import com.facebook.react.bridge.Promise
import com.facebook.react.bridge.ReactApplicationContext

/**
 * The Kotlin side of the package: the code that runs when TypeScript calls a native method.
 *
 * It extends NativeAccessibilityKitSpec, which codegen creates from the `Spec` interface in
 * src/NativeAccessibilityKit.ts. Every method in `Spec` must be overridden here.
 *
 * Methods answer through a Promise: resolve() returns a value to `await` in TypeScript,
 * and reject() throws an error there.
 */
class AccessibilityKitModule(reactContext: ReactApplicationContext) :
  NativeAccessibilityKitSpec(reactContext) {

  /** True when the user has turned on an accessibility service that belongs to this app. */
  override fun isServiceEnabled(promise: Promise) {
    val manager = reactApplicationContext
      .getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager

    // All accessibility services turned on in the phone, from every app.
    val services = manager.getEnabledAccessibilityServiceList(
      AccessibilityServiceInfo.FEEDBACK_ALL_MASK
    )

    // Is one of them ours? `it` is the service being checked.
    val enabled = services.any {
      it.resolveInfo.serviceInfo.packageName == reactApplicationContext.packageName
    }

    promise.resolve(enabled)
  }

  /** Opens the Accessibility settings. Only the user can turn the service on. */
  override fun openAccessibilitySettings(promise: Promise) {
    try {
      // An Intent asks Android to open a screen.
      val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
      // Needed because we may be opening the screen from outside an Activity.
      intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      reactApplicationContext.startActivity(intent)
      promise.resolve(null)
    } catch (error: Exception) {
      promise.reject("OPEN_SETTINGS_FAILED", error)
    }
  }
}
