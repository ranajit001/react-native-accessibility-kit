# How the package is built

You know some TypeScript, but Kotlin and Android are new to you? This page is for you.

## The big picture

TypeScript cannot control the phone. Kotlin can. So the package has two halves and a connection between them:

```
 Your app            kit.perception.clickNode(12)
    │
 src/index.ts        the front door: links the modules
    │
 src/module/Perception.ts          one TypeScript class per module
    │
 src/NativeAccessibilityKit.ts     the list of methods that Kotlin has
    │
 ───┼──── React Native carries the call from TypeScript to Kotlin ────
    │
 AccessibilityKitModule.kt         receives every call and checks the service
    │
 module/Perception.kt              the code of the module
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
│   ├── module/                       one class per module, such as Cursor.ts
│   └── NativeAccessibilityKit.ts     the Spec
├── dist/                             compiled TypeScript (generated, not in git)
└── android/                          the Kotlin half
    ├── build.gradle                  how Android builds the package
    └── src/main/
        ├── AndroidManifest.xml       declares the accessibility service
        ├── java/com/accessibilitykit/
        │   ├── AccessibilityKitPackage.kt    registers the module
        │   ├── AccessibilityKitModule.kt     receives the calls from TypeScript
        │   ├── KitAccessibilityService.kt    the accessibility service
        │   ├── KitNotificationListener.kt    notification access, for Notifications and Media
        │   └── module/                       the code of each module, such as Cursor.kt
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

Describes what app developers see: one interface per module, such as `ICursor` and `IPerception`, and the shape of the data. The only working code in it is the `GlobalAction` enum.

### Step 4: `src/NativeAccessibilityKit.ts` (the Spec)

Lists every method that Kotlin must have:

```ts
export interface Spec extends TurboModule {
  clickNode(nodeId: number): Promise<boolean>;
  // ...
}

export default TurboModuleRegistry.getEnforcing<Spec>('AccessibilityKit');
```

Rules that are easy to break:

- The file name must start with `Native`, and the interface must be called `Spec`.
- Write every method out here. Codegen reads only this file, so `extends ICursor` does not work.
- Use simple types for inputs, such as `string` and `number`. An imported type is fine inside a returned `Promise`, but not as an input.
- The name `'AccessibilityKit'` must be the same in Kotlin.

### Step 5: `src/index.ts`

`createAccessibilityKit()` creates one object of each class in `src/module/`, such as `Perception`, `Cursor` and `Keyboard`. Each class fills in default values and calls the native method.

### Step 6: `android/build.gradle`

Tells Android that this is a library, that it uses Kotlin, and that codegen must run. It takes the Android versions from the app that installs the package.

### Step 7: `AccessibilityKitPackage.kt`

Tells React Native: "when someone asks for `AccessibilityKit`, create this module." React Native finds this file by itself. You rarely change it.

### Step 8: `AccessibilityKitModule.kt` and `module/`

`AccessibilityKitModule.kt` receives every call and passes it to the right file in `module/`, where the real code is. It extends `NativeAccessibilityKitSpec`, the class that codegen generated. Every method looks like this:

```kotlin
override fun sayHello(promise: Promise) {
    promise.resolve("Hello from AccessibilityKit!")
}
```

- `override` means: this method is required by the Spec.
- `promise.resolve(...)` sends the answer to `await` in TypeScript.
- `promise.reject(...)` throws an error there.

Small helpers are shared by several methods:

| Helper | File | Job |
|---|---|---|
| `withService` | `AccessibilityKitModule.kt` | Checks that the service is on, runs the code, and turns problems into errors |
| `withServiceInBackground` | `AccessibilityKitModule.kt` | The same, for slow work such as files and contacts |
| `performGesture` | `module/Cursor.kt` | Sends finger movements to Android |
| `performInputAction` | `module/Keyboard.kt` | Acts on the selected input |
| `collectTree` | `module/Perception.kt` | Walks through the screen and builds the tree |
| `saveScreenshot` | `module/ConfigurableScreenshot.kt` | Writes the picture to a file |
| `toJsArray` | `module/JsArray.kt` | Turns a Kotlin list into an array for TypeScript |

### Step 9: the service

Three files work together:

1. **`KitAccessibilityService.kt`**: Android starts this class when the user turns the service on. It keeps itself in `instance`, so that the module can reach it.
2. **`AndroidManifest.xml`**: declares the service, so that it appears in the settings. It is merged into the app's own manifest.
3. **`accessibility_service_config.xml`**: lists what the service may do. For example, screenshots fail without `canTakeScreenshot`.

`KitNotificationListener.kt` works the same way for notification access. The app that uses it [declares it in its own manifest](needed-permissions.md#notifications-and-media-playback-controls).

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

**How does an `id` find the real button?** In `Perception.kt`, `getScreenTree` saves clickable items and their labels in `nodesById`. TypeScript gets the IDs and screen data. `clickNode(12)` looks up ID 12 in that map. The next read clears the map and assigns fresh IDs.

**How does `clickNode` avoid mistakes?** Before it presses, it asks Android whether the item still exists and compares its text and hidden label with the ones from before. If something is different, it returns `false`.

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

[Back to README](../README.md)
