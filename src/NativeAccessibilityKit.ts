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
import type {
  IContact,
  IDeviceState,
  IFileInfo,
  IInstalledApp,
  IMediaSession,
  INotificationInfo,
  IScreenTree,
} from './types';

/** One finger on the screen. A copy of ITouch in types.ts, because codegen cannot follow imports. */
export interface ITouch {
  points: Array<{ x: number; y: number }>;
  startMs: number;
  /** Null means just long enough for a long press. */
  durationMs: number | null;
}

export interface Spec extends TurboModule {
  // Test
  sayHello(): Promise<string>;

  // Service management
  isConnected(): Promise<boolean>;
  isServiceEnabled(): Promise<boolean>;
  openAccessibilitySettings(): Promise<boolean>;

  // Global
  globalAction(action: number): Promise<boolean>;

  // Cursor
  tap(x: number, y: number): Promise<boolean>;
  doubleTap(x: number, y: number): Promise<boolean>;
  longPress(x: number, y: number, durationMs: number | null): Promise<boolean>;
  scrollUp(): Promise<boolean>;
  scrollDown(): Promise<boolean>;
  scrollLeft(): Promise<boolean>;
  scrollRight(): Promise<boolean>;
  gesture(touches: Array<ITouch>, useScreenRatio: boolean): Promise<boolean>;

  // Keyboard
  type(text: string): Promise<boolean>;
  pressEnter(): Promise<boolean>;

  // Perception
  getScreenTree(): Promise<IScreenTree>;
  clickNode(nodeId: number): Promise<boolean>;

  // Optimized screenshot interaction
  takeScreenshot(format: string, quality: number, maxDimension: number | null): Promise<string>;

  // App
  getInstalledApps(): Promise<IInstalledApp[]>;
  launchApp(packageName: string): Promise<boolean>;
  openIntent(
    action: string,
    data: string | null,
    type: string | null,
    packageName: string | null,
    extras: Object | null,
  ): Promise<boolean>;

  // Device
  getDeviceState(): Promise<IDeviceState>;
  setVolume(level: number, stream: string): Promise<boolean>;
  setBrightness(level: number): Promise<boolean>;
  setFlashlight(on: boolean): Promise<boolean>;

  // Notification
  getNotifications(): Promise<INotificationInfo[]>;
  dismissNotification(key: string): Promise<boolean>;
  performNotificationAction(key: string, actionIndex: number | null, reply: string | null): Promise<boolean>;

  // Media
  getMediaSessions(): Promise<IMediaSession[]>;
  performMediaAction(packageName: string, action: string): Promise<boolean>;

  // Communication
  searchContacts(query: string): Promise<IContact[]>;

  // File
  listFiles(path: string): Promise<IFileInfo[]>;
  readFile(path: string): Promise<string>;
  writeFile(path: string, text: string, append: boolean): Promise<boolean>;
  manageFile(operation: string, path: string, target: string | null): Promise<boolean>;
}

export default TurboModuleRegistry.getEnforcing<Spec>(
  'AccessibilityKit'
);
