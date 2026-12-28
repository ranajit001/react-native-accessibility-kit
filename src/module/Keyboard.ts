import NativeAccessibilityKit from '../NativeAccessibilityKit';
import type { IKeyboard } from '../types';

export class Keyboard implements IKeyboard {
  type(text: string) {
    return NativeAccessibilityKit.type(text);
  }

  pressEnter() {
    return NativeAccessibilityKit.pressEnter();
  }
}
