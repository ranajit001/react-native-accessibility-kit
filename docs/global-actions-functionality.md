# Global actions

Call any shortcut on `kit.globalAction` once the accessibility service is connected. Each returns a `Promise<boolean>`. Android can return `false` when an action is unavailable.

| Shortcut | Action |
|---|---|
| `kit.globalAction.back()` | Go back or dismiss the keyboard |
| `kit.globalAction.home()` | Go to the home screen |
| `kit.globalAction.recents()` | Show recent apps |
| `kit.globalAction.notifications()` | Open the notification shade |
| `kit.globalAction.quickSettings()` | Open Quick Settings |
| `kit.globalAction.powerDialog()` | Show the power menu |
| `kit.globalAction.toggleSplitScreen()` | Toggle split screen where supported |
| `kit.globalAction.lockScreen()` | Lock the screen. Needs Android 9 or newer. |
| `kit.globalAction.takeScreenshot()` | Take a normal screenshot, which Android saves to the gallery. Returns a boolean. Needs Android 9 or newer. |

```ts
import { createAccessibilityKit } from 'react-native-accessibility-kit';

const { globalAction } = createAccessibilityKit();
async function goHome() {
  return globalAction.home();
}
```

To get the address of a small image for an LLM, use [AI screen capture](screenshot-functionality.md). To read the notifications themselves, see [Notifications](notificationpermissionfunctionality.md). Opening the shade alone requires only the connected accessibility service.
