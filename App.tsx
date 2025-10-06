import React, { useState } from 'react';
import {
  SafeAreaView,
  StyleSheet,
  Text,
  TouchableOpacity,
  View,
  ScrollView,
  StatusBar,
  TextInput,
  Alert,
} from 'react-native';
import NativeMathModule from './src/specs/NativeMathModule';
import NativeMatrixModule from './src/specs/NativeMatrixModule';

function App(): React.JSX.Element {
  const [result, setResult] = useState<string>('Tap a button to test');
  const [showMatrix, setShowMatrix] = useState(false);
  
  // Matrix fields
  const [homeserver, setHomeserver] = useState('https://matrix.karaz.org');
  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [roomId, setRoomId] = useState('');
  const [message, setMessage] = useState('');

  // Math Module Tests
  const testAdd = () => {
    try {
      const sum = NativeMathModule.add(15, 27);
      setResult(`Add: 15 + 27 = ${sum}`);
    } catch (error) {
      setResult(`Error: ${error}`);
    }
  };

  const testMultiply = () => {
    try {
      const product = NativeMathModule.multiply(8, 9);
      setResult(`Multiply: 8 × 9 = ${product}`);
    } catch (error) {
      setResult(`Error: ${error}`);
    }
  };

  const testGreet = () => {
    try {
      const greeting = NativeMathModule.greet('TurboModule');
      setResult(`${greeting}`);
    } catch (error) {
      setResult(`Error: ${error}`);
    }
  };

  // Matrix Module Tests
  const testMatrixLogin = async () => {
    if (!username || !password) {
      Alert.alert('Error', 'Please enter username and password');
      return;
    }
    
    try {
      setResult('Logging in...');
      const sessionData = await NativeMatrixModule.login(homeserver, username, password);
      setResult(`Login successful!\n${sessionData}`);
    } catch (error: any) {
      setResult(`Login failed: ${error.message}`);
    }
  };

  const testGetSyncState = async () => {
    try {
      const state = await NativeMatrixModule.getSyncState();
      setResult(`Sync State:\n${state}`);
    } catch (error: any) {
      setResult(`Error: ${error.message}`);
    }
  };

  const testSendMessage = async () => {
    if (!roomId || !message) {
      Alert.alert('Error', 'Please enter room ID and message');
      return;
    }
    
    try {
      setResult('Sending message...');
      const eventId = await NativeMatrixModule.sendMessage(roomId, message);
      setResult(`Message sent!\nEvent ID: ${eventId}`);
      setMessage('');
    } catch (error: any) {
      setResult(`Send failed: ${error.message}`);
    }
  };

  const testGetMessages = async () => {
    if (!roomId) {
      Alert.alert('Error', 'Please enter room ID');
      return;
    }
    
    try {
      setResult('Loading messages...');
      const messages = await NativeMatrixModule.getMessages(roomId, 10);
      setResult(`Messages:\n${messages}`);
    } catch (error: any) {
      setResult(`Error: ${error.message}`);
    }
  };

  const testLogout = async () => {
    try {
      await NativeMatrixModule.logout();
      setResult('Logged out successfully');
    } catch (error: any) {
      setResult(`Logout failed: ${error.message}`);
    }
  };

  return (
    <SafeAreaView style={styles.container}>
      <StatusBar barStyle="dark-content" backgroundColor="#f5f5f5" />
      <ScrollView contentContainerStyle={styles.scrollContent}>
        <View style={styles.header}>
          <Text style={styles.title}>TurboModule Test</Text>
          <View style={styles.toggleContainer}>
            <TouchableOpacity
              style={[styles.toggleButton, !showMatrix && styles.toggleButtonActive]}
              onPress={() => setShowMatrix(false)}>
              <Text style={[styles.toggleText, !showMatrix && styles.toggleTextActive]}>
                Math
              </Text>
            </TouchableOpacity>
            <TouchableOpacity
              style={[styles.toggleButton, showMatrix && styles.toggleButtonActive]}
              onPress={() => setShowMatrix(true)}>
              <Text style={[styles.toggleText, showMatrix && styles.toggleTextActive]}>
                Matrix
              </Text>
            </TouchableOpacity>
          </View>
        </View>

        {!showMatrix ? (
          // Math Module UI
          <View style={styles.buttonContainer}>
            <TouchableOpacity style={[styles.button, styles.blueButton]} onPress={testAdd}>
              <Text style={styles.buttonText}>Test Add</Text>
            </TouchableOpacity>
            <TouchableOpacity style={[styles.button, styles.greenButton]} onPress={testMultiply}>
              <Text style={styles.buttonText}>Test Multiply</Text>
            </TouchableOpacity>
            <TouchableOpacity style={[styles.button, styles.orangeButton]} onPress={testGreet}>
              <Text style={styles.buttonText}>Test Greet</Text>
            </TouchableOpacity>
          </View>
        ) : (
          // Matrix Module UI
          <View>
            <View style={styles.inputContainer}>
              <Text style={styles.inputLabel}>Homeserver:</Text>
              <TextInput
                style={styles.input}
                value={homeserver}
                onChangeText={setHomeserver}
                placeholder="https://matrix.org"
                autoCapitalize="none"
              />
              
              <Text style={styles.inputLabel}>Username:</Text>
              <TextInput
                style={styles.input}
                value={username}
                onChangeText={setUsername}
                placeholder="@user:matrix.org"
                autoCapitalize="none"
              />
              
              <Text style={styles.inputLabel}>Password:</Text>
              <TextInput
                style={styles.input}
                value={password}
                onChangeText={setPassword}
                placeholder="password"
                secureTextEntry
              />
            </View>

            <View style={styles.buttonContainer}>
              <TouchableOpacity style={[styles.button, styles.blueButton]} onPress={testMatrixLogin}>
                <Text style={styles.buttonText}>Login</Text>
              </TouchableOpacity>
              <TouchableOpacity style={[styles.button, styles.purpleButton]} onPress={testGetSyncState}>
                <Text style={styles.buttonText}>Get Sync State</Text>
              </TouchableOpacity>
              <TouchableOpacity style={[styles.button, styles.redButton]} onPress={testLogout}>
                <Text style={styles.buttonText}>Logout</Text>
              </TouchableOpacity>
            </View>

            <View style={styles.inputContainer}>
              <Text style={styles.inputLabel}>Room ID:</Text>
              <TextInput
                style={styles.input}
                value={roomId}
                onChangeText={setRoomId}
                placeholder="!roomid:matrix.org"
                autoCapitalize="none"
              />
              
              <Text style={styles.inputLabel}>Message:</Text>
              <TextInput
                style={styles.input}
                value={message}
                onChangeText={setMessage}
                placeholder="Hello World"
              />
            </View>

            <View style={styles.buttonContainer}>
              <TouchableOpacity style={[styles.button, styles.greenButton]} onPress={testSendMessage}>
                <Text style={styles.buttonText}>Send Message</Text>
              </TouchableOpacity>
              <TouchableOpacity style={[styles.button, styles.orangeButton]} onPress={testGetMessages}>
                <Text style={styles.buttonText}>Get Messages</Text>
              </TouchableOpacity>
            </View>
          </View>
        )}

        <View style={styles.resultContainer}>
          <Text style={styles.resultLabel}>Result:</Text>
          <ScrollView style={styles.resultScroll}>
            <Text style={styles.resultText}>{result}</Text>
          </ScrollView>
        </View>
      </ScrollView>
    </SafeAreaView>
  );
}

