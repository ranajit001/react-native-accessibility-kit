package com.accessibilitykit.module

import android.accessibilityservice.AccessibilityService
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.view.Display
import androidx.annotation.RequiresApi
import com.accessibilitykit.KitAccessibilityService
import com.facebook.react.bridge.Promise
import java.io.File
import java.util.concurrent.Executors
import kotlin.math.roundToInt

/** Takes pictures of the screen. */
internal class ConfigurableScreenshot {

    // Saves screenshots in the background, so the app does not freeze.
    private val executor = Executors.newSingleThreadExecutor()

    fun shutdown() = executor.shutdown()

    /** Saves an image in the app's cache folder and returns its file:// address. */
    @RequiresApi(Build.VERSION_CODES.R)
    fun takeScreenshot(
        service: KitAccessibilityService, format: String, quality: Int, maxDimension: Int?, promise: Promise
    ) {
        service.takeScreenshot(
            Display.DEFAULT_DISPLAY,
            executor,
            object : AccessibilityService.TakeScreenshotCallback {
                override fun onSuccess(screenshot: AccessibilityService.ScreenshotResult) {
                    try {
                        val folder = service.cacheDir
                        promise.resolve(saveScreenshot(screenshot, folder, format, quality, maxDimension))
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

    @RequiresApi(Build.VERSION_CODES.R)
    private fun saveScreenshot(
        screenshot: AccessibilityService.ScreenshotResult,
        folder: File,
        format: String,
        quality: Int,
        maxDimension: Int?
    ): String {
        // `use` closes the image memory when we are done, even after an error.
        return screenshot.hardwareBuffer.use { buffer ->
            val (encoder, extension) = when (format) {
                "webp" -> Bitmap.CompressFormat.WEBP_LOSSY to ".webp"
                "jpeg" -> Bitmap.CompressFormat.JPEG to ".jpg"
                "png" -> Bitmap.CompressFormat.PNG to ".png"
                else -> throw IllegalArgumentException("Unsupported screenshot format: $format")
            }

            val bitmap = Bitmap.wrapHardwareBuffer(buffer, screenshot.colorSpace)
                ?: throw IllegalStateException("Could not read the screenshot.")
            val image = scaleToFit(bitmap, maxDimension)

            val file = File.createTempFile("accessibility_kit_", extension, folder)
            try {
                file.outputStream().use { output ->
                    val saved = image.compress(encoder, quality, output)
                    check(saved) { "Could not save the screenshot." }
                }
            } catch (e: Exception) {
                file.delete() // do not leave half a picture behind
                throw e
            }

            Uri.fromFile(file).toString()
        }
    }

    /** Makes the image smaller, so that its longest side is maxDimension. Null keeps the size. */
    private fun scaleToFit(source: Bitmap, maxDimension: Int?): Bitmap {
        val longest = maxOf(source.width, source.height)
        if (maxDimension == null || longest <= maxDimension) return source

        val scale = maxDimension.toDouble() / longest
        val width = (source.width * scale).roundToInt().coerceAtLeast(1)
        val height = (source.height * scale).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(source, width, height, true)
    }
}
