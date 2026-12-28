# Notification access and actions

Use `kit.notification` to show a list of active Android notifications, dismiss a selected item, open it, press one of its buttons or send a supported inline reply. You can do this without opening the notification panel.

| Task | TypeScript call |
| --- | --- |
| [List active notifications](#1-getall) | `notification.getAll()` |
| [Dismiss a notification](#2-dismiss) | `notification.dismiss(key)` |
| [Open a notification](#open-the-notification) | `notification.performAction(key)` |
| [Press a button](#press-a-button) | `notification.performAction(key, actionIndex)` |
| [Reply inline](#reply-inline) | `notification.performAction(key, actionIndex, reply)` |

For playback controls such as Play and Pause, see [Media](media-functionality.md). Both modules use the same notification listener.

## Android setup

### Register the listener once

In your app's `android/app/src/main/AndroidManifest.xml`, paste this service **inside the existing `<application>` element**. Skip this step if you already registered it for Media.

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

Rebuild your Android app after changing the manifest. The library includes the Kotlin class. Your app registers it with Android.

`BIND_NOTIFICATION_LISTENER_SERVICE` belongs on the service as `android:permission`. It restricts who can bind to the listener. Adding it as a `<uses-permission>` entry will not grant notification access. You do not need `POST_NOTIFICATIONS` to read or act on existing notifications.

### Let the user enable both services

1. **Accessibility** — this package checks for a connected accessibility service before every notification call.
2. **Notification access** — Android must connect the registered listener to read active notifications. Explain that access can expose private messages and other sensitive content. Let the user decide whether to enable it.

Use separate buttons for the two settings screens. The following examples share these imports and variables.

```ts
import { createAccessibilityKit } from 'react-native-accessibility-kit';
import type { INotificationInfo } from 'react-native-accessibility-kit';

const kit = createAccessibilityKit();
const { notification } = kit;

async function openAccessibilitySetup() {
  await kit.service.openAccessibilitySettings();
}

async function openNotificationSetup() {
  if (!(await kit.service.isConnected())) {
    throw new Error('Connect the accessibility service first.');
  }
  await kit.app.openIntent({
    action: 'android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS',
  });
}
```

Opening Settings only displays the screen. Ask the user to select your app and enable access. When they return, run `getAll()` to check whether the listener is connected. Avoid repeatedly opening Settings if access is declined.

## 1. getAll()

`getAll(): Promise<INotificationInfo[]>`

Returns a snapshot of active notifications available to the listener. Refresh the list when the user returns to your screen or completes an action. The module does not provide notification history or a live event subscription.

```ts
async function notificationsForApp(packageName: string) {
  const items = await notification.getAll();
  return items
    .filter(item => item.packageName === packageName)
    .sort((a, b) => b.postedAt - a.postedAt);
}
```

### What do `key`, `actionIndex` and `reply` mean?

Imagine WhatsApp shows two messages. Both come from the same app, so the package name alone cannot tell you which message the user selected.

```text
┌──────────────────────────────────┐
│ WhatsApp · Rahul                 │  key = "notification_101"
│ Are we meeting today?            │
│                                  │
│ [Mark as read]          [Reply]  │
│  actions[0]          actions[1]  │
└──────────────────────────────────┘

┌──────────────────────────────────┐
│ WhatsApp · Amit                  │  key = "notification_102"
│ Are you free tomorrow?           │
└──────────────────────────────────┘
```

| Parameter | Question | Example |
| --- | --- | --- |
| `key` | Which notification did the user select? | Rahul's message has the key `"notification_101"`. |
| `actionIndex` | Which button on that notification? | `0` selects Mark as read. `1` selects Reply. |
| `reply` | What text should the reply button send? | `"Yes, see you at 5."` |

Android supplies the real keys. The keys and button order here are examples. Use the current result from `getAll()`. Rahul's entry might look like this.

```json
{
  "key": "notification_101",
  "packageName": "com.whatsapp",
  "title": "Rahul",
  "text": "Are we meeting today?",
  "postedAt": 1765000000000,
  "dismissible": true,
  "actions": [
    { "title": "Mark as read", "needsReply": false },
    { "title": "Reply", "needsReply": true }
  ]
}
```

Suppose `item` is the notification the user selected from your list. Each row below is a separate choice for Rahul's example.

| User's choice | Call |
| --- | --- |
| Open Rahul's message | `notification.performAction(item.key)` |
| Press Mark as read | `notification.performAction(item.key, 0)` |
| Send a confirmed reply | `notification.performAction(item.key, 1, 'Yes, see you at 5.')` |
| Clear the notification | `notification.dismiss(item.key)` |

**Omitting the index and passing `0` do different things.** Omitting it taps the notification body. Passing `0` presses the first button. The index counts buttons inside `item.actions`, starting at zero.

### Find the reply button without guessing its index

```ts
function findReplyIndex(item: INotificationInfo) {
  return item.actions.findIndex(action => action.needsReply);
}
```

For Rahul's example, this returns `1`. If the result is `-1`, hide the inline reply option. If multiple buttons accept text, let the user choose the intended one. Confirm the recipient and message before calling [the inline reply helper](#reply-inline).

### Notification fields

| Field | How to use it |
| --- | --- |
| `key` | Pass this exact value to `dismiss()` or `performAction()`. Always use a key from the current list. |
| `packageName` | Identifies the app that posted the notification. One app can post several notifications. |
| `title`, `text` | Optional display content. Either can be `null`. Avoid logging or storing private content unnecessarily. |
| `postedAt` | Posting time in milliseconds. Convert it with `new Date(item.postedAt)`. |
| `dismissible` | Whether Android reports that the notification can be cleared. |
| `actions` | Available buttons in their original order. Each title can be `null`. An empty array means there are no listed buttons. |

An empty result `[]` is a successful query with no items. Missing listener access rejects the Promise.

## 2. dismiss()

`dismiss(key: string): Promise<boolean>`

Request removal of a single notification after the user chooses to clear it.

```ts
async function dismissSelected(item: INotificationInfo) {
  if (!item.dismissible) return false;
  return notification.dismiss(item.key);
}
```

The native method checks the current notification again. It returns `false` if the item has disappeared or cannot be cleared. A result of `true` means the dismissal request was issued. Clearing a notification does not guarantee that the originating app marks a message as read.

## 3. performAction()

`performAction(key: string, actionIndex?: number, reply?: string): Promise<boolean>`

The posting app supplies the actions. Show the user the target notification and selected action before running it. Actions can send messages or change data in another app.

### Open the notification

Omit the index to request the same action as tapping the notification body.

```ts
async function openSelected(item: INotificationInfo) {
  return notification.performAction(item.key);
}
```

If the app supplied no opening action, the Promise rejects. A notification can still have buttons even if its body cannot be opened.

### Press a button

Use the zero-based position in the original `actions` array. In the example above, index `0` means **Mark as read**. Omitting the index opens the notification body instead.

```ts
async function pressSelectedButton(item: INotificationInfo, index: number) {
  const button = item.actions[index];
  if (!button || button.needsReply) return false;
  return notification.performAction(item.key, index);
}
```

Keep the original index if your UI filters or reorders buttons. Titles and positions vary across apps, languages and notification updates.

### Reply inline

Use a button with `needsReply: true`. This means Android exposes a free-form text input for that action. In the example above, Reply has index `1`.

```ts
async function sendConfirmedReply(
  item: INotificationInfo,
  index: number,
  reply: string,
) {
  if (!item.actions[index]?.needsReply || !reply.trim()) return false;
  return notification.performAction(item.key, index, reply);
}
```

Call this helper only after the user confirms the recipient and text. It can send immediately. Supplying text to a regular button or omitting text from a reply button causes a rejection. If the notification has changed since selection, refresh it and let the user review the current actions again.

## Results and troubleshooting

| Result | Meaning or next step |
| --- | --- |
| `true` | The native request was issued. Verify the outcome separately when delivery or completion matters. |
| `false` | The selected notification is gone or a dismissal was unavailable. Refresh the list. |
| `SERVICE_NOT_CONNECTED` | Check that the accessibility service is running. |
| `PERMISSION_REQUIRED` | The notification listener is disconnected. Check its manifest registration and Notification access setting. If just enabled, allow time for it to connect. |
| `NOTIFICATION_ERROR` | Check the action index, reply requirements and whether the target app still offers the action. An expired action can also fail. |

```ts
async function refreshNotifications() {
  try {
    return await notification.getAll();
  } catch (error) {
    const code = (error as { code?: string })?.code;
    if (code === 'PERMISSION_REQUIRED') {
      throw new Error('Check Notification access for this app.');
    }
    throw error;
  }
}
```

[Permission reference](needed-permissions.md) · [TypeScript wrapper](../src/module/Notifications.ts) · [Kotlin implementation](../android/src/main/java/com/accessibilitykit/module/Notifications.kt) · [README](../README.md)
