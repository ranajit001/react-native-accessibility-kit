// Run after npm run build with Node 24.
import assert from 'node:assert/strict';
import { registerHooks } from 'node:module';
import test from 'node:test';

registerHooks({
  resolve(specifier, context, next) {
    if (specifier === '../NativeAccessibilityKit') {
      return { shortCircuit: true, url: 'data:text/javascript,export default { manageFile: async () => true }' };
    }
    return next(specifier, context);
  },
});

const { Files } = await import('../dist/module/Files.js');
const { default: native } = await import('../NativeAccessibilityKit');
const file = new Files();

test('file shortcuts forward the operation, source and optional destination', async t => {
  const manage = t.mock.method(native, 'manageFile');
  await file.createFolder('Download/Notes');
  await file.copy('Download/a.txt', 'Download/b.txt');
  await file.move('Download/b.txt', 'Download/c.txt');
  await file.delete('Download/c.txt');
  await file.manage('delete', 'Download/a.txt');
  assert.deepEqual(manage.mock.calls.map(call => call.arguments), [
    ['createFolder', 'Download/Notes', null],
    ['copy', 'Download/a.txt', 'Download/b.txt'],
    ['move', 'Download/b.txt', 'Download/c.txt'],
    ['delete', 'Download/c.txt', null],
    ['delete', 'Download/a.txt', null],
  ]);
});

test('shortcuts preserve native failures', async () => {
  native.manageFile = async () => false;
  assert.equal(await file.move('a', 'b'), false);
  native.manageFile = async () => { throw new Error('Permission required'); };
  await assert.rejects(file.delete('a'), /Permission required/);
});
