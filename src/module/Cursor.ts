import NativeAccessibilityKit from '../NativeAccessibilityKit';
import type { ICursor, ITouch } from '../types';

export class Cursor implements ICursor {
  tap(x: number, y: number) {
    return NativeAccessibilityKit.tap(x, y);
  }

  doubleTap(x: number, y: number) {
    return NativeAccessibilityKit.doubleTap(x, y);
  }

  longPress(x: number, y: number, durationMs?: number) {
    return NativeAccessibilityKit.longPress(x, y, durationMs ?? null);
  }

  // Not a gesture: it presses Enter in the selected input, like kit.keyboard.pressEnter().
  pressEnter() {
    return NativeAccessibilityKit.pressEnter();
  }

  scrollUp() {
    return NativeAccessibilityKit.scrollUp();
  }

  scrollDown() {
    return NativeAccessibilityKit.scrollDown();
  }

  scrollLeft() {
    return NativeAccessibilityKit.scrollLeft();
  }

  scrollRight() {
    return NativeAccessibilityKit.scrollRight();
  }

  gesture(touches: ITouch[], useScreenRatio = false) {
    // Kotlin needs every value, so fill in the ones that were left out.
    return NativeAccessibilityKit.gesture(
      touches.map(({ points, durationMs = 50, startMs = 0 }) => ({ points, durationMs, startMs })),
      useScreenRatio,
    );
  }
}
