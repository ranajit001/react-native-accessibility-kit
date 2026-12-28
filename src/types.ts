export interface IService {
  isServiceEnabled(): Promise<boolean>;
  openAccessibilitySettings(): Promise<boolean>;
  isConnected(): Promise<boolean>;
  // stopAutomation:Promise<boolean>;
  // resumeAutomation:Promise<boolean>;
}

export enum GlobalAction {
  Back = 1,
  Home = 2,
  Recents = 3,
  Notifications = 4,
  QuickSettings = 5,
  PowerDialog = 6,
  ToggleSplitScreen = 7,
  LockScreen = 8,
  TakeScreenshot = 9, // System-managed screenshot
}

export interface ScreenshotOptions {
  /** Fraction of each screen dimension, greater than 0 and at most 1. Defaults to 0.5. */
  resolutionScale?: number;
  /** WebP or JPEG quality (0–100, default 70). PNG ignores this. */
  quality?: number;
  /** Defaults to lossy WebP. */
  format?: 'png' | 'jpeg' | 'webp';
}
export interface IOptimizedScreenshotInteraction {
  /** Saves the image in the app cache and returns a file URI. */
  takeConfigurableScreenshot(options?: ScreenshotOptions): Promise<string>;
  /** Tap using ratios from 0 to 1. xRatio measures from the left, yRatio from the top. */
  clickByScreenRatio(xRatio: number, yRatio: number): Promise<boolean>;
}

export interface IScreenTreeNode {
  /** Use with perception.clickNode() until the next getScreenTree() call. */
  id: number;
  type: string;
  text: string | null;
  contentDescription: string | null;
  /** Rectangle in screen pixels, measured from the top-left of the screen. */
  bounds: { left: number; top: number; right: number; bottom: number };
  /** Horizontal center of the bounds in screen pixels. */
  x: number;
  /** Vertical center of the bounds in screen pixels. */
  y: number;
  clickable: boolean;
  hint: string | null;
  checked: boolean | null;
  enabled: boolean;
  editable: boolean;
  scrollable: boolean;
  children: IScreenTreeNode[];
}

export interface IScreenTree {
  packageName: string | null;
  nodes: IScreenTreeNode[];
}

export interface IPoint {
  x: number;
  y: number;
}

/** One finger on the screen. */
export interface ITouch {
  /** The points the finger moves through, in order. With one point it stays still. */
  points: IPoint[];
  /** How long the finger stays down. 50 when left out, null for just long enough for a long press. */
  durationMs?: number | null;
  /** When the finger goes down, counted from the start of the gesture. 0 when left out. */
  startMs?: number;
}

/**
 * Touches the screen. Positions are screen pixels and durations are milliseconds.
 * True means that Android finished the gesture, not that the app reacted to it.
 */
export interface ICursor {
  tap(x: number, y: number): Promise<boolean>;
  doubleTap(x: number, y: number): Promise<boolean>;
  /** Without `durationMs`, it holds just long enough for a long press. */
  longPress(x: number, y: number, durationMs?: number): Promise<boolean>;
  /** Presses Enter in the selected input, like `keyboard.pressEnter()`. Needs Android 11. */
  pressEnter(): Promise<boolean>;
  scrollUp(): Promise<boolean>;
  /** Shows what is below. */
  scrollDown(): Promise<boolean>;
  scrollLeft(): Promise<boolean>;
  /** Shows what is to the right. */
  scrollRight(): Promise<boolean>;
  /**
   * Any other gesture, with one or more fingers: swipe, pinch, drawing a path.
   * With `useScreenRatio`, points are ratios of the screen from 0 to 1 instead of pixels.
   */
  gesture(touches: ITouch[], useScreenRatio?: boolean): Promise<boolean>;
}

/** Acts on the selected input. Returns false when no input is selected. */
export interface IKeyboard {
  /** Replaces the text of the input. */
  type(text: string): Promise<boolean>;
  /** Presses Enter, Search or Send, depending on the app. Needs Android 11. */
  pressEnter(): Promise<boolean>;
}

export interface IPerception {
  getScreenTree(): Promise<IScreenTree>;
  /** Clicks this item or its nearest clickable parent. Returns false if unavailable. */
  clickNode(nodeId: number): Promise<boolean>;
}

export interface IInstalledApp {
  name: string;
  /** Such as 'com.whatsapp'. Use it with `launch`. */
  packageName: string;
}

/** DOCS: https://developer.android.com/guide/components/intents-common */
export interface IIntentOptions {
  /** What to do, such as 'android.intent.action.VIEW'. */
  action: string;
  /** What to do it with, such as 'https://example.com' or 'tel:123'. */
  data?: string;
  /** The kind of data, such as 'text/plain'. */
  type?: string;
  /** Only this app may open it. When left out, Android chooses or asks the user. */
  packageName?: string;
  extras?: Record<string, string | number | boolean>;
}

export interface IApp {
  /** Every app that has an icon in the launcher. */
  getInstalledApps(): Promise<IInstalledApp[]>;
  /** Throws APP_NOT_FOUND when the app is not installed. */
  launch(packageName: string): Promise<boolean>;
  openIntent(options: IIntentOptions): Promise<boolean>;
}

export type VolumeStream = 'media' | 'ring' | 'alarm' | 'notification' | 'call';

