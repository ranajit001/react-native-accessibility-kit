import NativeAccessibilityKit from '../NativeAccessibilityKit';
import type { IPerception } from '../types';

export class Perception implements IPerception {
  getScreenTree() {
    return NativeAccessibilityKit.getScreenTree();
  }

  clickNode(nodeId: number) {
    return NativeAccessibilityKit.clickNode(nodeId);
  }
}
