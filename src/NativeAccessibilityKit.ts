/**
 * TurboModule specification for react-native-accessibility-kit.
 *
 * React Native Codegen reads this file to generate native bindings
 * between JavaScript and Kotlin.
 *
 * Codegen does not support multiple interface inheritance or all
 * TypeScript utility and indexed access types.
 *
 * Therefore, native methods are explicitly declared here, while
 * shared data types and public SDK interfaces remain in types.ts.
 */

import { TurboModuleRegistry, type TurboModule } from 'react-native';
import type { IScreenTree } from './types';

export interface Spec extends TurboModule {
  // Test
  sayHello(): Promise<string>;

  // Service management
  isServiceEnabled(): Promise<boolean>;
  openAccessibilitySettings(): Promise<void>;

  // Action
  globalAction(action: string): Promise<boolean>;
  click(x: number, y: number): Promise<boolean>;
  type(text: string): Promise<boolean>;
  clickNode(id: number): Promise<boolean>;
  typeInto(id: number, text: string): Promise<boolean>;
  longPress(x: number, y: number): Promise<boolean>;
  pressEnter(): Promise<boolean>;
  swipe(x1: number, y1: number, x2: number, y2: number, durationMs: number): Promise<boolean>;

  // Perception
  getScreenTree(): Promise<IScreenTree>;
  waitForChange(timeoutMs: number): Promise<boolean>;

  // Capture
  takeScreenshot(): Promise<string>;
}

export default TurboModuleRegistry.getEnforcing<Spec>(
  'AccessibilityKit'
);