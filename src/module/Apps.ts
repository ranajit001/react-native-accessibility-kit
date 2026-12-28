import NativeAccessibilityKit from '../NativeAccessibilityKit';
import type { IApp, IIntentOptions } from '../types';

export class Apps implements IApp {
  getInstalledApps() {
    return NativeAccessibilityKit.getInstalledApps();
  }

  launch(packageName: string) {
    return NativeAccessibilityKit.launchApp(packageName);
  }

  openIntent({ action, data, type, packageName, extras }: IIntentOptions) {
    return NativeAccessibilityKit.openIntent(
      action, data ?? null, type ?? null, packageName ?? null, extras ?? null,
    );
  }
}
