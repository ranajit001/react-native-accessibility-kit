# Try the kit in a React Native app

Follow the [quick start](../README.md#quick-start), then use this example in a test app's `App.tsx`. Enable accessibility and return to the app. Press **Read this screen** to inspect the active window. **Press the counter** uses the label of the green button to find and click it.

Tap the text field before pressing **Replace focused text**. The keyboard method replaces the contents of whichever input has focus. **Go home** leaves the test app.

```tsx
import { useState } from 'react';
import { Button, StyleSheet, Text, TextInput, View } from 'react-native';
import {
  createAccessibilityKit,
  type IScreenTreeNode,
} from 'react-native-accessibility-kit';

const kit = createAccessibilityKit();

/** Finds the first item that passes the test, anywhere in the tree. */
function findNode(
  nodes: IScreenTreeNode[],
  test: (node: IScreenTreeNode) => boolean,
): IScreenTreeNode | null {
  for (const node of nodes) {
    if (test(node)) return node;
    const inside = findNode(node.children, test);
    if (inside) return inside;
  }
  return null;
}

async function turnOn() {
  if (await kit.service.isServiceEnabled()) return 'The service is enabled';
  await kit.service.openAccessibilitySettings();
  return 'Turn the service on, then come back';
}

async function readScreen() {
  const { packageName, nodes } = await kit.perception.getScreenTree();
  return `${packageName} shows ${nodes.length} top-level items`;
}

async function pressCounter() {
  const { nodes } = await kit.perception.getScreenTree();
  const counter = findNode(nodes, node => /^count \d+$/i.test(node.text ?? node.contentDescription ?? ''));
  return counter
    ? `Pressed: ${await kit.perception.clickNode(counter.id)}`
    : 'Counter not found';
}

async function writeText() {
  return (await kit.keyboard.type('Hello')) ? 'Text replaced' : 'Select the input first';
}

async function goHome() {
  return (await kit.globalAction.home()) ? 'Home requested' : 'Home failed';
}

export default function App() {
  const [result, setResult] = useState('Press "1. Turn on" first');
  const [count, setCount] = useState(0);
  const [text, setText] = useState('');

  const run = async (task: () => Promise<string>) => {
    try {
      setResult(await task());
    } catch (error) {
      setResult(`Error: ${(error as Error).message}`);
    }
  };

  return (
    <View style={styles.screen}>
      <Text style={styles.result}>{result}</Text>

      <Button title="1. Turn on" onPress={() => run(turnOn)} />
      <Button title="2. Read this screen" onPress={() => run(readScreen)} />
      <Button title="3. Press the counter" onPress={() => run(pressCounter)} />
      <Button title="4. Replace focused text" onPress={() => run(writeText)} />
      <Button title="5. Go home" onPress={() => run(goHome)} />

      <Button
        title={`Count ${count}`}
        color="green"
        onPress={() => setCount(count + 1)}
      />
      <TextInput
        showSoftInputOnFocus={false}
        style={styles.input}
        value={text}
        onChangeText={setText}
        placeholder="Text goes here"
        placeholderTextColor="#888"
      />
    </View>
  );
}

const styles = StyleSheet.create({
  screen: { flex: 1, gap: 12, padding: 20, paddingTop: 70, backgroundColor: '#fff' },
  result: { fontSize: 16, color: '#111' },
  input: { borderWidth: 1, padding: 10, color: '#111' },
});
```

## More examples

**Turn a switch on, but only if it is off**

```ts
async function turnSwitchOn() {
  const { nodes } = await kit.perception.getScreenTree();
  const item = findNode(nodes, node => node.checked !== null);
  if (!item) return false;
  return item.checked || kit.perception.clickNode(item.id);
}
```

**Scroll down once if the current screen contains a scrollable item**

```ts
async function scrollOnce() {
  const { nodes } = await kit.perception.getScreenTree();
  if (!findNode(nodes, node => node.scrollable)) return false;
  return kit.cursor.scrollDown();
}
```

**Open an app when the home screen is already visible**

```ts
async function openFromHome(name: string) {
  const { nodes } = await kit.perception.getScreenTree();
  const icon = findNode(
    nodes,
    node => node.text === name || node.contentDescription === name,
  );
  return icon ? kit.perception.clickNode(icon.id) : false;
}
```
