import assert from 'node:assert/strict';
import { registerHooks } from 'node:module';
import test from 'node:test';

registerHooks({
  resolve(specifier, context, next) {
    if (specifier === 'react-native') {
      return {
        shortCircuit: true,
        url: 'data:text/javascript,export const native = {}, Dimensions = {}, TurboModuleRegistry = {getEnforcing: () => native}',
      };
    }
    return next(specifier.startsWith('.') && !specifier.endsWith('.js') ? specifier + '.js' : specifier, context);
  },
});

const { native } = await import('react-native');
const { createAccessibilityKit } = await import('../dist/index.js');
const kit = createAccessibilityKit();

test('each global shortcut dispatches its Android action once', async () => {
  const calls = [];
  native.globalAction = async action => { calls.push(action); return true; };
  const shortcuts = [
    kit.globalAction.back, kit.globalAction.home, kit.globalAction.recents, kit.globalAction.notifications, kit.globalAction.quickSettings,
    kit.globalAction.powerDialog, kit.globalAction.toggleSplitScreen, kit.globalAction.lockScreen, kit.globalAction.takeScreenshot,
  ];
  for (const shortcut of shortcuts) assert.equal(await shortcut(), true);
  assert.equal(typeof kit.globalAction, 'object');
  assert.deepEqual(calls, [1, 2, 3, 4, 5, 6, 7, 8, 9]);
});

test('shortcuts preserve false results and native errors', async () => {
  native.globalAction = async () => false;
  assert.equal(await kit.globalAction.toggleSplitScreen(), false);
  native.globalAction = async () => { throw new Error('Service disconnected'); };
  await assert.rejects(kit.globalAction.back(), /Service disconnected/);
});
