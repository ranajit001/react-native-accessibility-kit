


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
  swipe(x1: number, y1: number, x2: number, y2: number): Promise<boolean>;
  /** Performs a system action, such as going to the home screen. */
  globalAction(action: GlobalAction): Promise<boolean>;
}

export interface ICapture {
  takeScreenshot(): Promise<string>;
}

export interface IPerception {
  getElements(): Promise<IScreenNode[]>;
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