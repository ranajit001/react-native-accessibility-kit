import NativeAccessibilityKit from '../NativeAccessibilityKit';
import type { INotification } from '../types';

export class Notifications implements INotification {
  getAll() {
    return NativeAccessibilityKit.getNotifications();
  }

  dismiss(key: string) {
    return NativeAccessibilityKit.dismissNotification(key);
  }

  performAction(key: string, actionIndex?: number, reply?: string) {
    return NativeAccessibilityKit.performNotificationAction(key, actionIndex ?? null, reply ?? null);
  }
}
