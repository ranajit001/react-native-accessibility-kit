package com.accessibilitykit

import com.facebook.react.BaseReactPackage
import com.facebook.react.bridge.NativeModule
import com.facebook.react.bridge.ReactApplicationContext
import com.facebook.react.module.model.ReactModuleInfo
import com.facebook.react.module.model.ReactModuleInfoProvider

/**
 * Registers AccessibilityKitModule with React Native.
 *
 * React Native finds this class automatically (autolinking) when an app installs the package.
 * It only needs to change if the package gets another native module.
 */
class AccessibilityKitPackage : BaseReactPackage() {

  /** Creates the module when TypeScript asks for it by name. */
  override fun getModule(name: String, reactContext: ReactApplicationContext): NativeModule? =
    if (name == NativeAccessibilityKitSpec.NAME) AccessibilityKitModule(reactContext) else null

  /** Describes the module to React Native without creating it. */
  override fun getReactModuleInfoProvider() = ReactModuleInfoProvider {
    mapOf(
      NativeAccessibilityKitSpec.NAME to ReactModuleInfo(
        name = NativeAccessibilityKitSpec.NAME,
        className = NativeAccessibilityKitSpec.NAME,
        // Do not replace another module that has the same name.
        canOverrideExistingModule = false,
        // Create it on first use, not when the app starts.
        needsEagerInit = false,
        // Written in Kotlin, not C++.
        isCxxModule = false,
        // Uses the New Architecture.
        isTurboModule = true
      )
    )
  }
}
