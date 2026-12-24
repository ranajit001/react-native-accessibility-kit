import { TurboModuleRegistry, type TurboModule } from 'react-native';

export interface Spec extends TurboModule {
  isServiceEnabled(): Promise<boolean>;
  openAccessibilitySettings(): Promise<void>;
}

export default TurboModuleRegistry.getEnforcing<Spec>('AccessibilityKit');