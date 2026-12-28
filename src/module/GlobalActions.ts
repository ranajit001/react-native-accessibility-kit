import NativeAccessibilityKit from '../NativeAccessibilityKit';
import { GlobalAction, type IGlobalActions } from '../types';

export class GlobalActions implements IGlobalActions {
  back() {
    return NativeAccessibilityKit.globalAction(GlobalAction.Back);
  }

  home() {
    return NativeAccessibilityKit.globalAction(GlobalAction.Home);
  }

  recents() {
    return NativeAccessibilityKit.globalAction(GlobalAction.Recents);
  }

  notifications() {
    return NativeAccessibilityKit.globalAction(GlobalAction.Notifications);
  }

  quickSettings() {
    return NativeAccessibilityKit.globalAction(GlobalAction.QuickSettings);
  }

  powerDialog() {
    return NativeAccessibilityKit.globalAction(GlobalAction.PowerDialog);
  }

  toggleSplitScreen() {
    return NativeAccessibilityKit.globalAction(GlobalAction.ToggleSplitScreen);
  }

  lockScreen() {
    return NativeAccessibilityKit.globalAction(GlobalAction.LockScreen);
  }

  takeScreenshot() {
    return NativeAccessibilityKit.globalAction(GlobalAction.TakeScreenshot);
  }
}
