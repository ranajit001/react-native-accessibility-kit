# react-native-accessibility-kit 0.1.0

> **Old release** · [0.1.0 source](https://github.com/ranajit001/react-native-accessibility-kit/tree/v0.1.0) · [Current documentation](../../README.md) · [Migration guide](../../README.md#migrating-from-010)
>
> These examples use the original `kit.action` and `kit.capture` APIs. The installation command below pins this release.

Read the screen and control other Android apps from React Native: tap, type, swipe, press Home or Back, and take screenshots.

> **Android only for now.** iOS is not supported.

It uses Android's official [`AccessibilityService`](https://developer.android.com/guide/topics/ui/accessibility/service). The user has to turn it on in the phone's settings.

```ts
const tree = await kit.perception.getScreenTree(); // look at the screen
await kit.action.clickNode(12);                    // press item 12
await kit.perception.waitForChange();              // wait for the next screen
```

**This README has two parts:**

- [Part 1: Use the package](#part-1-use-the-package), for app developers
- [Part 2: How the package is built](#part-2-how-the-package-is-built), for anyone who wants to understand it, change it, or build one like it

---

# Part 1: Use the package

## Requirements

| | |
|---|---|
| Platform | Android only for now. On iOS, importing the package throws an error. |
| Android | 7.0 (API 24) or newer. `takeScreenshot` and `pressEnter` need Android 11 (API 30). |
| React Native | Tested with 0.89.1, on Android 12 and 16. It is a TurboModule, so it needs the New Architecture. |
| Expo Go | Not supported, because the package contains native code. |

## Quick start

**1. Install it and rebuild the app.** Reloading JavaScript is not enough, because the package contains Kotlin.

```bash
npm install react-native-accessibility-kit@0.1.0 --save-exact
npx react-native run-android
```

You do not need to edit your `AndroidManifest.xml`. The service is added to your app automatically.

**2. Create the kit.**

```ts
import { createAccessibilityKit } from 'react-native-accessibility-kit';

const kit = createAccessibilityKit();
```

**3. Ask the user to turn the service on.** An app cannot do this by itself.

```ts
if (!(await kit.isServiceEnabled())) {
  // Explain first why your app needs this, then:
  await kit.openAccessibilitySettings();
}
```

The user picks your app in the list and turns it on. Check `isServiceEnabled()` again when they come back.

> On Android 13 and newer, an app installed from outside a store may show the setting as restricted. See [Learn about restricted settings](https://support.google.com/android/answer/12623953).

**4. Control the phone.** This example types into the first text box on the screen and presses Enter:

```ts
import type { IScreenTreeNode } from 'react-native-accessibility-kit';

/** Finds the first item that passes the test, anywhere in the tree. */
function findNode(
  nodes: IScreenTreeNode[],
  test: (node: IScreenTreeNode) => boolean,
): IScreenTreeNode | null {
  for (const node of nodes) {
    if (test(node)) return node;
    const inside = findNode(node.children, test);
    if (inside) return inside;
  }
  return null;
}

async function search(text: string) {
  const tree = await kit.perception.getScreenTree();
  const box = findNode(tree.nodes, node => node.editable);
  if (!box) return false;

  await kit.action.typeInto(box.id, text);
  await kit.action.pressEnter();
  return kit.perception.waitForChange();
}
```

## The main idea: look, act, wait, look again

1. **Look:** `getScreenTree()` gives every item on the screen an `id`.
2. **Act:** use that `id` with `clickNode` or `typeInto`.
3. **Wait:** `waitForChange()` finishes when the new screen has settled.
4. **Look again:** the screen has changed, so read it again and use the new ids.

## All methods at a glance

Every method returns a `Promise`. Click a name for the full explanation.

| Method | What it does | Use it for | Example |
|---|---|---|---|
| **Setup** | | | |
| [`sayHello`](#sayhello) | Gets a greeting from Kotlin | Checking the installation | `kit.sayHello()` |
| [`isServiceEnabled`](#isserviceenabled) | Is the service on? | App start | `kit.isServiceEnabled()` |
| [`openAccessibilitySettings`](#openaccessibilitysettings) | Opens the settings screen | Asking the user to turn it on | `kit.openAccessibilitySettings()` |
| **See: `kit.perception`** | | | |
| [`getScreenTree`](#getscreentree) | Lists the items on screen | Finding buttons and inputs | `getScreenTree()` |
| [`waitForChange`](#waitforchange) | Waits for the new screen | After every action | `waitForChange(5000)` |
| **Act on an item: `kit.action`** | | | |
| [`clickNode`](#clicknode) | Presses an item | Buttons, menus, switches | `clickNode(12)` |
| [`typeInto`](#typeinto) | Writes in an input | Forms, search, messages | `typeInto(12, 'Hi')` |
| **Act on a position: `kit.action`** | | | |
| [`click`](#click) | Taps a point | Games, maps | `click(540, 1200)` |
| [`longPress`](#longpress) | Presses and holds a point | Extra menus | `longPress(540, 1200)` |
| [`swipe`](#swipe) | Drags in a straight line | Scrolling, changing page | `swipe(540, 1600, 540, 600)` |
| **Keyboard and system: `kit.action`** | | | |
| [`type`](#type) | Writes where the cursor is | An input that is already selected | `type('Hi')` |
| [`pressEnter`](#pressenter) | Presses Enter or Search | Submitting (Android 11+) | `pressEnter()` |
| [`globalAction`](#globalaction) | Presses a system button | Home, Back, notifications | `globalAction('home')` |
| **Picture: `kit.capture`** | | | |
| [`takeScreenshot`](#takescreenshot) | Saves a picture of the screen | Screens without items (Android 11+) | `takeScreenshot()` |

## Every method explained

The examples use `kit` and the `findNode` helper from the [Quick start](#quick-start). Except for the three setup methods, every method needs the service to be on.

### Setup

#### `sayHello`

`sayHello(): Promise<string>`

Returns a short text from Kotlin. It needs no permission, so it is the quickest way to check that the package is installed correctly.

```ts
console.log(await kit.sayHello()); // "Hello from AccessibilityKit!"
```

#### `isServiceEnabled`

`isServiceEnabled(): Promise<boolean>`

Returns `true` when the user has turned your app's service on. Check it when your app starts, and again when the user comes back from the settings.

```ts
if (await kit.isServiceEnabled()) {
  console.log('Ready to control the phone');
}
```

#### `openAccessibilitySettings`

`openAccessibilitySettings(): Promise<void>`

Opens the phone's Accessibility settings, where the user can turn the service on. It finishes when the screen has been opened, and does not wait for the user's choice.

```ts
await kit.openAccessibilitySettings();
```

### See the screen

#### `getScreenTree`

`getScreenTree(): Promise<IScreenTree>`

Reads the visible items of the app that is on screen: texts, buttons, inputs, switches and lists. Items can contain other items in `children`. Each one has an `id` for `clickNode` and `typeInto`. See [What is in the screen tree](#what-is-in-the-screen-tree).

```ts
const tree = await kit.perception.getScreenTree();
console.log(tree.packageName); // for example "com.android.settings"

const send = findNode(
  tree.nodes,
  node => node.text === 'Send' || node.contentDescription === 'Send',
);
```

#### `waitForChange`

`waitForChange(timeoutMs = 3000): Promise<boolean>`

Waits until the screen has changed and then stayed still for 0.3 seconds. Returns `false` if nothing changed before the time ran out. Call it right after an action. Otherwise you may read the previous screen.

```ts
await kit.action.globalAction('home');
await kit.perception.waitForChange();     // up to 3 seconds
await kit.perception.waitForChange(8000); // up to 8 seconds, for slow screens
```

### Act on an item

These use the `id` from the latest `getScreenTree()`. Prefer them over positions: they also work when something covers the item.

#### `clickNode`

`clickNode(id: number): Promise<boolean>`

Presses an item. If the item is only a text, it presses the clickable box around it. Returns `false` when the item is gone, shows a different text, is greyed out, or cannot be clicked.

```ts
const { nodes } = await kit.perception.getScreenTree();
const wifi = findNode(nodes, node => node.text === 'Wi-Fi');
if (wifi) await kit.action.clickNode(wifi.id);
```

#### `typeInto`

`typeInto(id: number, text: string): Promise<boolean>`

Writes text into an input. It **replaces** the old text, so `''` clears it. The input does not have to be selected first. Returns `false` when the item is gone or is not an input.

```ts
const { nodes } = await kit.perception.getScreenTree();
const input = findNode(nodes, node => node.editable);
if (input) {
  await kit.action.typeInto(input.id, 'Hello');
  await kit.action.typeInto(input.id, ''); // clear it
}
```

### Act on a position

Use these when the item is not in the tree, as in games and maps. Positions are **screen pixels** from the top-left corner. They are the same as `bounds` in the tree, and not React Native's layout units. They return `false` when Android cancels the gesture, for example because the user touched the screen.

#### `click`

`click(x: number, y: number): Promise<boolean>`

Taps a point once.

```ts
const { nodes } = await kit.perception.getScreenTree();
const button = findNode(nodes, node => node.clickable);
if (button) {
  const { left, top, right, bottom } = button.bounds;
  await kit.action.click((left + right) / 2, (top + bottom) / 2); // its centre
}
```

#### `longPress`

`longPress(x: number, y: number): Promise<boolean>`

Presses a point and holds it long enough to count as a long press. Apps often use this for copy, delete or more options.

```ts
await kit.action.longPress(540, 1200);
```

#### `swipe`

`swipe(x1, y1, x2, y2, durationMs = 300): Promise<boolean>`

Drags a finger from the first point to the second, in any direction. To see what is **further down** a list, swipe **up**. A fast swipe keeps sliding after the finger is lifted. A slower one, such as 1000 ms, scrolls more exactly.

```ts
await kit.action.swipe(540, 1600, 540, 600);       // scroll down
await kit.action.swipe(540, 600, 540, 1600);       // scroll up
await kit.action.swipe(900, 1200, 200, 1200);      // next page
await kit.action.swipe(540, 1600, 540, 600, 1000); // scroll down, slowly
```

### Keyboard and system

#### `type`

`type(text: string): Promise<boolean>`

Writes into the input that has the cursor, and **replaces** its old text. Returns `false` when no input is selected. If you know the item's `id`, `typeInto` is easier.

```ts
await kit.action.click(540, 300);     // select the input
await kit.perception.waitForChange(); // the keyboard opens
await kit.action.type('Hello');
```

#### `pressEnter`

`pressEnter(): Promise<boolean>`

Presses the keyboard's Enter key in the input that has the cursor. Depending on the app, that means Search, Send, Go or Next. It also works right after `typeInto`. Needs Android 11 or newer.

```ts
const { nodes } = await kit.perception.getScreenTree();
const searchBox = findNode(nodes, node => node.editable);
if (searchBox) {
  await kit.action.typeInto(searchBox.id, 'shoes');
  await kit.action.pressEnter();
}
```

#### `globalAction`

`globalAction(action: GlobalAction): Promise<boolean>`

Presses one of the phone's system buttons.

| Name | What happens |
|---|---|
| `'home'` | Goes to the home screen |
| `'back'` | Goes back, or closes the keyboard |
| `'recents'` | Shows the recent apps |
| `'notifications'` | Opens the notifications |
| `'quickSettings'` | Opens the quick settings (Wi-Fi, Bluetooth...) |
| `'powerDialog'` | Opens the power menu |

```ts
await kit.action.globalAction('notifications');
```

### Take a picture

#### `takeScreenshot`

`takeScreenshot(): Promise<string>`

Saves a PNG in your app's cache folder and returns its `file://` address, which you can show with `<Image>`. Useful when the tree is nearly empty. Android refuses screenshots taken too quickly one after another, and apps can block them. The files are not deleted for you. Needs Android 11 or newer.

```ts
const uri = await kit.capture.takeScreenshot();
// <Image source={{ uri }} style={{ width: 200, height: 400 }} />
```

## A complete example app

Replace your `App.tsx` with this. It checks the service, reads the screen, presses a button, types a text, and reads the home screen while your app is in the background.

```tsx
import { useState } from 'react';
import { Button, StyleSheet, Text, TextInput, View } from 'react-native';
import {
  createAccessibilityKit,
  type IScreenTreeNode,
} from 'react-native-accessibility-kit';

const kit = createAccessibilityKit();

/** Finds the first item that passes the test, anywhere in the tree. */
function findNode(
  nodes: IScreenTreeNode[],
  test: (node: IScreenTreeNode) => boolean,
): IScreenTreeNode | null {
  for (const node of nodes) {
    if (test(node)) return node;
    const inside = findNode(node.children, test);
    if (inside) return inside;
  }
  return null;
}

async function turnOn() {
  if (await kit.isServiceEnabled()) return 'The service is on';
  await kit.openAccessibilitySettings();
  return 'Turn the service on, then come back';
}

async function readScreen() {
  const { packageName, nodes } = await kit.perception.getScreenTree();
  return `${packageName} shows ${nodes.length} items`;
}

async function pressCounter() {
  const { nodes } = await kit.perception.getScreenTree();
  const counter = findNode(nodes, node => /^count/i.test(node.text ?? ''));
  return counter
    ? `Pressed: ${await kit.action.clickNode(counter.id)}`
    : 'Counter not found';
}

async function writeText() {
  const { nodes } = await kit.perception.getScreenTree();
  const input = findNode(nodes, node => node.editable);
  return input
    ? `Typed: ${await kit.action.typeInto(input.id, 'Hello')}`
    : 'Input not found';
}

async function goHomeAndRead() {
  await kit.action.globalAction('home');
  await kit.perception.waitForChange();
  return readScreen(); // open your app again to see the result
}

export default function App() {
  const [result, setResult] = useState('Press "1. Turn on" first');
  const [count, setCount] = useState(0);
  const [text, setText] = useState('');

  const run = async (task: () => Promise<string>) => {
    try {
      setResult(await task());
    } catch (error) {
      setResult(`Error: ${(error as Error).message}`);
    }
  };

  return (
    <View style={styles.screen}>
      <Text style={styles.result}>{result}</Text>

      <Button title="1. Turn on" onPress={() => run(turnOn)} />
      <Button title="2. Read this screen" onPress={() => run(readScreen)} />
      <Button title="3. Press the counter" onPress={() => run(pressCounter)} />
      <Button title="4. Type a text" onPress={() => run(writeText)} />
      <Button title="5. Go home and read" onPress={() => run(goHomeAndRead)} />

      <Button
        title={`Count ${count}`}
        color="green"
        onPress={() => setCount(count + 1)}
      />
      <TextInput
        style={styles.input}
        value={text}
        onChangeText={setText}
        placeholder="Text goes here"
        placeholderTextColor="#888"
      />
    </View>
  );
}

const styles = StyleSheet.create({
  screen: { flex: 1, gap: 12, padding: 20, paddingTop: 70, backgroundColor: '#fff' },
  result: { fontSize: 16, color: '#111' },
  input: { borderWidth: 1, padding: 10, color: '#111' },
});
```

## More examples

**Turn a switch on, but only if it is off**

```ts
async function turnSwitchOn() {
  const { nodes } = await kit.perception.getScreenTree();
  const item = findNode(nodes, node => node.checked !== null);
  if (!item) return false;
  return item.checked || kit.action.clickNode(item.id);
}
```

**Scroll down until a text appears**

```ts
async function scrollTo(text: string) {
  for (let attempt = 0; attempt < 10; attempt++) {
    const { nodes } = await kit.perception.getScreenTree();
    const found = findNode(nodes, node => node.text === text);
    if (found) return found;

    const list = findNode(nodes, node => node.scrollable);
    if (!list) return null;

    const { left, top, right, bottom } = list.bounds;
    const x = (left + right) / 2;
    const height = bottom - top;
    await kit.action.swipe(x, bottom - height * 0.2, x, top + height * 0.2, 600);
    await kit.perception.waitForChange();
  }
  return null;
}
```

**Open an app from the home screen**

```ts
async function openFromHome(name: string) {
  await kit.action.globalAction('home');
  await kit.perception.waitForChange();

  const { nodes } = await kit.perception.getScreenTree();
  const icon = findNode(
    nodes,
    node => node.text === name || node.contentDescription === name,
  );
  return icon ? kit.action.clickNode(icon.id) : false;
}
```

## What is in the screen tree

```ts
{
  packageName: 'com.example.chat',      // the app on screen
  nodes: [
    {
      id: 46,                           // for clickNode and typeInto
      type: 'EditText',                 // kind of item
      text: null,                       // what is written in it
      hint: 'Message',                  // grey example text of an input
      contentDescription: null,         // hidden label, common on icons
      bounds: { left: 40, top: 2120, right: 880, bottom: 2240 },
      clickable: true,
      editable: true,                   // you can type in it
      scrollable: false,
      checked: null,                    // true or false for switches
      enabled: true,                    // false when greyed out
      children: [],                     // the items inside it
    },
  ],
}
```

Layout boxes that carry no information are left out, so the tree stays small.

## When something fails

**`false`** means that the action was not done. For example, the item is gone, the button is greyed out, or no input is selected. Read the screen again and retry.

**An error** means that something is wrong. It has a `code`:

| Code | Meaning |
|---|---|
| `SERVICE_NOT_CONNECTED` | The service is off. Send the user to the settings. |
| `NOT_SUPPORTED` | The phone's Android version is too old for this method |
| `NO_ACTIVE_WINDOW` | There is no readable screen right now. Wait a moment and retry. |
| `INVALID_ACTION` | Unknown name in `globalAction` |
| `SCREENSHOT_ERROR` | Android refused, for example because the last screenshot was too recent |
| Other `..._ERROR` codes | Android reported a problem. See the error's `message`. |

```ts
try {
  await kit.action.globalAction('home');
} catch (error) {
  const { code, message } = error as { code?: string; message: string };
  console.log(code, message);
}
```

**Common problems**

| Problem | Solution |
|---|---|
| `'AccessibilityKit' could not be found` | Rebuild the app with `npx react-native run-android` |
| The service is off after a new install | Turn it on again. Some phones also turn it off after an update or a force stop. |
| It reads the previous screen | Call `waitForChange()` before `getScreenTree()` |
| `setTimeout` never fires | React Native pauses timers while your app is in the background. Use `waitForChange()`. |

## Good to know

- **An `id` is only valid until the next `getScreenTree()`.** Old ids return `false`.
- **Read the tree again after scrolling.** Lists reuse their rows. If you scroll and then use an id from before, `clickNode` can press a row that now shows something else.
- **`true` means that Android did the action**, not that the app reacted as you hoped. Look at the screen to be sure.
- **Some things stay blocked:** secure lock screens, apps that forbid screenshots (many banking apps), and apps that hide their content.

## Change the text users see in Settings

The service has your app's name. To replace its description, add this to your app's `android/app/src/main/res/values/strings.xml`:

```xml
<string name="accessibility_service_description">Explain here what your app does with this access.</string>
```

## Privacy and Google Play

This package can read everything on the screen, including private messages. Tell your users clearly what you read, why, and where you send it, and ask before you start.

**Read Google's policy before you plan a Play Store release:** [Use of the AccessibilityService API](https://support.google.com/googleplay/android-developer/answer/10964491). Among other things, it requires a declaration and clear consent. Except for verified accessibility tools, it does not allow apps that use this API to plan and carry out actions on their own.

---

# Part 2: How the package is built

You know some TypeScript, but Kotlin and Android are new to you? This part is for you.

## The big picture

TypeScript cannot control the phone. Kotlin can. So the package has two halves and a connection between them:

```
 Your app            kit.action.clickNode(12)
    │
 src/index.ts        the front door: groups the methods nicely
    │
 src/NativeAccessibilityKit.ts     the list of methods that Kotlin has
    │
 ───┼──── React Native carries the call from TypeScript to Kotlin ────
    │
 AccessibilityKitModule.kt         the code of every method
    │
 KitAccessibilityService.kt        the part that Android allows to control the phone
    │
 Android             presses the button
```

The answer (`true`, `false`, the tree...) goes back up the same way, to your `await`.

## Words you need

| Word | Meaning |
|---|---|
| **Native module** | Kotlin code that you can call from TypeScript |
| **TurboModule** | React Native's current kind of native module |
| **Spec** | The TypeScript interface that lists the module's methods |
| **Codegen** | A React Native tool. It reads the Spec and generates a class that the Kotlin code must follow. |
| **Service** | Android code that can run without a screen of its own |
| **Manifest** | An XML file that tells Android what an app contains |
| **Gradle** | The tool that builds Android apps. `build.gradle` is its settings file. |
| **Node** | One item on the screen, such as a button or a text |

## Folders and files

```
react-native-accessibility-kit/
├── package.json                      name, version, scripts, codegen settings
├── tsconfig.json                     how TypeScript is compiled
├── src/                              the TypeScript half
│   ├── index.ts                      what apps import
│   ├── types.ts                      all public types
│   └── NativeAccessibilityKit.ts     the Spec
├── dist/                             compiled TypeScript (generated, not in git)
└── android/                          the Kotlin half
    ├── build.gradle                  how Android builds the package
    └── src/main/
        ├── AndroidManifest.xml       declares the service
        ├── java/com/accessibilitykit/
        │   ├── AccessibilityKitPackage.kt    registers the module
        │   ├── AccessibilityKitModule.kt     the methods
        │   └── KitAccessibilityService.kt    the service
        └── res/
            ├── values/strings.xml                       text shown in Settings
            └── xml/accessibility_service_config.xml     what the service may do
```

## Build it yourself, step by step

This is the order in which the package was built. Each step explains one file. Open the file next to it while you read.

### Step 1: `package.json`

The important parts:

| Field | Why it is there |
|---|---|
| `main`, `types` | Where apps find the compiled code and its types |
| `files` | What is uploaded to npm. `src` must be in it, because codegen reads the Spec from there. |
| `peerDependencies` | The package uses the app's own React and React Native, not a second copy |
| `codegenConfig` | Tells codegen where the Spec is, and in which Kotlin package to put the generated class |
| `prepare` | Compiles the TypeScript automatically before packing or publishing |

### Step 2: `tsconfig.json`

Compiles `src/` into `dist/`. `declaration` creates the type files that give app developers autocomplete. `moduleResolution: "bundler"` is used because Metro, React Native's bundler, loads the code.

### Step 3: `src/types.ts`

Describes what app developers see: `IAction`, `IPerception`, `ICapture`, and the shape of the screen tree. It contains no working code.

### Step 4: `src/NativeAccessibilityKit.ts` (the Spec)

Lists every method that Kotlin must have:

```ts
export interface Spec extends TurboModule {
  clickNode(id: number): Promise<boolean>;
  // ...
}

export default TurboModuleRegistry.getEnforcing<Spec>('AccessibilityKit');
```

Rules that are easy to break:

- The file name must start with `Native`, and the interface must be called `Spec`.
- Write every method out here. Codegen reads only this file, so `extends IAction` does not work.
- Use simple types for inputs, such as `string` and `number`. An imported type is fine inside a returned `Promise`, but not as an input.
- The name `'AccessibilityKit'` must be the same in Kotlin.

### Step 5: `src/index.ts`

`createAccessibilityKit()` turns the flat list of the Spec into groups (`action`, `perception`, `capture`). It also fills in default values, such as `timeoutMs = 3000`.

### Step 6: `android/build.gradle`

Tells Android that this is a library, that it uses Kotlin, and that codegen must run. It takes the Android versions from the app that installs the package, or uses a default.

### Step 7: `AccessibilityKitPackage.kt`

Tells React Native: "when someone asks for `AccessibilityKit`, create this module." React Native finds this file by itself. You rarely change it.

### Step 8: `AccessibilityKitModule.kt`

The real code. It extends `NativeAccessibilityKitSpec`, the class that codegen generated. Every method looks like this:

```kotlin
override fun sayHello(promise: Promise) {
    promise.resolve("Hello from AccessibilityKit!")
}
```

- `override` means: this method is required by the Spec.
- `promise.resolve(...)` sends the answer to `await` in TypeScript.
- `promise.reject(...)` throws an error there.

Small private helpers are shared by several methods:

| Helper | Job |
|---|---|
| `withService` | Checks that the service is on, runs the code, and turns problems into errors |
| `performGesture` | Sends a finger movement to Android. Used by `click`, `longPress` and `swipe`. |
| `collectTree` | Walks through the screen and builds the tree |
| `setText`, `findSelectedInput` | Used for typing |
| `saveScreenshot` | Writes the picture to a file |

### Step 9: the service

Three files work together:

1. **`KitAccessibilityService.kt`**: Android starts this class when the user turns the service on. It keeps itself in `instance`, so that the module can reach it. It also receives screen events, which `waitForChange` uses.
2. **`AndroidManifest.xml`**: declares the service, so that it appears in the settings. It is merged into the app's own manifest.
3. **`accessibility_service_config.xml`**: lists what the service may do. For example, screenshots fail without `canTakeScreenshot`.

### Step 10: try it in an app

In the package folder:

```bash
npm install
npm pack
```

In your test app:

```bash
npm install ../path/to/react-native-accessibility-kit-<version>.tgz
npx react-native run-android
```

Repeat both after every change in the package.

## How the clever parts work

**How does an `id` find the real button?** The real item cannot leave Kotlin. So `getScreenTree` keeps every item in a map, `nodesById`, and sends only the number to TypeScript. `clickNode(12)` looks up number 12 in that map. Numbers are never used twice, so an old id cannot hit a new item.

**How does `clickNode` avoid mistakes?** Before it presses, it asks Android whether the item still exists and compares its text with the text from before. If something is different, it returns `false`.

**How does `waitForChange` know that a screen is ready?** Android sends an event for every change. Each event restarts a 0.3-second timer. When the timer finishes, nothing has changed for 0.3 seconds. A slow page can stay still while it is loading, so look again if something is missing.

**Why wait in Kotlin and not with `setTimeout`?** React Native pauses JavaScript timers while the app is in the background, and that is where your app is while it controls another one.

## Exercise: add your own method

Add `getAndroidVersion()`, which returns the phone's API level. Every new method needs the same four changes.

**1. `src/NativeAccessibilityKit.ts`**, inside `Spec`:

```ts
getAndroidVersion(): Promise<number>;
```

**2. `src/types.ts`**, inside `IAccessibilityKit`:

```ts
getAndroidVersion(): Promise<number>;
```

**3. `src/index.ts`**, inside the returned object:

```ts
getAndroidVersion: () => NativeAccessibilityKit.getAndroidVersion(),
```

**4. `AccessibilityKitModule.kt`**, below `sayHello`:

```kotlin
override fun getAndroidVersion(promise: Promise) {
    promise.resolve(Build.VERSION.SDK_INT)
}
```

Then pack, install and rebuild as in step 10, and call `await kit.getAndroidVersion()`.

If you forget step 4, the Android build fails and names the missing method. That is codegen helping you.

## Learn more

- [React Native: Native Modules](https://reactnative.dev/docs/turbo-native-modules-introduction)
- [React Native: Using Codegen](https://reactnative.dev/docs/the-new-architecture/using-codegen)
- [Android: Create an accessibility service](https://developer.android.com/guide/topics/ui/accessibility/service)
- [Kotlin tour](https://kotlinlang.org/docs/kotlin-tour-welcome.html)

## License

[MIT](../../LICENSE)