const styles = StyleSheet.create({
  container: {
    flex: 1,
    backgroundColor: '#f5f5f5',
  },
  scrollContent: {
    padding: 20,
  },
  header: {
    alignItems: 'center',
    marginTop: 20,
    marginBottom: 20,
  },
  title: {
    fontSize: 32,
    fontWeight: 'bold',
    color: '#333',
    marginBottom: 16,
  },
  toggleContainer: {
    flexDirection: 'row',
    backgroundColor: '#e0e0e0',
    borderRadius: 8,
    padding: 4,
  },
  toggleButton: {
    paddingVertical: 8,
    paddingHorizontal: 24,
    borderRadius: 6,
  },
  toggleButtonActive: {
    backgroundColor: '#007AFF',
  },
  toggleText: {
    fontSize: 16,
    color: '#666',
    fontWeight: '600',
  },
  toggleTextActive: {
    color: '#fff',
  },
  inputContainer: {
    marginBottom: 20,
  },
  inputLabel: {
    fontSize: 14,
    fontWeight: '600',
    color: '#333',
    marginBottom: 6,
    marginTop: 8,
  },
  input: {
    backgroundColor: '#fff',
    borderRadius: 8,
    padding: 12,
    fontSize: 16,
    borderWidth: 1,
    borderColor: '#ddd',
  },
  buttonContainer: {
    marginBottom: 20,
  },
  button: {
    borderRadius: 12,
    padding: 16,
    marginBottom: 12,
    alignItems: 'center',
    shadowColor: '#000',
    shadowOffset: { width: 0, height: 2 },
    shadowOpacity: 0.1,
    shadowRadius: 4,
    elevation: 3,
  },
  blueButton: {
    backgroundColor: '#007AFF',
  },
  greenButton: {
    backgroundColor: '#34C759',
  },
  orangeButton: {
    backgroundColor: '#FF9500',
  },
  purpleButton: {
    backgroundColor: '#AF52DE',
  },
  redButton: {
    backgroundColor: '#FF3B30',
  },
  buttonText: {
    color: '#fff',
    fontSize: 18,
    fontWeight: '600',
  },
  resultContainer: {
    backgroundColor: '#fff',
    borderRadius: 12,
    padding: 20,
    height: 400,
    shadowColor: '#000',
    shadowOffset: { width: 0, height: 2 },
    shadowOpacity: 0.1,
    shadowRadius: 4,
    elevation: 3,
  },
  resultLabel: {
    fontSize: 18,
    fontWeight: '600',
    color: '#333',
    marginBottom: 12,
  },
  resultScroll: {
    flex: 1,
  },
  resultText: {
    fontSize: 14,
    color: '#555',
    lineHeight: 20,
  },
});

export default App;