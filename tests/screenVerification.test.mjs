// Run with Node 24: npm run build && node --test tests/screenVerification.test.mjs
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
const { waitForVerifiedScreen } = createAccessibilityKit().perception;

function run(verify, timeoutMs = 1000) {
  return waitForVerifiedScreen({ packageName: 'my.app', expected: 'Search box', verify, timeoutMs });
}

test.beforeEach(() => {
  native.getStableScreenToken = async () => 'window:1';
  native.takeScreenshot = async () => 'file:///cache/verification.webp';
  native.readAndDeleteScreenshot = async () => 'data:image/webp;base64,AA==';
});

test('a quiet loading screen must pass a later AI check', async () => {
  let calls = 0;
  assert.equal(await run(async ({ expected, imageDataUrl }) => {
    assert.equal(expected, 'Search box');
    assert.match(imageDataUrl, /^data:image\/webp/);
    return ++calls === 1 ? 'waiting' : 'ready';
  }), true);
  assert.equal(calls, 2);
});

test('check an already-open screen on the first observation', async () => {
  let calls = 0;
  assert.equal(await run(async () => {
    calls++;
    return 'ready';
  }), true);
  assert.equal(calls, 1);
});

test('do not share images from unstable or unexpected windows', async () => {
  const tokens = [null, 'A', 'B', 'B', 'B', 'B'];
  native.getStableScreenToken = async () => tokens.shift();
  let captures = 0;
  native.takeScreenshot = async () => String(++captures);
  native.readAndDeleteScreenshot = async uri => uri;
  assert.equal(await run(async ({ imageDataUrl }) => {
    assert.equal(imageDataUrl, '2');
    return 'ready';
  }), true);
});

test('discard ready when the screen changed during the request', async () => {
  let screen = 'A';
  native.getStableScreenToken = async () => screen;
  assert.equal(await run(async () => {
    if (screen === 'B') return 'wrong_screen';
    screen = 'B';
    return 'ready';
  }), false);
});

test('never treat unrecognized responses or a timeout as success', async () => {
  assert.equal(await run(async () => 'yes'), false);
  let requestSignal;
  assert.equal(await run(({ signal }) => {
    requestSignal = signal;
    return new Promise(() => {});
  }, 30), false);
  assert.equal(requestSignal.aborted, true);
});

test('limit model checks and propagate errors', async () => {
  let calls = 0;
  assert.equal(await run(async () => {
    calls++;
    return 'waiting';
  }), false);
  assert.equal(calls, 3);
  await assert.rejects(run(async () => { throw new Error('offline'); }), /offline/);
});

test('ordinary screenshots and ratio clicks send the right values to Android', async () => {
  native.takeScreenshot = async (...args) => args;
  native.tap = async (...args) => args;
  const screen = createAccessibilityKit().optimizedScreenshotInteraction;
  assert.deepEqual(await screen.takeConfigurableScreenshot(), ['webp', 70, 1200]);
  assert.deepEqual(await screen.takeConfigurableScreenshot({ resolutionScale: 1 }), ['webp', 70, null]);
  assert.deepEqual(await screen.clickByScreenRatio(0.5, 0.75), [540, 1800]);
});

test('verification uses the public capture method and cleans up only its own file', async () => {
  const kit = createAccessibilityKit();
  const captures = [];
  const removed = [];
  native.takeScreenshot = async (...args) => {
    captures.push(args);
    return 'file:///cache/image-' + captures.length;
  };
  native.readAndDeleteScreenshot = async uri => {
    removed.push(uri);
    return 'data:image/jpeg;base64,AA==';
  };
  const screen = kit.optimizedScreenshotInteraction;
  const original = screen.takeConfigurableScreenshot;
  const ordinaryUri = await original();
  const options = { resolutionScale: 0.25, quality: 60, format: 'jpeg' };
  let calls = 0;
  screen.takeConfigurableScreenshot = input => {
    calls++;
    assert.equal(input, options);
    return original(input);
  };
  const ok = await kit.perception.waitForVerifiedScreen({
    packageName: 'my.app', expected: 'Search box', screenshot: options,
    verify: async () => 'ready',
  });
  assert.equal(ok, true);
  assert.equal(calls, 1);
  assert.deepEqual(captures, [['webp', 70, 1200], ['jpeg', 60, 600]]);
  assert.equal(ordinaryUri, 'file:///cache/image-1');
  assert.deepEqual(removed, ['file:///cache/image-2']);
});
