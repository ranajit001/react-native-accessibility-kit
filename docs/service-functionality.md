# Accessibility service

Use `kit.service` to check accessibility access and open Android Settings. All three methods work even when the service is off.

## Android setup

**No extra XML is needed for this service.** The library's [AndroidManifest.xml](../android/src/main/AndroidManifest.xml) registers `KitAccessibilityService` and references the included [accessibility configuration](../android/src/main/res/xml/accessibility_service_config.xml). Android merges the declaration into your app during the build.

The user must enable your app in **Settings → Accessibility**. Explain what the app will read and control before opening Settings. Some other features require [additional permissions](needed-permissions.md).

## Methods

| TypeScript call | When it returns `true` |
| --- | --- |
| `await kit.service.isServiceEnabled()` | The user has enabled the service in Settings. |
| `await kit.service.openAccessibilitySettings()` | Android accepted the request to open Settings. The user still decides whether to enable access. |
| `await kit.service.isConnected()` | Android has connected the service and the kit can use it now. |

## Example

```ts
import { createAccessibilityKit } from 'react-native-accessibility-kit';

const { service } = createAccessibilityKit();

// Call from an Enable accessibility button.
async function openSetup() {
  if (!(await service.isServiceEnabled())) {
    await service.openAccessibilitySettings();
  }
}

// Call when the user returns to your app.
async function getServiceStatus() {
  if (await service.isConnected()) return 'Ready';
  if (await service.isServiceEnabled()) return 'Enabled, currently disconnected';
  return 'Off';
}
```

If access is enabled but disconnected, check `isConnected()` again before the next action. Avoid reopening Settings automatically.
