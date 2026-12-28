# Cursor functionality

Use `kit.cursor` to tap a button, scroll a list, move a slider or zoom a map from React Native on Android. Seven methods cover common touches, `pressEnter()` acts on the selected input, and `gesture()` lets you describe custom movements for one or more fingers.

[Getting started](#getting-started) · [API reference](#api-reference) · [Coordinates](#coordinates) · [Basic interactions](#basic-interactions) · [Scrolling](#scrolling) · [Custom gestures](#custom-gestures) · [Multi-touch](#multi-touch) · [Drawing](#drawing) · [Combining gestures](#combining-gestures) · [TypeScript](#typescript) · [Error handling](#error-handling) · [Limitations](#limitations)

## Getting started

Follow the [quick start](../README.md#quick-start) to build the preview in a native Android app. Expo Go cannot load the native module.

Create the kit once and keep a reference to its cursor.

```ts
import { createAccessibilityKit } from 'react-native-accessibility-kit';

const kit = createAccessibilityKit();
const { cursor } = kit;
```

Explain what your app will do with accessibility access. When the user chooses to enable it, open Android Settings if needed.

```ts
async function prepareCursor() {
  if (!(await kit.service.isServiceEnabled())) {
    await kit.service.openAccessibilitySettings();
    return false;
  }
  return kit.service.isConnected();
}
```

Opening Settings only launches the settings screen. The user selects your app and enables its service. Check the connection again when they return. For a first test, let the user trigger this function with a scrollable list visible.

```ts
async function scrollOnce() {
  if (!(await kit.service.isConnected())) return false;
  return cursor.scrollDown();
}
```

The examples below share the initialization above. Run each example independently inside an async function. Replace the sample positions with coordinates from your own screen.

## API reference

Every method returns `Promise<boolean>`. For touch gestures, `true` means Android completed the movement. The app decides how to respond. For example, tapping empty space can return `true`.

| Method | What it does |
| --- | --- |
| `tap(x, y)` | Touch a pixel position for 50 ms |
| `doubleTap(x, y)` | Tap twice with a 100 ms gap |
| `longPress(x, y, durationMs?)` | Hold a position for a chosen duration or the device default plus 200 ms |
| `pressEnter()` | Request the selected input's editor action on Android 11 or newer |
| `scrollUp()` | Swipe down to reveal content above |
| `scrollDown()` | Swipe up to reveal content below |
| `scrollLeft()` | Swipe right to reveal content on the left |
| `scrollRight()` | Swipe left to reveal content on the right |
| `gesture(touches, useScreenRatio?)` | Schedule custom paths for one or more fingers |

## Coordinates

The origin is the top-left corner. X increases to the right and Y increases downward. On a 1080 × 2400 screen, the center is (540, 1200).

```text
(0, 0) ──────────────► x
   │  ┌─────────────┐
   │  │             │
   │  │      ●      │ (540, 1200)
   │  │             │
   ▼  └─────────────┘
   y             (1079, 2399)
```

Use screen pixels for positions measured on the full display. React Native layout measurements may use different units or be relative to a parent view.

Pass `true` as the second argument to `gesture()` to use fractions of the whole screen. Android receives each X multiplied by the screen width and each Y multiplied by the height. Keep points inside the edges because a ratio of 1 lands at the far boundary.

| Position | Ratio (x, y) | Pixels on 1080 × 2400 |
| --- | --- | --- |
| Near top-left | (0.1, 0.1) | (108, 240) |
| Top-center | (0.5, 0.1) | (540, 240) |
| Center | (0.5, 0.5) | (540, 1200) |
| Bottom-center | (0.5, 0.9) | (540, 2160) |
| Near bottom-right | (0.9, 0.9) | (972, 2160) |

## Basic interactions

### 1. Tap a button

```ts
const completed = await cursor.tap(500, 800);
if (!completed) console.warn('Tap interrupted or declined');
```

When you know a button's bounds in screen pixels, aim for its center.

```ts
const bounds = { left: 100, top: 400, right: 500, bottom: 600 };
await cursor.tap(
  (bounds.left + bounds.right) / 2,
  (bounds.top + bounds.bottom) / 2,
);
```

### 2. Double-tap an image

```ts
await cursor.doubleTap(540, 1200);
```

The first tap runs from 0 to 50 ms and the second from 150 to 200 ms. An image viewer may zoom in, while a text editor may select a word.

### 3. Long-press an item

```ts
await cursor.longPress(500, 800);
```

Cursor reads Android's configured touch-and-hold delay and adds 200 ms. To choose a specific duration, pass milliseconds as the third argument.

```ts
await cursor.longPress(500, 800, 2000); // Hold for two seconds
```

### 4. Press Enter

```ts
await cursor.pressEnter();
```

Focus the intended input first. Depending on the editor, this may trigger Search, Send or Enter. It uses the same native action as `kit.keyboard.pressEnter()` and requires Android 11 or newer.

## Scrolling

Choose the direction of the content you want to see. To read further down a page, move the finger upward. Each shortcut takes 300 ms.

### 5. Reveal content below

```ts
await cursor.scrollDown();
```

### 6. Reveal content above

```ts
await cursor.scrollUp();
```

### 7. Reveal content to the left

```ts
await cursor.scrollLeft();
```

### 8. Reveal content to the right

```ts
await cursor.scrollRight();
```

| Method | Finger movement | Start ratio | End ratio |
| --- | --- | --- | --- |
| `scrollDown()` | ↑ | (0.5, 0.7) | (0.5, 0.3) |
| `scrollUp()` | ↓ | (0.5, 0.3) | (0.5, 0.7) |
| `scrollLeft()` | → | (0.2, 0.5) | (0.8, 0.5) |
| `scrollRight()` | ← | (0.8, 0.5) | (0.2, 0.5) |

The view under the starting point receives the swipe. If a map or carousel intercepts it, choose a different starting point with `gesture()`.

## Custom gestures

### 9. Describe a finger path

```ts
await cursor.gesture([
  {
    points: [
      { x: 100, y: 200 },
      { x: 300, y: 400 },
      { x: 500, y: 600 },
    ],
    startMs: 0,
    durationMs: 500,
  },
]);
```

Each entry in `touches` represents one continuous contact. The first point places the finger. Each additional point extends the path with a straight line. Android lifts the finger at the end of the duration.

| Option | Default | Meaning |
| --- | --- | --- |
| `points` | Required | One point stays still. Multiple points describe movement. |
| `startMs` | `0` | Milliseconds from the start of the whole gesture |
| `durationMs` | `50` | Time for the entire path. Use `null` for the long-press duration. |
| `useScreenRatio` | `false` | Second argument to `gesture()`, applied to every touch |

### 10. Tap the center on any screen

```ts
await cursor.gesture([{ points: [{ x: 0.5, y: 0.5 }] }], true);
```

### 11. Long-press using ratios

```ts
await cursor.gesture([
  { points: [{ x: 0.5, y: 0.5 }], durationMs: null },
], true);
```

### 12. Swipe between exact pixel positions

```ts
await cursor.gesture([
  { points: [{ x: 500, y: 1500 }, { x: 500, y: 300 }], durationMs: 400 },
]);
```

### 13. Fast swipe

A short duration can trigger a fling in a long list.

```ts
await cursor.gesture([
  { points: [{ x: 0.5, y: 0.8 }, { x: 0.5, y: 0.2 }], durationMs: 100 },
], true);
```

### 14. Slow swipe

Cover the same distance in 1.5 seconds for a slower drag.

```ts
await cursor.gesture([
  { points: [{ x: 0.5, y: 0.8 }, { x: 0.5, y: 0.2 }], durationMs: 1500 },
], true);
```

### 15. Partial scroll

Move the finger by 10% of screen height. The app controls how far the content travels.

```ts
await cursor.gesture([
  { points: [{ x: 0.5, y: 0.6 }, { x: 0.5, y: 0.5 }], durationMs: 400 },
], true);
```

### 16. Scroll a sidebar

Start inside the left panel. For a right panel, change both X values to 0.8.

```ts
await cursor.gesture([
  { points: [{ x: 0.2, y: 0.8 }, { x: 0.2, y: 0.3 }], durationMs: 500 },
], true);
```

### 17. Diagonal swipe

Pan a canvas from the lower left toward the upper right.

```ts
await cursor.gesture([
  { points: [{ x: 0.2, y: 0.8 }, { x: 0.8, y: 0.2 }], durationMs: 500 },
], true);
```

### 18. Pull to refresh

Start at the top of a list that supports refreshing, then pull downward.

```ts
await cursor.gesture([
  { points: [{ x: 0.5, y: 0.25 }, { x: 0.5, y: 0.8 }], durationMs: 700 },
], true);
```

### 19. Drag an item

Use this for objects that move immediately on contact. A separately timed stationary hold before dragging is unsupported.

```ts
await cursor.gesture([
  { points: [{ x: 200, y: 500 }, { x: 800, y: 1500 }], durationMs: 1500 },
]);
```

### 20. Adjust a slider

Start on the thumb and keep Y constant while moving right.

```ts
await cursor.gesture([
  { points: [{ x: 200, y: 800 }, { x: 850, y: 800 }], durationMs: 800 },
]);
```

### 21. Triple tap

Schedule three 50 ms contacts at the same point. Recognition depends on the app.

```ts
await cursor.gesture([0, 150, 300].map(startMs => ({
  points: [{ x: 500, y: 800 }],
  startMs,
})));
```

### 22. Schedule taps at different positions

Use fixed timing only when the targets stay predictable. The third contact begins one second after the gesture starts.

```ts
await cursor.gesture([
  { points: [{ x: 200, y: 400 }], startMs: 0 },
  { points: [{ x: 500, y: 800 }], startMs: 500 },
  { points: [{ x: 800, y: 1200 }], startMs: 1000 },
]);
```

### 23. Delay a tap

Wait two seconds before touching the screen.

```ts
await cursor.gesture([{ points: [{ x: 500, y: 800 }], startMs: 2000 }]);
```

## Multi-touch

### 24. Two-finger tap

Overlapping contacts act as separate fingers. Both start at 0 ms by default.

```ts
await cursor.gesture([
  { points: [{ x: 300, y: 800 }], durationMs: 100 },
  { points: [{ x: 700, y: 800 }], durationMs: 100 },
]);
```

### 25. Two-finger swipe

Keep the fingers parallel as they move upward.

```ts
await cursor.gesture([
  { points: [{ x: 0.35, y: 0.8 }, { x: 0.35, y: 0.2 }], durationMs: 500 },
  { points: [{ x: 0.65, y: 0.8 }, { x: 0.65, y: 0.2 }], durationMs: 500 },
], true);
```

### 26. Zoom in

Spread two fingers apart around the center of a photo or map.

```ts
await cursor.gesture([
  { points: [{ x: 0.45, y: 0.5 }, { x: 0.15, y: 0.5 }], durationMs: 600 },
  { points: [{ x: 0.55, y: 0.5 }, { x: 0.85, y: 0.5 }], durationMs: 600 },
], true);
```

### 27. Zoom out

Reverse the paths so the fingers move toward each other.

```ts
await cursor.gesture([
  { points: [{ x: 0.15, y: 0.5 }, { x: 0.45, y: 0.5 }], durationMs: 600 },
  { points: [{ x: 0.85, y: 0.5 }, { x: 0.55, y: 0.5 }], durationMs: 600 },
], true);
```

### 28. Three-finger swipe

Generate one path for each horizontal position.

```ts
await cursor.gesture([0.25, 0.5, 0.75].map(x => ({
  points: [{ x, y: 0.8 }, { x, y: 0.2 }],
  durationMs: 600,
})), true);
```

## Drawing

### 29. Draw a square

Return to the first point to close the shape.

```ts
const points = [
  { x: 200, y: 400 },
  { x: 800, y: 400 },
  { x: 800, y: 1000 },
  { x: 200, y: 1000 },
  { x: 200, y: 400 },
];
await cursor.gesture([{ points, durationMs: 2000 }]);
```

### 30. Draw a triangle

The finger stays down through all three sides.

```ts
const points = [
  { x: 500, y: 300 },
  { x: 800, y: 900 },
  { x: 200, y: 900 },
  { x: 500, y: 300 },
];
await cursor.gesture([{ points, durationMs: 1500 }]);
```

### 31. Draw a circle

Approximate a curve with 100 short line segments. The final point closes the circle.

```ts
const points = Array.from({ length: 101 }, (_, index) => {
  const angle = index / 100 * Math.PI * 2;
  return {
    x: 540 + 300 * Math.cos(angle),
    y: 1000 + 300 * Math.sin(angle),
  };
});
await cursor.gesture([{ points, durationMs: 2500 }]);
```

### 32. Draw a zigzag

Alternate between left and right while increasing Y.

```ts
const points = [
  { x: 100, y: 500 },
  { x: 900, y: 700 },
  { x: 100, y: 900 },
  { x: 900, y: 1100 },
  { x: 100, y: 1300 },
];
await cursor.gesture([{ points, durationMs: 2000 }]);
```

### 33. Rotate with two fingers

Trace opposite arcs for a clockwise quarter-turn in an app that supports rotation.

```ts
function arc(offset: number) {
  return Array.from({ length: 41 }, (_, index) => {
    const angle = offset + index / 40 * Math.PI / 2;
    return {
      x: 540 + 250 * Math.cos(angle),
      y: 1000 + 250 * Math.sin(angle),
    };
  });
}

await cursor.gesture([
  { points: arc(0), durationMs: 1000 },
  { points: arc(Math.PI), durationMs: 1000 },
]);
```

### 34. Hold one finger while moving another

The first finger stays down for two seconds. The second moves from 500 to 1500 ms.

```ts
await cursor.gesture([
  { points: [{ x: 300, y: 800 }], durationMs: 2000 },
  {
    points: [{ x: 600, y: 800 }, { x: 900, y: 1200 }],
    startMs: 500,
    durationMs: 1000,
  },
]);
```

## Combining gestures

The functions in this section are helpers you can add to your app. They use the nine public methods listed above.

### 35. Run actions in order

Await each gesture. A new dispatch can interrupt a running gesture, so use a single multi-touch gesture when fingers should move together.

```ts
async function scrollThenTap() {
  if (!(await cursor.scrollDown())) return false;
  return cursor.tap(500, 800);
}
```

Only use fixed coordinates if you know where the target will be after scrolling. Momentum may continue after the finger lifts.

### 36. Add a pause

```ts
const sleep = (ms: number) =>
  new Promise<void>(resolve => setTimeout(resolve, ms));

if (await cursor.tap(500, 800)) {
  await sleep(1000);
  await cursor.scrollDown();
}
```

A delay gives an animation time to run. If the next action depends on a particular screen, verify that screen before continuing.

### 37. Repeat a scroll

Reuse the sleep helper from example 36. Stop if Android cancels or declines a swipe.

```ts
async function scrollMultipleTimes(count: number) {
  for (let i = 0; i < count; i++) {
    if (!(await cursor.scrollDown())) return false;
    if (i + 1 < count) await sleep(500);
  }
  return true;
}

await scrollMultipleTimes(5);
```

A swipe can complete at the bottom of a list. Set a limit when repeating gestures.

### 38. Build a reusable swipe helper

Import `IPoint` at the top of your file as shown in [TypeScript](#typescript).

```ts
function swipe(from: IPoint, to: IPoint, durationMs = 300, useScreenRatio = false) {
  return cursor.gesture([{ points: [from, to], durationMs }], useScreenRatio);
}

await swipe({ x: 500, y: 1500 }, { x: 500, y: 300 });
await swipe({ x: 0.2, y: 0.8 }, { x: 0.8, y: 0.2 }, 600, true);
```

### 39. Build a ratio-based tap helper

```ts
function tapByRatio(x: number, y: number) {
  return cursor.gesture([{ points: [{ x, y }] }], true);
}

await tapByRatio(0.5, 0.5);
```

### 40. Tap a target detected in a resized screenshot

Divide the detected position by the screenshot dimensions. This assumes the image covers the entire display with unchanged orientation and no cropping or padding.

```ts
function tapFromScreenshot(x: number, y: number, width: number, height: number) {
  return cursor.gesture([{ points: [{ x: x / width, y: y / height }] }], true);
}

await tapFromScreenshot(250, 600, 540, 1200);
```

On a 1080 × 2400 display, this taps (500, 1200). Check that the target is still visible before tapping.

## TypeScript

Import the public types at module scope.

```ts
import type { ICursor, ITouch, IPoint } from 'react-native-accessibility-kit';
```

Use `IPoint` for a coordinate, `ITouch` for one contact and `ICursor` for a helper that accepts a cursor instance.

```ts
function tapTogether(target: ICursor, first: IPoint, second: IPoint) {
  const touches: ITouch[] = [
    { points: [first], durationMs: 100 },
    { points: [second], durationMs: 100 },
  ];
  return target.gesture(touches);
}

await tapTogether(cursor, { x: 300, y: 800 }, { x: 700, y: 800 });
```

See the [full interface definitions](../src/types.ts) for all signatures.

## Error handling

Handle both a resolved `false` and a rejected Promise.

```ts
try {
  const completed = await cursor.tap(500, 800);
  if (!completed) console.warn('Android declined or cancelled the tap');
} catch (error) {
  const code = (error as { code?: string })?.code;
  if (code === 'SERVICE_NOT_CONNECTED') {
    console.warn('Check the accessibility service connection');
  } else {
    console.error('Cursor action failed', error);
  }
}
```

| Symptom | What to check |
| --- | --- |
| Service enabled but disconnected | Check `kit.service.isConnected()` after returning from Settings. |
| Gesture returns `false` | Check for overlapping gestures or a user touching the screen. Let the user take control. |
| Gesture returns `true` but nothing changes | Check the target, coordinate units, orientation and current screen. |
| Enter returns `false` | Check that the intended input has focus and supports the requested action. |
| Enter rejects with `NOT_SUPPORTED` | The device needs Android 11 or newer. |

## Limitations

- Supply at least one touch and at least one point per touch. Use finite, in-bounds coordinates, nonnegative integer start times and positive integer durations in milliseconds. Custom touches also accept `null` for the default long press.
- Android limits the number of strokes and total gesture duration. Split long sequences between independent contacts.
- Timing applies to each complete path. Cursor has no per-point delays, pressure control or separate finger-down and finger-up methods.
- Cursor has no explicit pause, resume or cancellation method. Give users a way to stop your app from scheduling further actions.
- Check the result in the receiving app before repeating an action that could have side effects.

[Back to the package README](../README.md)
