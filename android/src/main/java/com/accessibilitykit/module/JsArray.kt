package com.accessibilitykit.module

import com.facebook.react.bridge.Arguments
import com.facebook.react.bridge.WritableArray
import com.facebook.react.bridge.WritableMap

/**
 * Converts a Kotlin collection into an array of objects
 * that React Native can return to JavaScript.
 *
 * For example, getInstalledApps() in Apps.kt produces:
 *
 * Kotlin:
 *   List<Pair<String, String>>
 *   [("Chrome", "com.android.chrome")]
 *
 * But the TypeScript developer expects:
 *   [{ name: "Chrome", packageName: "com.android.chrome" }]
 *
 * This helper creates a WritableArray and a WritableMap
 * for each item. The caller defines the property names
 * using putString(), putInt(), putBoolean(), etc.
 *
 * Keeping this logic here avoids repeating the same
 * conversion code in every module.
 */


 
internal fun <T> Iterable<T>.toJsArray(fill: WritableMap.(T) -> Unit): WritableArray {
    val array = Arguments.createArray()
    for (item in this) {
        array.pushMap(Arguments.createMap().apply { fill(item) })
    }
    return array
}
