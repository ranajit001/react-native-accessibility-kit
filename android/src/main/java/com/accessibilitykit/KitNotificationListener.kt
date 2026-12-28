package com.accessibilitykit

import android.service.notification.NotificationListenerService
import com.accessibilitykit.module.KitException

/**
 * The service Android starts when the user gives the app notification access.
 * It works like KitAccessibilityService: it keeps itself in `instance`.
 *
 * DOCS: https://developer.android.com/reference/android/service/notification/NotificationListenerService
 */
class KitNotificationListener : NotificationListenerService() {

    companion object {
        @Volatile
        private var instance: KitNotificationListener? = null

        /** The running listener, or an error that tells the app what to do. */
        internal fun get(): KitNotificationListener = instance ?: throw noAccess()

        internal fun noAccess() = KitException(
            "PERMISSION_REQUIRED",
            "Let the user turn on notification access for this app. If it is already on, turn it off and on again."
        )
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        instance = this
    }

    override fun onListenerDisconnected() {
        if (instance === this) instance = null
        super.onListenerDisconnected()
    }

    override fun onDestroy() {
        if (instance === this) instance = null
        super.onDestroy()
    }
}




//            KitNotificationListener.kt
//                        │
//           User enables notification access
//                        │
//                        ▼
//               onListenerConnected()
//                        │
//                 instance = this
//                        │
//            ┌───────────┴────────────┐
//            │                        │
//     Notifications.kt             Media.kt
//            │                        │
//          get()               Listener component
//            │                        │
//     ┌──────┴──────┐          MediaSessionManager
//     │             │                 │
//    Read        Dismiss         Media controls
//     │             │                 │
//     └─────────────┴─────────────────┘
//                        │
//                        ▼
//                    TypeScript

//             When disconnected
//                        │
//                        ▼
//         onListenerDisconnected()
//                or onDestroy()
//                        │
//                 instance = null
