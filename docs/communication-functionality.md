# Communication functionality

Use `kit.communication.searchContacts(query)` to find saved phone numbers by name or number. The module exposes one read-only method. It cannot create contacts, place calls or send messages.

## Setup

Add the following line inside `<manifest>`, above `<application>`, in your app's `android/app/src/main/AndroidManifest.xml`. Rebuild the Android app after editing the manifest.

```xml
<uses-permission android:name="android.permission.READ_CONTACTS" />
```

Create the kit once. Ask for contact access when the user chooses to search their contacts. Explain why your app needs the permission before showing the Android prompt.

```ts
import { PermissionsAndroid } from 'react-native';
import { createAccessibilityKit } from 'react-native-accessibility-kit';
import type { IContact } from 'react-native-accessibility-kit';

const kit = createAccessibilityKit();

async function requestContactAccess(): Promise<boolean> {
  const permission = PermissionsAndroid.PERMISSIONS.READ_CONTACTS;
  if (await PermissionsAndroid.check(permission)) return true;

  const result = await PermissionsAndroid.request(permission);
  return result === PermissionsAndroid.RESULTS.GRANTED;
}
```

The service-based bridge also expects the accessibility service to be connected. Contact access and accessibility access are separate. See the [package setup](../README.md#quick-start) and [optional permissions](needed-permissions.md).

## Search by name or number

**Signature** `kit.communication.searchContacts(query: string): Promise<IContact[]>`

Pass a nonblank string. Android's Contacts Provider decides which names and phone numbers match. Keep phone numbers as strings to preserve leading zeros and the `+` prefix. An empty query cannot be used to list every contact.

The examples share the setup above. Use this function in a search button handler.

```ts
async function findContacts(input: string): Promise<IContact[]> {
  const query = input.trim();
  if (!query) throw new Error('Enter a name or phone number.');
  if (!(await kit.service.isConnected())) {
    throw new Error('Connect the accessibility service before searching.');
  }
  if (!(await requestContactAccess())) {
    throw new Error('Contact access was declined.');
  }
  return kit.communication.searchContacts(query);
}
```

### Find a person by name

```ts
const matches = await findContacts('Rahul');
const labels = matches.map(contact => contact.name ?? 'Unnamed contact');
```

### Look up a phone number

```ts
const matches = await findContacts('5550100');
if (matches.length === 0) {
  console.log('No matching contacts');
}
```

A successful search with no matching contacts returns an empty array. A rejected Promise indicates a failure. Show those states separately in the UI.

## Understanding the result

Each person appears once, with their matching numbers in `phoneNumbers`. A search by name returns all of the person's numbers. A search by number can return only the numbers that match.

```json
[
  { "id": "101", "name": "Rahul Das", "phoneNumbers": ["5550100", "5550101"] }
]
```

### Build a number picker

```ts
async function numberChoices(query: string) {
  const matches = await findContacts(query);
  return matches.flatMap(contact =>
    contact.phoneNumbers.map(number => ({
      contactId: contact.id,
      label: contact.name ?? 'Unnamed contact',
      number,
    })),
  );
}
```

Let the user choose a number when several match. Avoid logging names or phone numbers.

## Errors

| Code | What to check |
| --- | --- |
| `SERVICE_NOT_CONNECTED` | The accessibility service is off or not connected yet. |
| `PERMISSION_REQUIRED` | `READ_CONTACTS` is missing from the manifest, or the user has not allowed it. |
| `CONTACTS_ERROR` | The query was blank, or Android reported a problem. Read the `message`. |

## How Android processes the search

1. The [TypeScript wrapper](../src/module/Communication.ts) forwards the query to the native module.
2. Kotlin rejects blank queries and checks `READ_CONTACTS`.
3. `contentResolver.query()` requests the contact ID, display name and phone number, sorted by display name.
4. Each call to `rows.moveToNext()` selects another matching phone row. Rows with the same contact ID are the same person, so Kotlin adds the number to that contact.
5. The `use` block closes the database cursor. `toJsArray` turns the contacts into the array that TypeScript receives.

[Back to README](../README.md)
