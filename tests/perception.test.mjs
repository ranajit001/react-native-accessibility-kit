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
const { perception } = createAccessibilityKit();

test('perception preserves nested screen pixels and passes only the selected ID to clickNode', async () => {
  const label = {
    id: 17, text: 'Wi-Fi', clickable: false, children: [],
    bounds: { left: 40, top: 100, right: 200, bottom: 180 }, x: 120, y: 140,
  };
  native.getScreenTree = async () => ({
    packageName: 'com.example.settings',
    nodes: [{ id: 18, clickable: true, children: [label] }],
  });
  const calls = [];
  native.clickNode = async (...args) => {
    calls.push(args);
    return true;
  };

  const { nodes } = await perception.getScreenTree();
  const wifi = nodes[0].children[0];
  assert.deepEqual(wifi, label);
  assert.equal(await perception.clickNode(wifi.id), true);
  assert.deepEqual(calls, [[17]]);
});

test('an unavailable node returns false without a fallback tap, and service errors propagate', async () => {
  native.clickNode = async () => false;
  native.tap = () => assert.fail('clickNode must not tap an old position');
  assert.equal(await perception.clickNode(17), false);
  native.clickNode = async () => { throw new Error('SERVICE_NOT_CONNECTED'); };
  await assert.rejects(perception.clickNode(17), /SERVICE_NOT_CONNECTED/);
});
