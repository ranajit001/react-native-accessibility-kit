package com.accessibilitykit.module

import android.graphics.Rect
import android.os.Build
import android.view.accessibility.AccessibilityNodeInfo
import com.accessibilitykit.KitAccessibilityService
import com.facebook.react.bridge.Arguments
import com.facebook.react.bridge.Promise
import com.facebook.react.bridge.WritableArray
import com.facebook.react.bridge.WritableMap
import java.lang.ref.WeakReference
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit

/** Reads the screen and clicks items from the latest screen tree. */
internal class Perception {

    // Android may need to fetch nodes from another process. Keep reads off the UI
    // thread, in request order, and let the worker exit when there is no work.
    private val reader = ThreadPoolExecutor(
        0, 1, 30L, TimeUnit.SECONDS, LinkedBlockingQueue()
    )

    // Reads and clicks run in order on the same worker. Never restart IDs for a new tree.
    private var nextNodeId = 1
    private val nodesById = mutableMapOf<Int, ClickTarget>()
    private var treeService = WeakReference<KitAccessibilityService>(null)

    // A label such as "Wi-Fi" may be inside a clickable row. Keep both for the click.
    private class ClickTarget(val node: AccessibilityNodeInfo, val clickableParent: ClickTarget? = null) {
        // refresh() updates the node in place. Remember the original label in case a list reuses it.
        private val text = node.text?.toString()
        private val description = node.contentDescription?.toString()

        fun isCurrent(): Boolean =
            node.refresh() && node.isVisibleToUser && node.isEnabled &&
                node.text?.toString() == text && node.contentDescription?.toString() == description
    }

    /** Returns the app's package name and the visible items as a tree. */
    fun getScreenTree(service: KitAccessibilityService, promise: Promise) {
        reader.execute {
            clearTree()
            if (KitAccessibilityService.instance !== service) {
                promise.reject("SERVICE_NOT_CONNECTED", "Accessibility service is not connected.")
                return@execute
            }

            // The bridge's error handler only covers scheduling, not work on this thread.
            try {
                val root = service.rootInActiveWindow
                if (root == null) {
                    promise.reject("NO_ACTIVE_WINDOW", "No readable window is active.")
                    return@execute
                }

                val packageName = root.packageName?.toString()
                val nodes = Arguments.createArray()
                collectTree(root, nodes)

                val tree = Arguments.createMap().apply {
                    putString("packageName", packageName)
                    putArray("nodes", nodes)
                }
                treeService = WeakReference(service)
                promise.resolve(tree)
            } catch (e: StackOverflowError) {
                clearTree()
                promise.reject("GET_SCREEN_TREE_ERROR", "The screen tree is too deeply nested.")
            } catch (e: Exception) {
                clearTree()
                promise.reject("GET_SCREEN_TREE_ERROR", e)
            }
        }
    }

    fun clickNode(service: KitAccessibilityService, nodeId: Double, promise: Promise) {
        reader.execute {
            if (KitAccessibilityService.instance !== service) {
                promise.reject("SERVICE_NOT_CONNECTED", "Accessibility service is not connected.")
                return@execute
            }
            try {
                promise.resolve(clickCurrentNode(service, nodeId))
            } catch (e: Exception) {
                promise.reject("CLICK_NODE_ERROR", e)
            }
        }
    }

    private fun clickCurrentNode(service: KitAccessibilityService, nodeId: Double): Boolean {
        val id = nodeId.toInt()
        if (id.toDouble() != nodeId || treeService.get() !== service) return false
        val item = nodesById[id] ?: return false

        // A dialog or another app may now be in front of the original window.
        val root = service.rootInActiveWindow ?: return false
        try {
            if (root.windowId != item.node.windowId) return false
        } finally {
            release(root)
        }

        if (!item.isCurrent()) return false
        val target = item.clickableParent ?: item
        if (target !== item && !target.isCurrent()) return false
        return target.node.isClickable && target.node.performAction(AccessibilityNodeInfo.ACTION_CLICK)
    }

    private fun clearTree() {
        for (item in nodesById.values) release(item.node)
        nodesById.clear()
        treeService.clear()
    }

    fun shutdown() {
        reader.execute { clearTree() }
        reader.shutdown()
    }

    /** Read one screen element, then repeat for each of its children. */
    private fun collectTree(
        node: AccessibilityNodeInfo, output: WritableArray, clickableParent: ClickTarget? = null
    ) {
        var retained = false
        try {
            val element = readElement(node)
            val button = when {
                !node.isEnabled -> null
                node.isClickable && element != null -> ClickTarget(node)
                else -> clickableParent
            }

            // If we skip an empty container, its children go directly into the parent's list.
            val children = if (element == null) output else Arguments.createArray()

            for (index in 0 until node.childCount) {
                val child = node.getChild(index) ?: continue
                collectTree(child, children, button)
            }

            if (element != null) {
                val id = nextNodeId++
                element.putInt("id", id)
                element.putArray("children", children)
                output.pushMap(element)

                if (button != null) {
                    nodesById[id] = if (button.node === node) button else ClickTarget(node, button)
                    retained = true
                }
            }
        } finally {
            if (!retained) release(node)
        }
    }

    /** Return null for a node that has nothing to show or interact with. */
    private fun readElement(node: AccessibilityNodeInfo): WritableMap? {
        if (!node.isVisibleToUser) return null

        // An empty input may show its placeholder as text.
        val showingHint = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && node.isShowingHintText
        val text = if (showingHint) null else node.text?.toString()
        val description = node.contentDescription?.toString()
        val hasLabel = !text.isNullOrEmpty() || !description.isNullOrEmpty()
        val interactive = node.isClickable || node.isCheckable || node.isEditable || node.isScrollable
        if (!hasLabel && !interactive) return null

        val hint = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) node.hintText?.toString() else null
        node.getBoundsInScreen(rect)
        return Arguments.createMap().apply {
            putString("type", node.className?.toString()?.substringAfterLast('.') ?: "View")
            putString("text", text)
            putString("contentDescription", description)
            putMap("bounds", readBounds())
            putInt("x", rect.centerX())
            putInt("y", rect.centerY())
            putBoolean("clickable", node.isClickable)
            putString("hint", hint)
            if (node.isCheckable) putBoolean("checked", node.isChecked) else putNull("checked")
            putBoolean("enabled", node.isEnabled)
            putBoolean("editable", node.isEditable)
            putBoolean("scrollable", node.isScrollable)
        }
    }

    // The reader processes one node at a time, so it can reuse this rectangle.
    private val rect = Rect()

    private fun readBounds(): WritableMap {
        return Arguments.createMap().apply {
            putInt("left", rect.left)
            putInt("top", rect.top)
            putInt("right", rect.right)
            putInt("bottom", rect.bottom)
        }
    }

    @Suppress("DEPRECATION")
    private fun release(node: AccessibilityNodeInfo) {
        // Android stopped pooling accessibility nodes in API 33.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) node.recycle()
    }
}
