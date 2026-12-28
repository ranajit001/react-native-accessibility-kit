import NativeAccessibilityKit from '../NativeAccessibilityKit';
import type { IService } from '../types';

export class Service implements IService {
  isServiceEnabled() {
    return NativeAccessibilityKit.isServiceEnabled();
  }

  openAccessibilitySettings() {
    return NativeAccessibilityKit.openAccessibilitySettings();
  }

  isConnected() {
    return NativeAccessibilityKit.isConnected();
  }
}
