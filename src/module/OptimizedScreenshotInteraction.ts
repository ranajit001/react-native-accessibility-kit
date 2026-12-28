import { Dimensions } from 'react-native';
import NativeAccessibilityKit from '../NativeAccessibilityKit';
import type { IOptimizedScreenshotInteraction, ScreenshotOptions } from '../types';

function getScreenPixels() {
  const screen = Dimensions.get('screen');
  const width = Math.round(screen.width * screen.scale);
  const height = Math.round(screen.height * screen.scale);
  if (![width, height].every(size => Number.isSafeInteger(size) && size > 0)) {
    throw new Error('Screen dimensions unavailable.');
  }
  return { width, height };
}

export class OptimizedScreenshotInteraction implements IOptimizedScreenshotInteraction {
  async takeConfigurableScreenshot({ resolutionScale = 0.5, quality = 70, format = 'webp' }: ScreenshotOptions = {}) {
    if (!Number.isFinite(resolutionScale) || resolutionScale <= 0 || resolutionScale > 1) {
      throw new RangeError('resolutionScale must be greater than 0 and at most 1.');
    }
    if (!Number.isInteger(quality) || quality < 0 || quality > 100) {
      throw new RangeError('Screenshot quality must be an integer from 0 to 100.');
    }
    if (!['webp', 'jpeg', 'png'].includes(format)) {
      throw new TypeError('Screenshot format must be webp, jpeg or png.');
    }

    // A null limit preserves the original bitmap without resizing.
    if (resolutionScale === 1) return NativeAccessibilityKit.takeScreenshot(format, quality, null);

    const { width, height } = getScreenPixels();
    const maxDimension = Math.max(1, Math.round(Math.max(width, height) * resolutionScale));
    return NativeAccessibilityKit.takeScreenshot(format, quality, maxDimension);
  }

  async clickByScreenRatio(xRatio: number, yRatio: number) {
    if (![xRatio, yRatio].every(value => Number.isFinite(value) && value >= 0 && value <= 1)) {
      throw new RangeError('Screen ratios must be numbers between 0 and 1 inclusive.');
    }

    const { width, height } = getScreenPixels();
    // A coordinate of 1 maps to the last pixel on that axis.
    const pixelX = Math.min(Math.floor(xRatio * width), width - 1);
    const pixelY = Math.min(Math.floor(yRatio * height), height - 1);
    return NativeAccessibilityKit.tap(pixelX, pixelY);
  }
}
