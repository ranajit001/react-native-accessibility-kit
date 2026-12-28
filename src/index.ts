import NativeAccessibilityKit from './NativeAccessibilityKit';
import { Apps } from './module/Apps';
import { Communication } from './module/Communication';
import { Cursor } from './module/Cursor';
import { Device } from './module/Device';
import { Files } from './module/Files';
import { GlobalActions } from './module/GlobalActions';
import { Keyboard } from './module/Keyboard';
import { Media } from './module/Media';
import { Notifications } from './module/Notifications';
import { OptimizedScreenshotInteraction } from './module/OptimizedScreenshotInteraction';
import { Perception } from './module/Perception';
import { Service } from './module/Service';
import type { IAccessibilityKit } from './types';

export { GlobalAction } from './types';
export type * from './types';

/** Links every module of the kit. */
export function createAccessibilityKit(): IAccessibilityKit {
  return {
    globalAction: new GlobalActions(),
    sayHello: () => NativeAccessibilityKit.sayHello(),
    service: new Service(),
    cursor: new Cursor(),
    keyboard: new Keyboard(),
    perception: new Perception(),
    optimizedScreenshotInteraction: new OptimizedScreenshotInteraction(),
    app: new Apps(),
    device: new Device(),
    notification: new Notifications(),
    media: new Media(),
    communication: new Communication(),
    file: new Files(),
  };
}
