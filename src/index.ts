import NativeAccessibilityKit from './NativeAccessibilityKit';
import type { IAccessibilityKit } from './types';

export type * from './types';


export function createAccessibilityKit(): IAccessibilityKit {

    return{
        sayHello: () => NativeAccessibilityKit.sayHello(),
        isServiceEnabled: ()=> NativeAccessibilityKit.isServiceEnabled(),
        openAccessibilitySettings:()=> NativeAccessibilityKit.openAccessibilitySettings(),

     action: {
      click: (x, y) => NativeAccessibilityKit.click(x, y),
      type: (text) => NativeAccessibilityKit.type(text),
      clickNode: (id) => NativeAccessibilityKit.clickNode(id),
      typeInto: (id, text) => NativeAccessibilityKit.typeInto(id, text),
      longPress: (x, y) => NativeAccessibilityKit.longPress(x, y),
      pressEnter: () => NativeAccessibilityKit.pressEnter(),
      swipe: (x1, y1, x2, y2, durationMs = 300) =>
        NativeAccessibilityKit.swipe(x1, y1, x2, y2, durationMs),
      globalAction: (action) => NativeAccessibilityKit.globalAction(action),
    },
        perception: {
      getScreenTree: () => NativeAccessibilityKit.getScreenTree(),
      waitForChange: (timeoutMs = 3000) => NativeAccessibilityKit.waitForChange(timeoutMs),
    },
        capture: {
      takeScreenshot: () => NativeAccessibilityKit.takeScreenshot(),
    },
    }
}