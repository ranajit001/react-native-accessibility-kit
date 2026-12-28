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
const { media } = createAccessibilityKit();

test('media shortcuts send the selected package and action exactly once', async () => {
  const calls = [];
  native.performMediaAction = async (...args) => {
    calls.push(args);
    return true;
  };
  const player = 'com.example.player';
  const actions = ['play', 'pause', 'next', 'previous', 'stop'];
  for (const action of actions) {
    assert.equal(await media[action](player), true);
  }
  assert.deepEqual(calls, actions.map(action => [player, action]));
});

test('media shortcuts preserve missing sessions and permission failures', async () => {
  native.performMediaAction = async () => false;
  assert.equal(await media.play('missing'), false);
  native.performMediaAction = async () => { throw new Error('PERMISSION_REQUIRED'); };
  await assert.rejects(media.pause('player'), /PERMISSION_REQUIRED/);
});
