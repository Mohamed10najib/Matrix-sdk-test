import type { TurboModule } from 'react-native';
import { TurboModuleRegistry } from 'react-native';

export interface Spec extends TurboModule {
  // Synchronous methods
  add(a: number, b: number): number;
  multiply(a: number, b: number): number;
  
  // Async method (returns Promise)
  calculateFactorial(n: number): Promise<number>;
  
  // String method
  greet(name: string): string;
}

export default TurboModuleRegistry.getEnforcing<Spec>('MathModule');