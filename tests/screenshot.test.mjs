// Run with Node 24: npm run build && node --test tests/screenshot.test.mjs
import { registerHooks } from 'node:module';
import assert from 'node:assert/strict';
import test from 'node:test';

const native = {};
globalThis.nativeKitMock = native;
registerHooks({
  resolve(specifier, context, next) {
    if (specifier === 'react-native') {
      return {
        shortCircuit: true,
        url: 'data:text/javascript,export const TurboModuleRegistry={getEnforcing:()=>globalThis.nativeKitMock}, Dimensions={get:()=>({width:360,height:800,scale:3})}',
      };
    }
    // The compiled files import each other without '.js', which Node needs.
    const isOurFile = specifier.startsWith('.') && !specifier.endsWith('.js');
    return next(isOurFile ? specifier + '.js' : specifier, context);
  },
});

const { createAccessibilityKit } = await import('../dist/index.js');

test('ordinary screenshots and ratio clicks send the right values to Android', async () => {
  native.takeScreenshot = async (...args) => args;
  native.tap = async (...args) => args;
  const screen = createAccessibilityKit().optimizedScreenshotInteraction;
  assert.deepEqual(await screen.takeConfigurableScreenshot(), ['webp', 70, 1200]);
  assert.deepEqual(await screen.takeConfigurableScreenshot({ resolutionScale: 1 }), ['webp', 70, null]);
  assert.deepEqual(await screen.clickByScreenRatio(0.5, 0.75), [540, 1800]);
});
