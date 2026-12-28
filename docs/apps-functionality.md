# Apps functionality

Use `kit.app` to discover launcher apps, open an app by its package name or ask Android to perform a specific action.

| What you want to do | TypeScript method | Result |
| --- | --- | --- |
| Build an app picker | [getInstalledApps()](#1-getinstalledapps) | `Promise<IInstalledApp[]>` |
| Open the app the user picked | [launch()](#2-launch) | `Promise<boolean>` |
| Open a link, show settings or share text | [openIntent()](#3-openintent) | `Promise<boolean>` |

## How the methods work

```text
                    Apps.kt
                       │
       ┌───────────────┼───────────────┐
       │               │               │
getInstalledApps()  launch()      openIntent()
       │               │               │
 PackageManager  PackageManager   Create Intent
       │               │               │
 Find launcher    Find launch      Set action
 applications       Intent        data, type
       │               │          and package
 Remove duplicates     │               │
       │               │           putExtras()
 Extract names         │               │
       │               └───────┬───────┘
       │                       │
       │                  startActivity()
   toJsArray()                 │
       │                   Android OS
       ▼                       ▼
 Application list         true / Error
```

## TypeScript setup

Create the kit once. Use the singular property `kit.app`, or destructure `app` as below.

```ts
import { createAccessibilityKit } from 'react-native-accessibility-kit';
import type { IInstalledApp, IIntentOptions } from 'react-native-accessibility-kit';

const kit = createAccessibilityKit();
const { app } = kit;
```

All three methods require a connected accessibility service in this package. When the user chooses to enable access, use this helper to check readiness.

```ts
async function prepareApps(): Promise<boolean> {
  if (!(await kit.service.isServiceEnabled())) {
    await kit.service.openAccessibilitySettings();
    return false;
  }
  return kit.service.isConnected();
}
```

Opening Settings returns before the user makes a choice. Check the connection again when they return. The examples below use the shared imports and `app` above. Run each example separately inside an async function once the service is connected.

## 1. getInstalledApps()

**Signature** `getInstalledApps(): Promise<IInstalledApp[]>`

Call this method without arguments to get the launcher apps visible to your app. The list contains one entry per package, in the order Android returns them. Background-only packages and apps without a visible launcher entry may be absent.

```ts
const apps: IInstalledApp[] = await app.getInstalledApps();

for (const item of apps) {
  console.log(item.name, item.packageName);
}
```

Example result on a device with Chrome and WhatsApp installed

```json
[
  { "name": "Chrome", "packageName": "com.android.chrome" },
  { "name": "WhatsApp", "packageName": "com.whatsapp" }
]
```

Show `name` in your UI and keep `packageName` as the list key and launch argument. Different apps can share a display name.

### Sort by name

```ts
const sorted = [...apps].sort((a, b) => a.name.localeCompare(b.name));
```

### Filter an app picker

```ts
async function searchApps(query: string): Promise<IInstalledApp[]> {
  const apps = await app.getInstalledApps();
  const term = query.trim().toLowerCase();
  return apps.filter(item => item.name.toLowerCase().includes(term));
}

const matches = await searchApps('whats');
```

For live search, fetch the list once when the picker opens and filter the cached array as the user types.

## 2. launch()

**Signature** `launch(packageName: string): Promise<boolean>`

Pass the package identifier when you want to open an app at its normal entry point. Android may bring an existing task back to the foreground.

```ts
await app.launch('com.whatsapp');
```

### Open the selected app

Pass the selected row from `getInstalledApps()` to your press handler. This also works when the app's display name is translated.

```ts
async function onAppPress(selected: IInstalledApp) {
  return app.launch(selected.packageName);
}
```

The current implementation resolves to `true` when the launch request returns normally. If Android cannot find a launch entry point, the Promise rejects with `APP_NOT_FOUND`. Verify that the intended screen is visible before interacting with it.

## 3. openIntent()

**Signature** `openIntent(options: IIntentOptions): Promise<boolean>`

An Android Intent describes an action and the information needed to perform it. For example, `launch('com.android.chrome')` opens Chrome. To open a specific website, pass a view action and a URL to `openIntent()`.

```ts
const request: IIntentOptions = {
  action: 'android.intent.action.VIEW',
  data: 'https://example.com',
};

await app.openIntent(request);
```

Android looks for an app that supports the request. It can use a default handler or ask the user to choose. To restrict the request to Chrome, add `packageName: 'com.android.chrome'` to the object.

| Option | Type | How to use it |
| --- | --- | --- |
| `action` | `string` | Required. Choose an action the receiving app supports, such as VIEW or SEND. |
| `data` | `string` | URI of the resource, such as a website or phone number. |
| `type` | `string` | MIME type of the content, such as `text/plain`. |
| `packageName` | `string` | Limit the request to one app. It must support the action and data. |
| `extras` | `Record<string, string \| number \| boolean>` | Additional values under keys the receiving app understands. |

Only `action` is required by TypeScript. Omit unused fields. The wrapper passes them to Kotlin as `null`. Individual Android actions may require specific combinations of fields.

### Open Wi-Fi settings with just an action

```ts
await app.openIntent({ action: 'android.settings.WIFI_SETTINGS' });
```

### Open the dialer with a number

```ts
await app.openIntent({
  action: 'android.intent.action.DIAL',
  data: 'tel:1234567890',
});
```

The user reviews the number and decides whether to call.

### Search for a place in a maps app

```ts
const place = 'Kolkata, India';
await app.openIntent({
  action: 'android.intent.action.VIEW',
  data: `geo:0,0?q=${encodeURIComponent(place)}`,
});
```

### Share text through WhatsApp

```ts
await app.openIntent({
  action: 'android.intent.action.SEND',
  type: 'text/plain',
  packageName: 'com.whatsapp',
  extras: {
    'android.intent.extra.TEXT': 'Hello from Miko!',
  },
});
```

Here, `SEND` requests sharing, `text/plain` describes the content and the extra supplies the message. WhatsApp handles recipient selection and sending. Omit `packageName` to allow other compatible apps.

Extras accept strings, booleans and numbers. Kotlin sends whole numbers that fit a signed 32-bit integer as `Int` and other numbers as `Double`. Arrays, nested objects and null values inside `extras` are unsupported.

### Open the settings page for a specific app

```ts
await app.openIntent({
  action: 'android.settings.APPLICATION_DETAILS_SETTINGS',
  data: 'package:com.whatsapp',
});
```

Here WhatsApp is the subject of the settings page, so its identifier belongs in `data`. Setting `packageName` would ask WhatsApp itself to handle the settings request.

## Error handling

Both `launch()` and `openIntent()` resolve to `true` when the native launch request returns normally. The destination may still be loading or waiting for user input. Catch rejected Promises for failures.

```ts
try {
  await app.launch('com.whatsapp');
} catch (error) {
  const code = (error as { code?: string })?.code;
  if (code === 'APP_NOT_FOUND') {
    console.warn('WhatsApp is unavailable. Choose another app.');
  } else {
    console.error('Could not open WhatsApp', error);
  }
}
```

| Error code | What to check |
| --- | --- |
| `SERVICE_NOT_CONNECTED` | Check the accessibility service connection before retrying. |
| `GET_APPS_ERROR` | Inspect the native error from the launcher query. |
| `APP_NOT_FOUND` | Check the package identifier and whether the app has a visible launch entry. |
| `LAUNCH_ERROR` | Inspect the error message for the reason Android could not start the app. |
| `OPEN_INTENT_ERROR` | Check the action, URI, MIME type, extras and availability of a matching app. |

[Public types](../src/types.ts) · [TypeScript wrapper](../src/module/Apps.ts) · [Back to README](../README.md)