/** All levels are ratios from 0 to 1. */
export interface IDeviceState {
  battery: number;
  charging: boolean;
  volume: Record<VolumeStream, number>;
  brightness: number;
  screenOn: boolean;
  locked: boolean;
}

/** All levels are ratios from 0 to 1. */
export interface IDevice {
  getState(): Promise<IDeviceState>;
  /** `stream` is 'media' when left out. */
  setVolume(level: number, stream?: VolumeStream): Promise<boolean>;
  /** Also turns automatic brightness off. Needs the permission WRITE_SETTINGS. */
  setBrightness(level: number): Promise<boolean>;
  setFlashlight(on: boolean): Promise<boolean>;
}

export interface INotificationInfo {
  /** Use it with `dismiss` and `performAction`. */
  key: string;
  packageName: string;
  title: string | null;
  text: string | null;
  /** Milliseconds, as in `new Date(postedAt)`. */
  postedAt: number;
  /** False for notifications that stay, such as a running timer. */
  dismissible: boolean;
  /** The buttons. Their position in this list is the `actionIndex` of `performAction`. */
  actions: { title: string | null; needsReply: boolean }[];
}

/** Needs notification access, which the user turns on in the settings. */
export interface INotification {
  getAll(): Promise<INotificationInfo[]>;
  /** Returns false when the notification is gone or cannot be dismissed. */
  dismiss(key: string): Promise<boolean>;
  /**
   * Presses a button. Give `reply` when the button has `needsReply`.
   * Without `actionIndex`, it opens the notification.
   */
  performAction(key: string, actionIndex?: number, reply?: string): Promise<boolean>;
}

export type MediaAction = 'play' | 'pause' | 'next' | 'previous' | 'stop';

/** One app that plays, or has paused, music or video. */
export interface IMediaSession {
  packageName: string;
  title: string | null;
  artist: string | null;
  album: string | null;
  playing: boolean;
}

/** Needs notification access, which the user turns on in the settings. */
export interface IMedia {
  getSessions(): Promise<IMediaSession[]>;
  play(packageName: string): Promise<boolean>;
  pause(packageName: string): Promise<boolean>;
  next(packageName: string): Promise<boolean>;
  previous(packageName: string): Promise<boolean>;
  stop(packageName: string): Promise<boolean>;
  /** Returns false when no active session matches the package. */
  performAction(packageName: string, action: MediaAction): Promise<boolean>;
}

export interface IContact {
  id: string;
  name: string | null;
  phoneNumbers: string[];
}

export interface ICommunication {
  /** Searches by a part of the name or number. Needs the permission READ_CONTACTS. */
  searchContacts(query: string): Promise<IContact[]>;
}

export interface IFileInfo {
  name: string;
  path: string;
  isFolder: boolean;
  /** In bytes. */
  size: number;
  /** Milliseconds, as in `new Date(modifiedAt)`. */
  modifiedAt: number;
}

export type FileOperation = 'createFolder' | 'copy' | 'move' | 'delete';

/**
 * The user's files. A path looks like 'Download/notes.txt', or is the `path` of an IFileInfo.
 * Needs the permission MANAGE_EXTERNAL_STORAGE ("All files access").
 */
export interface IFile {
  /** Lists the main folder when `path` is left out. */
  list(path?: string): Promise<IFileInfo[]>;
  /** Returns the text of a file of at most 1 MB. */
  read(path: string): Promise<string>;
  /** Replaces the old text, or adds to it when `append` is true. */
  write(path: string, text: string, append?: boolean): Promise<boolean>;
  /** Creates missing parent directories. An existing folder also counts as success. */
  createFolder(path: string): Promise<boolean>;
  /** Copies a file or folder to a new destination, including the destination name. */
  copy(path: string, target: string): Promise<boolean>;
  /** Moves or renames a file or folder to a new destination. */
  move(path: string, target: string): Promise<boolean>;
  /** Deletes a file or an empty folder. */
  delete(path: string): Promise<boolean>;
  /**
   * 'copy' and 'move' need a `target`, and never replace an existing file.
   * 'delete' only deletes a folder when it is empty.
   */
  manage(operation: FileOperation, path: string, target?: string): Promise<boolean>;
}

export interface IGlobalActions {
  back(): Promise<boolean>;
  home(): Promise<boolean>;
  recents(): Promise<boolean>;
  notifications(): Promise<boolean>;
  quickSettings(): Promise<boolean>;
  powerDialog(): Promise<boolean>;
  toggleSplitScreen(): Promise<boolean>;
  lockScreen(): Promise<boolean>;
  takeScreenshot(): Promise<boolean>;
}

/**
 * Actions return true, or false when Android did not do them. When something is wrong, a method
 * throws an error with a `code`, such as SERVICE_NOT_CONNECTED, and a `message`.
 */
export interface IAccessibilityKit {
  globalAction: IGlobalActions;
  sayHello(): Promise<string>;
  service: IService;
  cursor: ICursor;
  keyboard: IKeyboard;
  perception: IPerception;
  optimizedScreenshotInteraction: IOptimizedScreenshotInteraction;
  app: IApp;
  device: IDevice;
  notification: INotification;
  media: IMedia;
  communication: ICommunication;
  file: IFile;
}


// https://reactnative.dev/docs/turbo-native-modules-introduction?language=typescript&platforms=android&android-language=kotlin
// https://developer.android.com/guide/topics/ui/accessibility/service
