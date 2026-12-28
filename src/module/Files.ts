import NativeAccessibilityKit from '../NativeAccessibilityKit';
import type { FileOperation, IFile } from '../types';

export class Files implements IFile {
  list(path = '') {
    return NativeAccessibilityKit.listFiles(path);
  }

  read(path: string) {
    return NativeAccessibilityKit.readFile(path);
  }

  write(path: string, text: string, append = false) {
    return NativeAccessibilityKit.writeFile(path, text, append);
  }

  createFolder(path: string) {
    return NativeAccessibilityKit.manageFile('createFolder', path, null);
  }

  copy(path: string, target: string) {
    return NativeAccessibilityKit.manageFile('copy', path, target);
  }

  move(path: string, target: string) {
    return NativeAccessibilityKit.manageFile('move', path, target);
  }

  delete(path: string) {
    return NativeAccessibilityKit.manageFile('delete', path, null);
  }

  manage(operation: FileOperation, path: string, target?: string) {
    return NativeAccessibilityKit.manageFile(operation, path, target ?? null);
  }
}
