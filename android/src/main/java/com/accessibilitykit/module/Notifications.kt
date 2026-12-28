package com.accessibilitykit.module

import android.app.ActivityOptions
import android.app.Notification
import android.app.PendingIntent
import android.app.RemoteInput
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.service.notification.StatusBarNotification
import com.accessibilitykit.KitAccessibilityService
import com.accessibilitykit.KitNotificationListener
import com.facebook.react.bridge.WritableArray

/** The notifications in the status bar. The user has to turn on notification access first. */
internal object Notifications {

    fun getAll(): WritableArray =
        // These names must match INotificationInfo in types.ts.
        active().toJsArray { item ->
            val extras = item.notification.extras
            putString("key", item.key)
            putString("packageName", item.packageName)
            putString("title", extras.getCharSequence(Notification.EXTRA_TITLE)?.toString())
            putString("text", extras.getCharSequence(Notification.EXTRA_TEXT)?.toString())
            putDouble("postedAt", item.postTime.toDouble())
            putBoolean("dismissible", item.isClearable)
            putArray("actions", actionsOf(item).toJsArray { action ->
                putString("title", action.title?.toString())
                putBoolean("needsReply", replyInputsOf(action).isNotEmpty())
            })
        }

    /** Returns false when the notification is gone or cannot be dismissed. */
    fun dismiss(key: String): Boolean {
        val item = find(key) ?: return false
        if (!item.isClearable) return false

        KitNotificationListener.get().cancelNotification(key)
        return true
    }

    /**
     * Presses a button of the notification, or opens the notification when actionIndex is null.
     * Returns false when the notification is gone.
     */
    fun performAction(
        service: KitAccessibilityService, key: String, actionIndex: Int?, reply: String?
    ): Boolean {
        val item = find(key) ?: return false

        if (actionIndex == null) {
            val open = requireNotNull(item.notification.contentIntent) { "This notification cannot be opened." }
            send(service, open, Intent())
            return true
        }

        val action = requireNotNull(actionsOf(item).getOrNull(actionIndex)) {
            "This notification has no action $actionIndex."
        }
        val replyInputs = replyInputsOf(action)
        require(replyInputs.isEmpty() == (reply == null)) {
            if (reply == null) "This action needs a reply." else "This action does not take a reply."
        }

        val answer = Intent()
        if (reply != null) {
            val results = Bundle()
            replyInputs.forEach { results.putCharSequence(it.resultKey, reply) }
            RemoteInput.addResultsToIntent(replyInputs, answer, results)
        }
        send(service, action.actionIntent, answer)
        return true
    }

    private fun active(): List<StatusBarNotification> =
        KitNotificationListener.get().activeNotifications.orEmpty().toList()

    private fun find(key: String) = active().firstOrNull { it.key == key }

    private fun actionsOf(item: StatusBarNotification): List<Notification.Action> =
        item.notification.actions.orEmpty().toList()

    /** The text boxes of an action, such as Reply in a chat app. */
    private fun replyInputsOf(action: Notification.Action): Array<RemoteInput> =
        action.remoteInputs.orEmpty().filter { it.allowFreeFormInput }.toTypedArray()

    /** Does what the other app prepared for this button. */
    private fun send(service: KitAccessibilityService, prepared: PendingIntent, answer: Intent) {
        // Since Android 14, an app must say that a button may open a screen from the background.
        val options = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ActivityOptions.makeBasic()
                .setPendingIntentBackgroundActivityStartMode(
                    ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
                )
                .toBundle()
        } else {
            null
        }
        prepared.send(service, 0, answer, null, null, null, options)
    }
}
