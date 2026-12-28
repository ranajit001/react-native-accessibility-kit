import NativeAccessibilityKit from '../NativeAccessibilityKit';
import type { IDevice, VolumeStream } from '../types';

export class Device implements IDevice {
  getState() {
    return NativeAccessibilityKit.getDeviceState();
  }

  setVolume(level: number, stream: VolumeStream = 'media') {
    return NativeAccessibilityKit.setVolume(level, stream);
  }

  setBrightness(level: number) {
    return NativeAccessibilityKit.setBrightness(level);
  }

  setFlashlight(on: boolean) {
    return NativeAccessibilityKit.setFlashlight(on);
  }
}
