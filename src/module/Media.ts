import NativeAccessibilityKit from '../NativeAccessibilityKit';
import type { IMedia, MediaAction } from '../types';

export class Media implements IMedia {
  getSessions() {
    return NativeAccessibilityKit.getMediaSessions();
  }

  play(packageName: string) {
    return NativeAccessibilityKit.performMediaAction(packageName, 'play');
  }

  pause(packageName: string) {
    return NativeAccessibilityKit.performMediaAction(packageName, 'pause');
  }

  next(packageName: string) {
    return NativeAccessibilityKit.performMediaAction(packageName, 'next');
  }

  previous(packageName: string) {
    return NativeAccessibilityKit.performMediaAction(packageName, 'previous');
  }

  stop(packageName: string) {
    return NativeAccessibilityKit.performMediaAction(packageName, 'stop');
  }

  performAction(packageName: string, action: MediaAction) {
    return NativeAccessibilityKit.performMediaAction(packageName, action);
  }
}
