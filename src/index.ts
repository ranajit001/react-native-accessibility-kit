import NativeAccessibilityKit from './NativeAccessibilityKit';
import type { IAccessibilityKit } from './types';


export function createAccessibilityKit(): IAccessibilityKit {

    return{
        sayHello: () => NativeAccessibilityKit.sayHello(),
        isServiceEnabled: ()=> NativeAccessibilityKit.isServiceEnabled(),
        openAccessibilitySettings:()=> NativeAccessibilityKit.openAccessibilitySettings(),

     action: {
      click: (x, y) => NativeAccessibilityKit.click(x, y),
      type: (text) => NativeAccessibilityKit.type(text),
      swipe: (x1, y1, x2, y2) => NativeAccessibilityKit.swipe(x1, y1, x2, y2),
      globalAction: (action) => NativeAccessibilityKit.globalAction(action),
    },
        perception: {
      getElements: () => NativeAccessibilityKit.getElements(),
    },
        capture: {
      takeScreenshot: () => NativeAccessibilityKit.takeScreenshot(),
    },
    }
}