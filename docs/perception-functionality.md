# Perception

Use `kit.perception` to read the active Android window and click an item by ID.

**Setup** — The user must enable your app in Android Accessibility settings. No extra manifest entry or runtime permission is required.

## 1. getScreenTree()

`getScreenTree(): Promise<IScreenTree>` returns the app's `packageName` and a list of `nodes`. Each node can contain more items in `children`.

| [Node fields](../src/types.ts) | Meaning |
| --- | --- |
| `id` | Temporary ID for clicking |
| `type`, `text`, `contentDescription`, `hint` | Item type, text, accessibility label and placeholder |
| `bounds`, `x`, `y` | Rectangle and center in screen pixels |
| `clickable`, `enabled`, `editable`, `scrollable` | Item capabilities and state |
| `checked` | On, off or `null` for items without a checked state |

## 2. clickNode(nodeId)

`clickNode(nodeId: number): Promise<boolean>` clicks the item or its nearest clickable parent. For example, clicking the Wi-Fi label can activate the entire row.

**Use the latest ID.** Each new screen read invalidates previous IDs. A successful click returns `true`. The next screen may still be loading.

## Example

Find a label in Settings, including inside nested rows, and click it.

```ts
import { createAccessibilityKit, type IScreenTreeNode } from 'react-native-accessibility-kit';

const kit = createAccessibilityKit();

function findLabel(nodes: IScreenTreeNode[], label: string): IScreenTreeNode | undefined {
  for (const node of nodes) {
    if (node.text === label || node.contentDescription === label) return node;
    const child = findLabel(node.children, label);
    if (child) return child;
  }
  return undefined;
}

async function clickWifi() {
  if (!(await kit.service.isConnected())) return false;

  const { packageName, nodes } = await kit.perception.getScreenTree();
  if (packageName !== 'com.android.settings') return false;

  const wifi = findLabel(nodes, 'Wi-Fi');
  if (!wifi?.enabled) return false;
  return kit.perception.clickNode(wifi.id);
}
```

Adjust the package and label for your device. For a pixel tap, use [`kit.cursor.tap(wifi.x, wifi.y)`](cursor-functionality.md) while the item is still in place.

## Errors

- **`false`** — The click failed or the target changed. Read the screen again before retrying.
- **`SERVICE_NOT_CONNECTED`** — Check Accessibility settings.
- **`NO_ACTIVE_WINDOW`** — Android cannot read the current window.
- **`GET_SCREEN_TREE_ERROR` or `CLICK_NODE_ERROR`** — Check the rejected promise's error message.
