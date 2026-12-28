package com.accessibilitykit.module

import android.content.Intent
import android.net.Uri
import com.accessibilitykit.KitAccessibilityService
import com.facebook.react.bridge.ReadableMap
import com.facebook.react.bridge.WritableArray

/** Finds and opens other apps. */
internal object Apps {

    /** Returns the name and package name of every app that has an icon in the launcher. */
    fun getInstalledApps(service: KitAccessibilityService): WritableArray {
        val packageManager = service.packageManager
        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)

        return packageManager.queryIntentActivities(launcherIntent, 0)
            .distinctBy { it.activityInfo.packageName } // some apps have more than one icon
            .toJsArray { app ->
                putString("name", app.loadLabel(packageManager).toString())
                putString("packageName", app.activityInfo.packageName)
            }
    }

    fun launch(service: KitAccessibilityService, packageName: String): Boolean {
        val intent = service.packageManager.getLaunchIntentForPackage(packageName)
            ?: throw KitException("APP_NOT_FOUND", "$packageName is not installed or cannot be opened.")

        service.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        return true
    }

    /** Asks Android to open something: a web address, a phone number, a settings screen... */
    fun openIntent(
        service: KitAccessibilityService,
        action: String,
        data: String?,
        type: String?,
        packageName: String?,
        extras: ReadableMap?
    ): Boolean {
        val intent = Intent(action)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            .setDataAndType(data?.let { Uri.parse(it) }, type)
            .setPackage(packageName)
        if (extras != null) putExtras(intent, extras)

        // When no app can open it, Android throws an error.
        service.startActivity(intent)
        return true
    }

    private fun putExtras(intent: Intent, extras: ReadableMap) {
        for ((name, value) in extras.toHashMap()) {
            when (value) {
                is String -> intent.putExtra(name, value)
                is Boolean -> intent.putExtra(name, value)
                is Number -> {
                    // JavaScript has one kind of number, but Android apps expect an Int for 7.
                    val number = value.toDouble()
                    val whole = number.toInt()
                    if (whole.toDouble() == number) intent.putExtra(name, whole) else intent.putExtra(name, number)
                }
                else -> throw IllegalArgumentException("Extra $name must be a text, a number or a boolean.")
            }
        }
    }
}
