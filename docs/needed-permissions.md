# Required access by feature

## Notifications and media playback controls

| Feature | Methods that require Notification access |
| --- | --- |
| [Notifications](notificationpermissionfunctionality.md) | `getAll()`, `dismiss()`, `performAction()` (open, press a button or reply) |
| [Media](media-functionality.md) | `getSessions()`, `play()`, `pause()`, `next()`, `previous()`, `stop()`, `performAction()` |

Both modules require the user to enable **Notification access** in Android Settings and connect the app's **accessibility service**. Neither module requires `POST_NOTIFICATIONS` for these operations.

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

## Optional manifest entries for other features

Add only the entries your app uses, above `<application>` in the app manifest.

```xml
<!-- Contacts -->
<uses-permission android:name="android.permission.READ_CONTACTS" />

<!-- Brightness -->
<uses-permission android:name="android.permission.WRITE_SETTINGS" />

<!-- Files on Android 11 and newer -->
<uses-permission android:name="android.permission.MANAGE_EXTERNAL_STORAGE" />

<!-- Files on Android 10 and earlier -->
<uses-permission android:name="android.permission.WRITE_EXTERNAL_STORAGE" android:maxSdkVersion="29" />
```
