package com.accessibilitykit.module

import android.content.ComponentName
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import com.accessibilitykit.KitAccessibilityService
import com.accessibilitykit.KitNotificationListener
import com.facebook.react.bridge.WritableArray

/** Music and video that other apps play. Android asks for notification access for this too. */
internal object Media {

    fun getSessions(service: KitAccessibilityService): WritableArray =
        // These names must match IMediaSession in types.ts.
        sessions(service).toJsArray { session ->
            val metadata = session.metadata
            putString("packageName", session.packageName)
            putString("title", metadata?.getString(MediaMetadata.METADATA_KEY_TITLE))
            putString("artist", metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST))
            putString("album", metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM))
            putBoolean("playing", session.playbackState?.state == PlaybackState.STATE_PLAYING)
        }

    /** Returns false when the app has nothing to play. */
    fun performAction(service: KitAccessibilityService, packageName: String, action: String): Boolean {
        val session = sessions(service).firstOrNull { it.packageName == packageName } ?: return false
        val controls = session.transportControls

        // These names must match MediaAction in types.ts.
        when (action) {
            "play" -> controls.play()
            "pause" -> controls.pause()
            "next" -> controls.skipToNext()
            "previous" -> controls.skipToPrevious()
            "stop" -> controls.stop()
            else -> throw IllegalArgumentException("Unknown media action: $action")
        }
        return true
    }

    private fun sessions(service: KitAccessibilityService): List<MediaController> {
        val listener = ComponentName(service, KitNotificationListener::class.java)
        try {
            return service.getSystemService(MediaSessionManager::class.java).getActiveSessions(listener)
        } catch (e: SecurityException) {
            throw KitNotificationListener.noAccess()
        }
    }
}


/*
 * MEDIA MODULE — HOW IT WORKS
 *
 * This module controls music and video playback in other Android apps.
 * It works with Android's MediaSession system and does not require
 * the media notification to be visible.
 *
 *                         Android Applications
 *                                  │
 *             ┌────────────────────┼────────────────────┐
 *             │                    │                    │
 *          Spotify              YouTube             VLC Player
 *             │                    │                    │
 *        MediaSession         MediaSession         MediaSession
 *             │                    │                    │
 *             └────────────────────┼────────────────────┘
 *                                  │
 *                                  ▼
 *                        MediaSessionManager
 *                                  │
 *                   ┌──────────────┴──────────────┐
 *                   │                             │
 *                   ▼                             ▼
 *          Android Media Controls              Media.kt
 *          (Notification Panel)                   │
 *                                                 ▼
 *                                             sessions()
 *                                                 │
 *                                                 ▼
 *                                      getActiveSessions(listener)
 *                                                 │
 *                                                 ▼
 *                                      List<MediaController>
 *                                                 │
 *                              ┌──────────────────┴──────────────────┐
 *                              │                                     │
 *                              ▼                                     ▼
 *                         getSessions()                       performAction()
 *                              │                                     │
 *                       Read metadata                         Find matching
 *                              │                               packageName
 *                   ┌──────────┼──────────┐                          │
 *                   │          │          │                          ▼
 *                 Title      Artist     Album                 Session found?
 *                   │          │          │                     /        \
 *                   └──────────┼──────────┘                   No          Yes
 *                              │                              │            │
 *                     Read playback state                 return false     ▼
 *                              │                                   transportControls
 *                              ▼                                          │
 *                         toJsArray()                     ┌───────┬───────┼───────┬───────┐
 *                              │                          │       │       │       │       │
 *                              ▼                        play    pause    next  previous  stop
 *                       IMediaSession[]                   │       │       │       │       │
 *                              │                          └───────┴───────┼───────┴───────┘
 *                              │                                          │
 *                              ▼                                          ▼
 *                          TypeScript                                return true
 *
 *
 * WHY DO WE NEED KitNotificationListener?
 *
 * Android requires authorization to access other apps' active media sessions.
 * Our package uses the user's notification access grant for this authorization.
 *
 *     val listener = ComponentName(service, KitNotificationListener::class.java)
 *
 *     ComponentName identifies our notification listener service.
 *     It does not contain notification data.
 *
 *     mediaSessionManager.getActiveSessions(listener)
 *
 *     Android checks whether our notification listener has access.
 *     If authorized, Android returns the active media controllers.
 *
 *                         getActiveSessions(listener)
 *                                    │
 *                                    ▼
 *                       Notification access granted?
 *                              /             \
 *                            No               Yes
 *                            │                 │
 *                            ▼                 ▼
 *                     SecurityException   Active media sessions
 *                            │                 │
 *                            ▼                 ▼
 *                    PERMISSION_REQUIRED  List<MediaController>
 *
 *
 * WHAT IF A VIDEO IS PLAYING WITHOUT A NOTIFICATION?
 *
 *     Video player with an active MediaSession
 *     ├── Notification visible     → Can request playback controls
 *     └── Notification hidden      → Can request playback controls
 *
 *     Video player without an active MediaSession
 *     └── No matching session      → Cannot control through this module
 *
 * A player can be in the foreground, background or fullscreen.
 * Its MediaSession must be active and support the requested action.
 *
 *
 * DIFFERENCE BETWEEN MODULES
 *
 *     Media.kt         → Controls active music and video playback.
 *     Notifications.kt → Reads and interacts with actual notifications.
 *     Files.kt         → Manages files stored on the device.
 *     Device.kt        → Controls system volume and other device settings.
 *
 *
 * REQUIRED ACCESS
 *
 *     1. Accessibility service must be connected for this package.
 *     2. The consuming app must declare KitNotificationListener
 *        in its AndroidManifest.xml.
 *     3. The user must enable Notification access in Android Settings.
 *
 * No storage permissions are required for media playback controls.
 *
 *
 * TYPESCRIPT USAGE
 *
 *     const { media } = createAccessibilityKit();
 *
 *     const sessions = await media.getSessions();
 *
 *     await media.play("com.spotify.music");
 *     await media.pause("com.spotify.music");
 *     await media.next("com.spotify.music");
 *     await media.previous("com.spotify.music");
 *     await media.stop("com.spotify.music");
 *
 *
 * EXAMPLE RESPONSE FROM getSessions()
 *
 *     [
 *         {
 *             packageName: "com.spotify.music",
 *             title: "Example Song",
 *             artist: "Example Artist",
 *             album: "Example Album",
 *             playing: true
 *         }
 *     ]
 *
 *
 * RETURN VALUES
 *
 *     getSessions()
 *         Array → Available active media sessions.
 *         []    → No active media sessions available.
 *
 *     performAction()
 *         true  → Playback command was issued.
 *         false → No active session found for the requested package.
 *
 *     A successful command does not guarantee that the receiving
 *     application performed the requested playback action.
 *
 * ANDROID DOCUMENTATION
 *
 * https://developer.android.com/reference/android/media/session/MediaSessionManager
 * https://developer.android.com/reference/android/media/session/MediaController
 * https://developer.android.com/reference/android/service/notification/NotificationListenerService
 */
