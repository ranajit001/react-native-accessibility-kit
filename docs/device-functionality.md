# Device functionality

**Only `setBrightness()` requires `WRITE_SETTINGS`.** Skip this permission if your app only reads device state, adjusts volume or controls the flashlight.

| Method | Requires `WRITE_SETTINGS`? | What it does |
| --- | --- | --- |
| `getState()` | No | Reads battery, charging, volume, brightness and screen state |
| `setVolume(level, stream?)` | No | Adjusts an audio stream and requests the system volume slider |
| `setBrightness(level)` | **Yes** | Switches to manual brightness and changes the system brightness level |
| `setFlashlight(on)` | No | Turns the camera flash on or off as a torch |

All four methods require a connected accessibility service. Create the kit once and run the examples inside an async function.

```ts
import { createAccessibilityKit } from 'react-native-accessibility-kit';

const { device } = createAccessibilityKit();
```

## Read device state

```ts
const state = await device.getState();
const batteryPercent = Math.round(state.battery * 100);
const brightnessPercent = Math.round(state.brightness * 100);
```

Battery, brightness and volume levels use a scale from 0 to 1. The result also includes `charging`, `screenOn`, `locked` and a `volume` object with one level per audio stream.

## Adjust volume

```ts
await device.setVolume(0.7);          // Media at 70%
await device.setVolume(0.5, 'alarm'); // Alarm at 50%
```

The default stream is `media`. Other options are `ring`, `alarm`, `notification` and `call`. Changes that would toggle Do Not Disturb require separate [Notification Policy Access](https://developer.android.com/reference/android/media/AudioManager#setStreamVolume(int,int,int)).

## Change screen brightness

1. Add the following line inside `<manifest>`, above `<application>`, in your app's `android/app/src/main/AndroidManifest.xml`.
2. Rebuild the Android app.
3. Ask the user to enable **Modify system settings** for your app in Android Settings. This is separate from enabling accessibility.

```xml
<uses-permission android:name="android.permission.WRITE_SETTINGS" />
```

```ts
const saved = await device.setBrightness(0.5);
```

The method accepts levels from 0 to 1 and rejects with `PERMISSION_REQUIRED` if [system settings access](https://developer.android.com/reference/android/provider/Settings.System#canWrite(android.content.Context)) is missing. It returns whether Android saved the brightness value.

**Automatic brightness stays off** after the switch to manual mode. A level of 0 writes a minimum value of 1 on the 0–255 scale.

## Control the flashlight

```ts
await device.setFlashlight(true); // Turn on
```

To turn it off later, call the same method with `false`.

```ts
await device.setFlashlight(false);
```

The module uses [CameraManager.setTorchMode()](https://developer.android.com/reference/android/hardware/camera2/CameraManager#setTorchMode(java.lang.String,boolean)). It rejects with `NOT_SUPPORTED` if no camera reports a flash. The request can also fail if the camera is busy.

[Optional permissions](needed-permissions.md) · [Package README](../README.md)
