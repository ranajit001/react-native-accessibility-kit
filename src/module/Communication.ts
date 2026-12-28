import NativeAccessibilityKit from '../NativeAccessibilityKit';
import type { ICommunication } from '../types';

export class Communication implements ICommunication {
  searchContacts(query: string) {
    return NativeAccessibilityKit.searchContacts(query);
  }
}
