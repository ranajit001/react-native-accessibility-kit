# Keyboard functionality

Use `kit.keyboard` to replace the contents of the currently focused text field or trigger its editor action. The field with the text cursor receives the action.

**No extra Android permissions are required.** Both methods use the package's accessibility service. Users keep their existing keyboard. There is no keyboard-specific manifest entry or runtime permission prompt.

| Method | What it does | Android version |
| --- | --- | --- |
| `kit.keyboard.type(text)` | Replaces all text in the focused editable field | Android 7+ in this package |
| `kit.keyboard.pressEnter()` | Requests the editor action configured by the receiving app | Android 11+ (API 30) |

## Setup and focus

Create the kit once. The examples share this initialization. Run calls containing `await` inside an async function.

```ts
import { createAccessibilityKit } from 'react-native-accessibility-kit';

const kit = createAccessibilityKit();
const { keyboard } = kit;
```

If the user chooses to enable accessibility, open Settings when needed. Check the connection again after the user returns.

```ts
async function prepareKeyboard() {
  if (!(await kit.service.isServiceEnabled())) {
    await kit.service.openAccessibilitySettings();
    return false;
  }
  return kit.service.isConnected();
}
```

Ask the user to select the intended field or tap it using [Cursor](cursor-functionality.md). For example, if the search box is at screen pixel (540, 240), use `await kit.cursor.tap(540, 240)`. A completed tap only confirms that Android finished the gesture. Check that the intended field has focus before replacing text.

## type

`type(text: string): Promise<boolean>`

Pass the entire value you want the field to contain. Calling this method twice replaces the first value with the second. Existing text outside a highlighted selection can also be replaced.

```ts
const changed = await keyboard.type('Kotlin tutorial');
if (!changed) {
  console.warn('Select an editable field that supports text replacement.');
}
```

### Clear the field

```ts
await keyboard.type('');
```

### Insert multiple lines

For a field that accepts multiple lines, include newline characters in the string. This avoids triggering a Send or Search action just to add a line break.

```ts
await keyboard.type('Shopping list\nMilk\nBread');
```

The receiving app can enforce length limits, filter characters or decline text replacement. The module has no append, selection or individual keypress API.

## pressEnter

`pressEnter(): Promise<boolean>`

The receiving app determines what Enter means. A search field might run a search, a form might advance to the next field, and a chat composer might send a message. Confirm the intended action before calling this method.

```ts
const handled = await keyboard.pressEnter();
```

`kit.cursor.pressEnter()` calls the same native method. Use either entry point once per action.

### Search from a focused search box

Use this helper on Android 11 or newer after confirming that the target is a search field. Stop if text replacement fails.

```ts
async function searchFromFocusedField(query: string): Promise<boolean> {
  if (!query.trim()) return false;
  if (!(await keyboard.type(query))) return false;
  return keyboard.pressEnter();
}
```

Each call looks up the focused input again. If the app changes focus after text entry, pause and verify the destination before pressing Enter. A successful editor action does not guarantee that results have loaded.

## Troubleshooting

| Result | Meaning and next step |
| --- | --- |
| `true` | The field reported that it handled the requested action. Verify the resulting UI if the next step depends on it. |
| `false` | No input had focus, the focused element was not editable, or it declined the action. Check the field before retrying. |
| `SERVICE_NOT_CONNECTED` | Check the accessibility service connection. |
| `NOT_SUPPORTED` | Enter requires Android 11 or newer. On older devices, let the user submit the field. |
| `TYPE_ERROR` or `PRESS_ENTER_ERROR` | A native exception occurred. Inspect the error without logging the user's text. |

Handle both a resolved `false` and a rejected Promise.

```ts
async function submitSelectedField() {
  try {
    const handled = await keyboard.pressEnter();
    return handled ? 'Action handled' : 'Check the selected field';
  } catch (error) {
    const code = (error as { code?: string })?.code;
    if (code === 'NOT_SUPPORTED') return 'Use the on-screen keyboard to submit';
    if (code === 'SERVICE_NOT_CONNECTED') return 'Reconnect the accessibility service';
    throw error;
  }
}
```

## How it works

The [TypeScript wrapper](../src/module/Keyboard.ts) forwards both methods to the [native bridge](../android/src/main/java/com/accessibilitykit/AccessibilityKitModule.kt). The shared Kotlin helper `performInputAction()` asks Android for the field with input focus, checks `isEditable` and calls `performAction()` on that field.

```text
type(text) → ACTION_SET_TEXT with the replacement text
                           ↘
                       performInputAction() → findFocus(FOCUS_INPUT)
                           ↗                           ↓
pressEnter() → ACTION_IME_ENTER                 Check isEditable
                                                       ↓
                                               performAction()
                                                       ↓
                                                 true or false
```

[Public types](../src/types.ts) · [Package README](../README.md)
