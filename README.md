# react-native-accessibility-kit

Read the screen and control other Android apps from React Native: tap, type, scroll, open apps, answer notifications, control media and more.

It uses Android's official [`AccessibilityService`](https://developer.android.com/guide/topics/ui/accessibility/service), which the user turns on in the phone's settings. **Android only.** iOS is not supported.

> **This page describes 0.2.0, which is not on npm yet.** For the published version, read the [0.1.0 documentation](docs/v0.1.0/README.md). To upgrade, see [Migrating from 0.1.0](#migrating-from-010).

[`true` does not mean the screen is ready](#true-does-not-mean-the-screen-is-ready) · [Manifest and user access](#manifest-and-user-access) · [Modules and methods](#modules-and-methods) · [Quick start](#quick-start) · [Errors](#errors) · [Good to know](#good-to-know) · [Migrating from 0.1.0](#migrating-from-010) · [More documentation](#more-documentation)

## `true` does not mean the screen is ready

Every action tells you whether **Android did it**, not whether the **screen has changed**.

| Result | Meaning |
|---|---|
| `true` | Android accepted or finished the action |
| `false` | The action was not done |
| Error with a `code` | Something is wrong, for example the service is off. See [Errors](#errors). |

After `true`, the next screen can still be loading, or the app may not react at all. **Before the next step, read the screen again and check for the item you need.**

```ts
await kit.app.launch('com.android.settings'); // true: Android accepted it
const { packageName } = await kit.perception.getScreenTree();
// For a moment, packageName can still be the old app. Read again until it is the new one.
```

## Manifest and user access

Every module except `kit.service` needs the **accessibility service**. The package adds it to your app's manifest automatically, and the user turns it on in **Settings → Accessibility**.

Some modules need more. Add only the entries for the modules you use.

| Module | You add to the manifest | The user must also |
|---|---|---|
| Service, Global actions, Cursor, Keyboard, Perception, AI screen capture, Apps | Nothing | Nothing |
| Device | `WRITE_SETTINGS`, only for `setBrightness()` | Allow **Modify system settings** |
| Notifications | [Notification listener](#notification-listener) | Turn on **Notification access** |
| Media | The same [notification listener](#notification-listener) | Turn on **Notification access** |
| Communication | `READ_CONTACTS` | Accept the contacts prompt, which your app shows |
| Files, Android 11 and newer | `MANAGE_EXTERNAL_STORAGE` | Allow **All files access** |
| Files, Android 10 and older | `WRITE_EXTERNAL_STORAGE` | Accept the storage prompt, which your app shows |

Edit your app's `android/app/src/main/AndroidManifest.xml`, then rebuild the app.

### Permissions

Put these inside `<manifest>`, above `<application>`:

```xml
<!-- Device: setBrightness() -->
<uses-permission android:name="android.permission.WRITE_SETTINGS" />

<!-- Communication -->
<uses-permission android:name="android.permission.READ_CONTACTS" />

<!-- Files, Android 11 and newer -->
<uses-permission android:name="android.permission.MANAGE_EXTERNAL_STORAGE" />

<!-- Files, Android 10 and older -->
<uses-permission android:name="android.permission.WRITE_EXTERNAL_STORAGE" android:maxSdkVersion="29" />
```

### Notification listener

Put this inside `<application>`. Add it once, even if you use both Notifications and Media:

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

More about each permission: [Required access by feature](docs/needed-permissions.md).

## Modules and methods

Every method returns a `Promise`. The Output column shows what it resolves to. `?` marks an optional input. The named types are in [types.ts](src/types.ts).

| Method | Input | Output |
|---|---|---|
| **Service** `kit.service` | | [See detailed description](docs/service-functionality.md) |
| `isServiceEnabled()` | None | `boolean`: the user turned the service on |
| `openAccessibilitySettings()` | None | `boolean`: the settings screen was requested |
| `isConnected()` | None | `boolean`: the kit can be used now |
| **Global actions** `kit.globalAction` | | [See detailed description](docs/global-actions-functionality.md) |
| `back()` | None | `boolean` |
| `home()` | None | `boolean` |
| `recents()` | None | `boolean` |
| `notifications()` | None | `boolean` |
| `quickSettings()` | None | `boolean` |
| `powerDialog()` | None | `boolean` |
| `toggleSplitScreen()` | None | `boolean` |
| `lockScreen()` (Android 9+) | None | `boolean` |
| `takeScreenshot()` (Android 9+) | None | `boolean`: a normal screenshot, saved to the gallery. You get no file address. |
| **Cursor** `kit.cursor` | Positions are screen pixels | [See detailed description](docs/cursor-functionality.md) |
| `tap(x, y)` | `number`, `number` | `boolean` |
| `doubleTap(x, y)` | `number`, `number` | `boolean` |
| `longPress(x, y, durationMs?)` | `number`, `number`, `number` | `boolean` |
| `pressEnter()` (Android 11+) | None | `boolean` |
| `scrollUp()` | None | `boolean` |
| `scrollDown()` | None | `boolean` |
| `scrollLeft()` | None | `boolean` |
| `scrollRight()` | None | `boolean` |
| `gesture(touches, useScreenRatio?)` | `ITouch[]`, `boolean` (default `false`) | `boolean` |
| **Keyboard** `kit.keyboard` | Acts on the selected input | [See detailed description](docs/keyboard-functionality.md) |
| `type(text)` | `string`, replaces the old text | `boolean` |
| `pressEnter()` (Android 11+) | None | `boolean` |
| **Perception** `kit.perception` | | [See detailed description](docs/perception-functionality.md) |
| `getScreenTree()` | None | `IScreenTree`: `{ packageName, nodes }` |
| `clickNode(nodeId)` | `number`, an `id` from the latest tree | `boolean` |
| **AI screen capture** `kit.optimizedScreenshotInteraction` | Small temporary image for an LLM. To save to the gallery, use `kit.globalAction.takeScreenshot()`. | [See detailed description](docs/screenshot-functionality.md) |
| `takeConfigurableScreenshot(options?)` (Android 11+) | `{ resolutionScale?, quality?, format? }` | `string`: a `file://` address in the app's cache, not in the gallery |
| `clickByScreenRatio(xRatio, yRatio)` | `number`, `number`, both from 0 to 1 | `boolean` |
| **Apps** `kit.app` | | [See detailed description](docs/apps-functionality.md) |
| `getInstalledApps()` | None | `IInstalledApp[]`: `{ name, packageName }` |
| `launch(packageName)` | `string` | `boolean` |
| `openIntent(options)` | `{ action, data?, type?, packageName?, extras? }` | `boolean` |
| **Device** `kit.device` | Levels are from 0 to 1 | [See detailed description](docs/device-functionality.md) |
| `getState()` | None | `IDeviceState`: `{ battery, charging, volume, brightness, screenOn, locked }` |
| `setVolume(level, stream?)` | `number`, `'media'` (default), `'ring'`, `'alarm'`, `'notification'` or `'call'` | `boolean` |
| `setBrightness(level)` | `number` | `boolean` |
| `setFlashlight(on)` | `boolean` | `boolean` |
| **Notifications** `kit.notification` | | [See detailed description](docs/notificationpermissionfunctionality.md) |
| `getAll()` | None | `INotificationInfo[]`: `{ key, packageName, title, text, postedAt, dismissible, actions }` |
| `dismiss(key)` | `string` | `boolean` |
| `performAction(key, actionIndex?, reply?)` | `string`, `number`, `string`. Without `actionIndex` it opens the notification. | `boolean` |
| **Media** `kit.media` | | [See detailed description](docs/media-functionality.md) |
| `getSessions()` | None | `IMediaSession[]`: `{ packageName, title, artist, album, playing }` |
| `play(packageName)` | `string` | `boolean` |
| `pause(packageName)` | `string` | `boolean` |
| `next(packageName)` | `string` | `boolean` |
| `previous(packageName)` | `string` | `boolean` |
| `stop(packageName)` | `string` | `boolean` |
| `performAction(packageName, action)` | `string`, `'play'`, `'pause'`, `'next'`, `'previous'` or `'stop'` | `boolean` |
| **Communication** `kit.communication` | | [See detailed description](docs/communication-functionality.md) |
| `searchContacts(query)` | `string`, part of a name or number | `IContact[]`: `{ id, name, phoneNumbers }` |
| **Files** `kit.file` | Paths look like `'Download/notes.txt'` | [See detailed description](docs/files-functionality.md) |
| `list(path?)` | `string`, the main folder when left out | `IFileInfo[]`: `{ name, path, isFolder, size, modifiedAt }` |
| `read(path)` | `string` | `string`: the text of a file of at most 1 MB |
| `write(path, text, append?)` | `string`, `string`, `boolean` (default `false`, which replaces the text) | `boolean` |
| `createFolder(path)` | `string` | `boolean` |
| `copy(path, target)` | `string`, `string` | `boolean` |
| `move(path, target)` | `string`, `string` | `boolean` |
| `delete(path)` | `string`, a file or an empty folder | `boolean` |
| `manage(operation, path, target?)` | `'createFolder'`, `'copy'`, `'move'` or `'delete'`, `string`, `string` | `boolean` |
| **Installation check** `kit` | | |
| `sayHello()` | None | `string`: `"Hello from AccessibilityKit!"` |

## Quick start

### Requirements

| | |
|---|---|
| Android | 7.0 (API 24) or newer. Methods marked Android 9+ need API 28, and Android 11+ need API 30. |
| React Native | 0.89 or newer, with the New Architecture |
| Expo Go | Not supported, because the package contains native code |

### 1. Install

Until 0.2.0 is on npm, build it from the source. In the package folder:

```bash
npm install
npm pack
```

In your app, install the file that `npm pack` created, then rebuild. Reloading JavaScript is not enough.

```bash
npm install ../path/to/react-native-accessibility-kit-<version>.tgz
npx react-native run-android
```

### 2. Create the kit and ask for access

Explain to the user why your app needs this access before you open the settings.

```ts
import { createAccessibilityKit } from 'react-native-accessibility-kit';

const kit = createAccessibilityKit();

async function prepare() {
  if (await kit.service.isConnected()) return true;
  if (!(await kit.service.isServiceEnabled())) {
    await kit.service.openAccessibilitySettings();
  }
  return false; // check again when the user comes back
}
```

On Android 13 and newer, the setting can be restricted for apps installed from outside a store. See [Learn about restricted settings](https://support.google.com/android/answer/12623953).

### 3. Find an item and click it

A label can be several levels deep, so search the children too.

```ts
import type { IScreenTreeNode } from 'react-native-accessibility-kit';

function findLabel(nodes: IScreenTreeNode[], label: string): IScreenTreeNode | null {
  for (const node of nodes) {
    if (node.text === label || node.contentDescription === label) return node;
    const inside = findLabel(node.children, label);
    if (inside) return inside;
  }
  return null;
}

async function clickByLabel(label: string) {
  const { nodes } = await kit.perception.getScreenTree();
  const item = findLabel(nodes, label);
  return item ? kit.perception.clickNode(item.id) : false;
}
```

For a complete `App.tsx`, see the [example app](docs/example-app.md).

## Errors

When something is wrong, the method throws an error with a `code` and a `message`.

| Code | Meaning |
|---|---|
| `SERVICE_NOT_CONNECTED` | The accessibility service is off or not connected yet |
| `PERMISSION_REQUIRED` | Notification access, Modify system settings, contacts or storage access is missing |
| `CONTACTS_ERROR` | The contact search failed, for example because the query was empty |
| `NOT_SUPPORTED` | The Android version is too old, or the phone has no flashlight |
| `NO_ACTIVE_WINDOW` | There is no readable screen right now. Wait a moment and retry. |
| `APP_NOT_FOUND` | The app is not installed or cannot be opened |
| `INVALID_PATH` | The path is outside the user's storage |
| Other `..._ERROR` codes | Android reported a problem. Read the `message`. |

If you see `'AccessibilityKit' could not be found`, rebuild the app with `npx react-native run-android`.

## Good to know

- **An `id` is only valid until the next `getScreenTree()`.** Read the tree again after every scroll or screen change.
- **Some things stay blocked:** secure lock screens, apps that forbid screenshots, and apps that hide their content.
- **The user sees a description of your service in Settings.** To change it, add this to your app's `android/app/src/main/res/values/strings.xml`:

  ```xml
  <string name="accessibility_service_description">Explain here what your app does with this access.</string>
  ```

### Reliable screen reading

> **The kit follows every window that opens or closes**, such as an app, the notification panel or a pop-up. `getScreenTree()` reads the window that is active now, also right after a fast app switch.

The accessibility service uses this setting:

```xml
android:accessibilityFlags="flagDefault|flagRetrieveInteractiveWindows"
```

Without [`flagRetrieveInteractiveWindows`](https://developer.android.com/reference/android/accessibilityservice/AccessibilityServiceInfo#FLAG_RETRIEVE_INTERACTIVE_WINDOWS), Android can lose track of the active window after another one closes, and `getScreenTree()` keeps failing with `NO_ACTIVE_WINDOW`.

The setting is already included, so you do not have to add it to your app. If your app has its own `accessibility_service_config.xml`, keep this flag in it.

### Privacy and Google Play

This package can read everything on the screen, including private messages. Tell your users what you read, why, and where you send it, and ask before you start.

Read these policies before you plan a Play Store release:

- [Use of the AccessibilityService API](https://support.google.com/googleplay/android-developer/answer/10964491). It requires a declaration and clear consent. Except for verified accessibility tools, it does not allow apps that use this API to plan and carry out actions on their own.
- [All files access](https://support.google.com/googleplay/android-developer/answer/10467955), if you use the Files module.

## Migrating from 0.1.0

0.2.0 replaces `kit.action` and `kit.capture` with one module per feature.

| 0.1.0 | 0.2.0 |
|---|---|
| `kit.isServiceEnabled()` | `kit.service.isServiceEnabled()` |
| `kit.openAccessibilitySettings()` | `kit.service.openAccessibilitySettings()` |
| `kit.action.click(x, y)` | `kit.cursor.tap(x, y)` |
| `kit.action.longPress(x, y)` | `kit.cursor.longPress(x, y)` |
| `kit.action.swipe(x1, y1, x2, y2, durationMs)` | `kit.cursor.gesture([{ points: [{ x: x1, y: y1 }, { x: x2, y: y2 }], durationMs }])`, or a scroll method. Pass `300` to keep the old default duration. |
| `kit.action.clickNode(id)` | `kit.perception.clickNode(id)` |
| `kit.action.type(text)` | `kit.keyboard.type(text)` |
| `kit.action.typeInto(id, text)` | Removed. Select the input first, for example with `kit.perception.clickNode(id)`, then call `kit.keyboard.type(text)`. |
| `kit.action.pressEnter()` | `kit.keyboard.pressEnter()` |
| `kit.action.globalAction('home')` | `kit.globalAction.home()` |
| `kit.perception.waitForChange()` | Removed. Call `getScreenTree()` again and check for the item you expect. |
| `kit.capture.takeScreenshot()` | `kit.optimizedScreenshotInteraction.takeConfigurableScreenshot({ resolutionScale: 1, format: 'png' })`. Without options, it saves a half-size WebP. |

## More documentation

- [Example app and more examples](docs/example-app.md)
- [Required access by feature](docs/needed-permissions.md)
- [How the package is built](docs/how-the-package-is-built.md), for anyone who wants to change it or build one like it
- [0.1.0 documentation](docs/v0.1.0/README.md)

## License

[MIT](LICENSE)
