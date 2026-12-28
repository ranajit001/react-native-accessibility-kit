# Media playback controls

Use `kit.media` for the playback controls you see in Android's notification panel, such as Play, Pause and Next. It works with music and video apps that expose active Android media sessions. You can control background playback without opening the panel or tapping a notification. A session can also be available when its notification is hidden.

For downloaded songs, photos or videos stored on the phone, see [Files](files-functionality.md).

## Register the notification listener

Add this service **inside the existing `<application>` element** in your app's `android/app/src/main/AndroidManifest.xml` if you use `kit.media` or `kit.notification`. Declare it once even if you use both.

```xml
<service
    android:name="com.accessibilitykit.KitNotificationListener"
    android:permission="android.permission.BIND_NOTIFICATION_LISTENER_SERVICE"
    android:exported="false">

    <intent-filter>
        <action android:name="android.service.notification.NotificationListenerService" />
    </intent-filter>

</service>
```

Keep `BIND_NOTIFICATION_LISTENER_SERVICE` on the service as `android:permission`. Do not add it as a `<uses-permission>` entry. Rebuild your Android app after adding the service.

## Required user access

All media methods require two separate settings in this package.

1. **Accessibility service** — the native bridge checks that the service is connected.
2. **Notification access** — Android uses the enabled notification listener to authorize access to [active media sessions](https://developer.android.com/reference/android/media/session/MediaSessionManager#getActiveSessions(android.content.ComponentName)).

You can skip storage permissions, `READ_MEDIA_AUDIO`, `READ_MEDIA_VIDEO` and `POST_NOTIFICATIONS` for these controls.

Explain that notification access can expose private notification content beyond media controls. Let the user decide whether to grant it. Open each settings page from a separate user action.

```ts
import { createAccessibilityKit } from 'react-native-accessibility-kit';

const kit = createAccessibilityKit();
const { media } = kit;

async function openAccessibilitySetup() {
  await kit.service.openAccessibilitySettings();
}

async function openNotificationAccess() {
  if (!(await kit.service.isConnected())) {
    throw new Error('Connect the accessibility service first.');
  }
  await kit.app.openIntent({
    action: 'android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS',
  });
}
```

In Notification access settings, the user selects your app and enables access. Opening Settings alone grants nothing. After the user returns, call `getSessions()` to check the result.

## Find active players

`media.getSessions(): Promise<IMediaSession[]>`

Use the setup above and run the following examples inside async functions.

```ts
const sessions = await media.getSessions();
const playing = sessions.filter(session => session.playing);
```

Example response for one active player

```json
[
  {
    "packageName": "com.spotify.music",
    "title": "Example Song",
    "artist": "Example Artist",
    "album": null,
    "playing": true
  }
]
```

- Use `packageName` to target a player. Let the user choose when several players are available.
- Title, artist and album can each be `null` when the player omits metadata.
- `playing` is true only for the playing state. Paused, buffering and unknown states all give `false`.
- An empty array means the query succeeded and Android returned no active sessions. Start playback in the intended app and try again.

## Control a player

Pass the `packageName` from a session to the method you want. Each shortcut returns a `Promise<boolean>`.

For example, pass a session selected from your player list to a Pause button handler.

```ts
async function pausePlayer(packageName: string) {
  const sent = await media.pause(packageName);
  if (!sent) return 'Session unavailable. Refresh the player list.';
  return 'Pause requested';
}
```

| Shortcut | Request |
| --- | --- |
| `media.play(packageName)` | Start or resume the selected session |
| `media.pause(packageName)` | Pause playback |
| `media.next(packageName)` | Skip to the next item |
| `media.previous(packageName)` | Go to the previous item |
| `media.stop(packageName)` | Stop playback |

For a command chosen at runtime, you can also use `media.performAction(packageName, action)`.

The module looks up sessions again for each command and uses the first matching package. If that app has multiple sessions, you cannot select one by track title. A result of `false` means no matching session was found. A result of `true` means the command was issued. The player decides which actions it supports. Query the sessions again to verify a state change.

## Troubleshooting

| Rejected Promise code | What to check |
| --- | --- |
| `SERVICE_NOT_CONNECTED` | Check that the accessibility service is connected. |
| `PERMISSION_REQUIRED` | Ask the user to check Notification access for your app. |
| `MEDIA_ERROR` | Inspect the native error and refresh the session list before retrying. |

[Permission reference](needed-permissions.md) · [Kotlin implementation](../android/src/main/java/com/accessibilitykit/module/Media.kt) · [README](../README.md)
