# AI screen capture

Use `kit.optimizedScreenshotInteraction` when the item you need is not in the [screen tree](perception-functionality.md), as in games and maps. Take a small picture, let a model find the target, then tap its relative position.

**Do you want a normal screenshot in the gallery?** Use [`kit.globalAction.takeScreenshot()`](global-actions-functionality.md) instead.

| | `kit.globalAction.takeScreenshot()` | `takeConfigurableScreenshot()` |
|---|---|---|
| For | The user | An LLM or your code |
| Saved in | The gallery | The app's cache, which Android can clear |
| Size | Full screen | Half the width and height by default |
| You get | `true` or `false` | The `file://` address |
| Needs | Android 9 or newer | Android 11 or newer |

**Setup:** the user must enable your app in Android Accessibility settings. No extra manifest entry is needed.

| Method | Input | Output |
|---|---|---|
| [`takeConfigurableScreenshot(options?)`](#takeconfigurablescreenshot) | `ScreenshotOptions` | `Promise<string>`: a `file://` address |
| [`clickByScreenRatio(xRatio, yRatio)`](#clickbyscreenratio) | Two numbers from 0 to 1 | `Promise<boolean>` |

## takeConfigurableScreenshot

`takeConfigurableScreenshot(options?: ScreenshotOptions): Promise<string>`

Saves a picture in the app's cache folder and returns its address. Needs Android 11 (API 30) or newer.

| Option | Values | Default |
|---|---|---|
| `resolutionScale` | Greater than 0, at most 1 | `0.5`, which turns a 1080 × 2400 screen into a 540 × 1200 image |
| `quality` | Whole number from 0 to 100. PNG ignores it. | `70` |
| `format` | `'webp'` (lossy), `'jpeg'` or `'png'` | `'webp'` |

```ts
const uri = await kit.optimizedScreenshotInteraction.takeConfigurableScreenshot({
  resolutionScale: 0.5,
  quality: 70,
  format: 'webp',
});
```

- A picture may include notifications and other apps. Ask the user before you share it.
- A remote model cannot read a local address. Send the contents of the file, in a format the model supports.
- Android may refuse pictures that are taken too quickly, and protected content.
- Delete the files when you are done with them.

## clickByScreenRatio

`clickByScreenRatio(xRatio: number, yRatio: number): Promise<boolean>`

Taps a position given as fractions of the full screen. The top left is (0, 0) and the bottom right is (1, 1). Because these are fractions, the size of the picture does not matter.

```ts
// Halfway across, three quarters down.
await kit.optimizedScreenshotInteraction.clickByScreenRatio(0.5, 0.75);

// The model gave pixels on a 540 × 1200 picture.
await kit.optimizedScreenshotInteraction.clickByScreenRatio(270 / 540, 900 / 1200);
```

Both examples tap (540, 1800) on a 1080 × 2400 screen.

- Divide by the size of the image the model measured. Undo any cropping or padding first.
- Take a new picture if the screen rotates or the layout changes.
- `true` means that Android finished the tap, not that the app reacted to it.

## Errors

| Error | Meaning |
|---|---|
| `RangeError` or `TypeError`, without a `code` | An option or a ratio is not valid |
| `SERVICE_NOT_CONNECTED` | The accessibility service is off or not connected yet |
| `NOT_SUPPORTED` | Screenshots need Android 11 or newer |
| `SCREENSHOT_ERROR` | Android refused, for example because the last picture was too recent |
| `TAP_ERROR` | Android reported a problem with the tap |

[Public types](../src/types.ts) · [Back to README](../README.md)
