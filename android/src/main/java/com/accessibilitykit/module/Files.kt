package com.accessibilitykit.module

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Environment
import com.accessibilitykit.KitAccessibilityService
import com.facebook.react.bridge.WritableArray
import java.io.File

/**
 * The user's files, such as Download and Documents. A path is relative to that storage
 * ("Download/notes.txt") or complete ("/storage/emulated/0/Download/notes.txt").
 */
internal object Files {

    // A larger file could use up the memory of the app.
    private const val MAX_READ_BYTES = 1_000_000L

    fun list(service: KitAccessibilityService, path: String): WritableArray {
        val folder = open(service, path)
        val files = requireNotNull(folder.listFiles()) { "$path is not a folder that can be read." }

        // These names must match IFileInfo in types.ts.
        return files.sortedBy { it.name.lowercase() }.toJsArray { file ->
            putString("name", file.name)
            putString("path", file.path)
            putBoolean("isFolder", file.isDirectory)
            putDouble("size", file.length().toDouble())
            putDouble("modifiedAt", file.lastModified().toDouble())
        }
    }

    /** Returns the text of a file. */
    fun read(service: KitAccessibilityService, path: String): String {
        val file = open(service, path)
        require(file.isFile) { "$path is not a file." }
        require(file.length() <= MAX_READ_BYTES) { "$path is larger than 1 MB." }
        return file.readText()
    }

    /** Writes text to a file. It replaces the old text, or adds to it when append is true. */
    fun write(service: KitAccessibilityService, path: String, text: String, append: Boolean): Boolean {
        val file = open(service, path)
        file.parentFile?.mkdirs()
        if (append) file.appendText(text) else file.writeText(text)
        return true
    }

    /** Never replaces an existing file, and only deletes a folder when it is empty. */
    fun manage(service: KitAccessibilityService, operation: String, path: String, target: String?): Boolean {
        val file = open(service, path)

        // These names must match FileOperation in types.ts.
        return when (operation) {
            "createFolder" -> file.mkdirs() || file.isDirectory
            "delete" -> {
                require(file.list().isNullOrEmpty()) { "$path is not empty." }
                file.delete()
            }
            "copy" -> file.copyRecursively(openTarget(service, file, target))
            "move" -> file.renameTo(openTarget(service, file, target))
            else -> throw IllegalArgumentException("Unknown file operation: $operation")
        }
    }

    private fun openTarget(service: KitAccessibilityService, source: File, target: String?): File {
        val file = open(service, requireNotNull(target) { "Give a target path." })
        require(source.exists()) { "${source.path} does not exist." }
        require(!file.exists()) { "$target already exists." }
        require(!file.startsWith(source)) { "A folder cannot go inside itself." }
        file.parentFile?.mkdirs()
        return file
    }

    /** Turns a path into a file, but only inside the user's storage and with permission. */
    private fun open(service: KitAccessibilityService, path: String): File {
        val hasAccess = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            service.checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) ==
                PackageManager.PERMISSION_GRANTED
        }
        if (!hasAccess) {
            throw KitException(
                "PERMISSION_REQUIRED",
                "Add MANAGE_EXTERNAL_STORAGE to the app's manifest and let the user allow \"All files access\". " +
                    "Before Android 11, the app needs WRITE_EXTERNAL_STORAGE instead."
            )
        }

        // canonicalFile removes every "..", so a path cannot leave the storage and
        // reach the app's private data, such as saved keys.
        val storage = Environment.getExternalStorageDirectory().canonicalFile
        val file = (if (path.startsWith("/")) File(path) else File(storage, path)).canonicalFile
        if (!file.startsWith(storage)) {
            throw KitException("INVALID_PATH", "$path is outside the user's storage.")
        }
        return file
    }
}
