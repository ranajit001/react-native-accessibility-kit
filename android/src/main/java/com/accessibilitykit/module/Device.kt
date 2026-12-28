package com.accessibilitykit.module

import android.app.KeyguardManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.os.BatteryManager
import android.os.PowerManager
import android.provider.Settings
import com.accessibilitykit.KitAccessibilityService
import com.facebook.react.bridge.Arguments
import com.facebook.react.bridge.WritableMap
import kotlin.math.roundToInt

/** The phone itself. All levels are ratios from 0 to 1. */
internal object Device {

    // These names must match VolumeStream in types.ts.
    private val streams = mapOf(
        "media" to AudioManager.STREAM_MUSIC,
        "ring" to AudioManager.STREAM_RING,
        "alarm" to AudioManager.STREAM_ALARM,
        "notification" to AudioManager.STREAM_NOTIFICATION,
        "call" to AudioManager.STREAM_VOICE_CALL
    )

    // Android stores the brightness as a number from 0 to 255.
    private const val MAX_BRIGHTNESS = 255

    fun getState(service: KitAccessibilityService): WritableMap {
        val battery = service.getSystemService(BatteryManager::class.java)
        val audio = service.getSystemService(AudioManager::class.java)
        val brightness = Settings.System.getInt(service.contentResolver, Settings.System.SCREEN_BRIGHTNESS)

        val volume = Arguments.createMap()
        for ((name, stream) in streams) {
            volume.putDouble(name, audio.getStreamVolume(stream).toDouble() / audio.getStreamMaxVolume(stream))
        }

        // These names must match IDeviceState in types.ts.
        return Arguments.createMap().apply {
            putDouble("battery", battery.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) / 100.0)
            putBoolean("charging", battery.isCharging)
            putMap("volume", volume)
            putDouble("brightness", (brightness.toDouble() / MAX_BRIGHTNESS).coerceAtMost(1.0))
            putBoolean("screenOn", service.getSystemService(PowerManager::class.java).isInteractive)
            putBoolean("locked", service.getSystemService(KeyguardManager::class.java).isKeyguardLocked)
        }
    }

    fun setVolume(service: KitAccessibilityService, level: Double, streamName: String): Boolean {
        checkLevel(level)
        val stream = requireNotNull(streams[streamName]) { "Unknown volume stream: $streamName" }

        val audio = service.getSystemService(AudioManager::class.java)
        val volume = (level * audio.getStreamMaxVolume(stream)).roundToInt()
        audio.setStreamVolume(stream, volume, AudioManager.FLAG_SHOW_UI)
        return true
    }

    fun setBrightness(service: KitAccessibilityService, level: Double): Boolean {
        checkLevel(level)
        if (!Settings.System.canWrite(service)) {
            throw KitException(
                "PERMISSION_REQUIRED",
                "Add WRITE_SETTINGS to the app's manifest and let the user allow \"Modify system settings\"."
            )
        }

        // With automatic brightness on, Android would change it back.
        val settings = service.contentResolver
        Settings.System.putInt(
            settings,
            Settings.System.SCREEN_BRIGHTNESS_MODE,
            Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
        )

        // At least 1, because 0 makes the screen black on some phones.
        val brightness = (level * MAX_BRIGHTNESS).roundToInt().coerceAtLeast(1)
        return Settings.System.putInt(settings, Settings.System.SCREEN_BRIGHTNESS, brightness)
    }

    fun setFlashlight(service: KitAccessibilityService, on: Boolean): Boolean {
        val cameras = service.getSystemService(CameraManager::class.java)
        val cameraWithFlash = cameras.cameraIdList.firstOrNull { id ->
            cameras.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        } ?: throw KitException("NOT_SUPPORTED", "This phone has no flashlight.")

        cameras.setTorchMode(cameraWithFlash, on)
        return true
    }

    private fun checkLevel(level: Double) =
        require(level in 0.0..1.0) { "The level must be a number from 0 to 1." }
}
