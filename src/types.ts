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

export interface IAction {
  click(x: number, y: number): Promise<boolean>;
  type(text: string): Promise<boolean>;
  swipe(x1: number, y1: number, x2: number, y2: number): Promise<boolean>;
}

export interface ICapture {
  screenshot(): Promise<string>;
}

export interface IPerception {
  getElements(): Promise<IScreenNode[]>;
}

export interface IAccessibilityKit {
  action: IAction;
  capture: ICapture;
  perception: IPerception;
  /** True when the user has turned the service on in Settings > Accessibility. */
  isServiceEnabled(): Promise<boolean>;
  /** Opens the system Accessibility settings so the user can turn the service on. */
  openAccessibilitySettings(): Promise<void>;
}
