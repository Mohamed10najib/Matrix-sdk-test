import type { TurboModule } from 'react-native';
import { TurboModuleRegistry } from 'react-native';

export interface Spec extends TurboModule {
  login(homeserver: string, username: string, password: string): Promise<string>;
  restoreSession(sessionData: string): Promise<boolean>;
  logout(): Promise<void>;
  startSync(): Promise<void>;
  stopSync(): Promise<void>;
  
  // CHANGED: Made async to prevent UI thread blocking
  getSyncState(): Promise<string>;
  
  sendMessage(roomId: string, message: string): Promise<string>;
  createDirectRoom(userId: string): Promise<string>;
  
  // CHANGED: Made async to prevent UI thread blocking
  getRoom(roomId: string): Promise<string>;
  
  getMessages(roomId: string, limit: number): Promise<string>;
  loadMoreMessages(roomId: string, limit: number): Promise<string>;
  
  // CHANGED: Made async to prevent UI thread blocking
  isRoomEncrypted(roomId: string): Promise<boolean>;
  
  exportKeys(passphrase: string): Promise<string>;
  importKeys(keys: string, passphrase: string): Promise<void>;
}

export default TurboModuleRegistry.getEnforcing<Spec>('MatrixModule');