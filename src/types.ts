


  // IAccessibilityKit,
  // IAction,
  // ICapture,
  // IPerception,








export interface IBounds {
  left: number;
  top: number;
  right: number;
  bottom: number;
}

export interface IScreenNode {
  text: string | null;
  bounds: IBounds;
  clickable: boolean;
}

/**
 * System-level global actions.
 */
export type GlobalAction =
  | 'home'
  | 'back'
  | 'recents'
  | 'notifications'
  | 'quickSettings'
  | 'powerDialog';

export interface IAction {
  click(x: number, y: number): Promise<boolean>;
  type(text: string): Promise<boolean>;
  /**
   * Presses an item from the latest screen tree, or the clickable item around it.
   * Returns false when the item is gone, has changed, or cannot be clicked.
   */
  clickNode(id: number): Promise<boolean>;
  /**
   * Writes text straight into an input from the latest screen tree, replacing its text.
   * Returns false when the item is gone or is not an input.
   */
  typeInto(id: number, text: string): Promise<boolean>;
  /** Holds a finger at (x, y) long enough to count as a long press. */
  longPress(x: number, y: number): Promise<boolean>;
  /** Presses Enter/Search/Send in the selected input. Needs Android 11 or newer. */
  pressEnter(): Promise<boolean>;
  /** `durationMs` is 300 when left out. A slower swipe scrolls more exactly. */
  swipe(
    x1: number,
    y1: number,
    x2: number,
    y2: number,
    durationMs?: number,
  ): Promise<boolean>;
  /** Performs a system action, such as going to the home screen. */
  globalAction(action: GlobalAction): Promise<boolean>;
}

export interface ICapture {
  takeScreenshot(): Promise<string>;
}

/** One item in the screen tree, with the items inside it in `children`. */
export interface IScreenTreeNode extends IScreenNode {
  /** Use it with `clickNode` and `typeInto`. Valid until the next `getScreenTree()`. */
  id: number;
  /** Android class without its package, such as 'Button' or 'EditText'. */
  type: string;
  /** Hidden label for screen readers. Icons often have this instead of text. */
  contentDescription: string | null;
  /** Grey example text of an input. When the input is empty, `text` is null. */
  hint: string | null;
  /** True or false for switches and checkboxes, null for everything else. */
  checked: boolean | null;
  /** False when the item is greyed out. */
  enabled: boolean;
  editable: boolean;
  scrollable: boolean;
  children: IScreenTreeNode[];
}

export interface IScreenTree {
  /** The app on screen, such as 'com.whatsapp'. */
  packageName: string | null;
  nodes: IScreenTreeNode[];
}

export interface IPerception {
  /** Returns the visible items as a tree. Containers that carry no information are skipped. */
  getScreenTree(): Promise<IScreenTree>;
  /**
   * Waits until the screen has changed and stopped changing, or the time runs out.
   * Returns false when nothing changed. Call it right after an action.
   * `timeoutMs` is 3000 (3 seconds) when left out.
   */
  waitForChange(timeoutMs?: number): Promise<boolean>;
}

export interface IAccessibilityKit {
  action: IAction;
  capture: ICapture;
  perception: IPerception;
  /** Returns a greeting from Kotlin. Useful to check that the native module is connected. */
  sayHello(): Promise<string>;
  /** True when the user has turned the service on in Settings > Accessibility. */
  isServiceEnabled(): Promise<boolean>;
  /** Opens the system Accessibility settings so the user can turn the service on. */
  openAccessibilitySettings(): Promise<void>;
}


// https://reactnative.dev/docs/turbo-native-modules-introduction?language=typescript&platforms=android&android-language=kotlin
// https://developer.android.com/guide/topics/ui/accessibility/service