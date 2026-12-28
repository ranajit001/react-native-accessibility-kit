# Files functionality

Use `kit.file` to browse Android's primary shared storage, read and write small text documents, and organize files and folders. The property name is singular, `file`.

**Every method in this module checks storage access**, including listing a folder. The native bridge also requires a connected accessibility service. If your app only needs a user-selected document or photo, consider Android's [Storage Access Framework](https://developer.android.com/training/data-storage/shared/documents-files) or [Photo Picker](https://developer.android.com/training/data-storage/shared/photopicker) before requesting broad access.

| Task | TypeScript call | Resolved value |
| --- | --- | --- |
| [Browse a folder](#list) | `file.list(path?)` | `IFileInfo[]` |
| [Read UTF-8 text](#read) | `file.read(path)` | `string` |
| [Create, replace or append text](#write) | `file.write(path, text, append?)` | `boolean` |
| [Create a directory](#create-a-folder) | `file.createFolder(path)` | `boolean` |
| [Copy a file or folder](#copy) | `file.copy(path, target)` | `boolean` |
| [Move or rename](#move-or-rename) | `file.move(path, target)` | `boolean` |
| [Delete a file or empty folder](#delete) | `file.delete(path)` | `boolean` |

[Setup](#setup) · [Quick example](#quick-example) · [Paths](#paths) · [Photos and videos](#photos-and-videos) · [Error handling](#error-handling)

## Setup

### 1. Declare storage access in the consuming app

In `android/app/src/main/AndroidManifest.xml`, add the declarations for the Android versions you support inside `<manifest>`, above `<application>`. Rebuild the Android app.

```xml
<!-- Android 11 and newer -->
<uses-permission android:name="android.permission.MANAGE_EXTERNAL_STORAGE" />

<!-- Android 10 and earlier -->
<uses-permission android:name="android.permission.WRITE_EXTERNAL_STORAGE" android:maxSdkVersion="29" />
```

Google Play [restricts All files access](https://support.google.com/googleplay/android-developer/answer/10467955?hl=en) to eligible core functionality and requires approval. Review eligibility before shipping. Omit these permissions if you do not use this module or otherwise need them.

### 2. Initialize the kit

Use these imports and variables for the examples below. Run the calls containing `await` inside an async function, such as a button handler.

```ts
import { Linking, PermissionsAndroid, Platform } from 'react-native';
import { createAccessibilityKit } from 'react-native-accessibility-kit';
import type { IFileInfo } from 'react-native-accessibility-kit';

const kit = createAccessibilityKit();
const { file } = kit;
```

### 3. Obtain access

First let the user enable the accessibility service through `kit.service.openAccessibilitySettings()`. Check `await kit.service.isConnected()` when they return. This service requirement comes from the package's native bridge. Storage access is a separate user decision.

Explain which files your app needs and why. Call the following helper when the user chooses to grant access.

```ts
async function openStorageAccess() {
  if (Number(Platform.Version) >= 30) {
    await Linking.sendIntent('android.settings.MANAGE_ALL_FILES_ACCESS_PERMISSION');
    return;
  }

  const result = await PermissionsAndroid.request(
    PermissionsAndroid.PERMISSIONS.WRITE_EXTERNAL_STORAGE,
  );
  if (result !== PermissionsAndroid.RESULTS.GRANTED) {
    throw new Error('Storage permission was declined.');
  }
}
```

- **Android 11+** opens the [All files access settings](https://developer.android.com/training/data-storage/manage-all-files). Ask the user to select your app and allow access. Opening Settings does not confirm a grant. If the settings action is unavailable, direct the user to Special app access in Android Settings.
- **Android 10 and earlier** use the legacy permission check in this package. Scoped storage can still limit which paths work on Android 10.
- When the user returns, retry the intended operation and handle `PERMISSION_REQUIRED`. The module has no separate storage permission status method. Avoid repeatedly opening Settings after a denial.

## Quick example

Create a sample note, append a second line and read it back. The timestamp gives each run a fresh folder name. The example leaves the note in Downloads for inspection.

```ts
async function createSampleNote() {
  if (!(await kit.service.isConnected())) {
    throw new Error('Connect the accessibility service first.');
  }

  const folder = `Download/KitExample-${Date.now()}`;
  const path = `${folder}/notes.txt`;

  await file.write(path, 'First line');
  await file.write(path, '\nSecond line', true);

  const text = await file.read(path);
  const entries = await file.list(folder);
  return { path, text, entries };
}
```

The returned text is `First line` followed by a newline and `Second line`. The remaining examples are independent. Substitute paths you have selected or created on your device.

## Paths

| Input | Meaning |
| --- | --- |
| `file.list()` or `file.list('')` | List the primary shared storage root |
| `'Download/notes.txt'` | Path relative to that root |
| `'/storage/emulated/0/Download/notes.txt'` | Example absolute path on one device |
| `'/Download/notes.txt'` | Absolute path outside the expected root, typically rejected |
| `'content://…'` or `'file://…'` | Unsupported URI format. The module takes filesystem paths. |

Prefer relative paths or reuse the exact `path` returned by `list()`. The root can vary between devices and profiles. Kotlin resolves the path and checks that it falls inside the primary shared storage root. A valid path can point to a file that does not exist yet, which lets `write()` create it. Android can still deny access to individual locations.

## list

`list(path?: string): Promise<IFileInfo[]>`

Lists immediate children, including folders, sorted by lowercase name. An empty readable folder returns `[]`. A missing or unreadable directory can reject the Promise.

```ts
const entries: IFileInfo[] = await file.list('Download');
const folders = entries.filter(entry => entry.isFolder);
const textFiles = entries.filter(entry =>
  !entry.isFolder && entry.name.toLowerCase().endsWith('.txt'),
);
```

Example entry

```json
{
  "name": "notes.txt",
  "path": "/storage/emulated/0/Download/notes.txt",
  "isFolder": false,
  "size": 350,
  "modifiedAt": 1765000000000
}
```

Use `name` for display and `path` for the next operation. For a folder, pass its path back to `list()` to browse deeper. File size is in bytes. A directory's size does not summarize its contents. Convert the timestamp with `new Date(entry.modifiedAt)`.

The module returns the entire directory in one call. For large collections, browse one folder at a time and avoid recursively scanning the whole phone.

## read

`read(path: string): Promise<string>`

Reads an existing regular file as UTF-8 text. The maximum accepted size is **1,000,000 bytes**, inclusive. Byte count can exceed character count for emoji and other Unicode text.

```ts
async function previewNote(entry: IFileInfo) {
  if (entry.isFolder || entry.size > 1_000_000) return null;
  if (!entry.name.toLowerCase().endsWith('.txt')) return null;
  return file.read(entry.path);
}
```

The native method rechecks size before reading. A file can change or disappear after listing. For JSON, parse the returned string with `JSON.parse()` and handle invalid input separately.

## write

`write(path: string, text: string, append?: boolean): Promise<boolean>`

**The default is overwrite.** Confirm the destination before replacing an existing document. The method creates missing parent directories and can create a new file in either mode.

```ts
const path = 'Download/KitExample/notes.txt';
await file.write(path, 'Shopping list');       // Replace existing text
await file.write(path, '\nMilk', true);        // Append a new line
await file.write(path, '\nBread', true);
```

Append adds exactly the supplied text. Include your own newline. The current implementation returns `true` after writing or rejects on error. Writes have no matching 1 MB guard, so an appended file can grow beyond what `read()` accepts. There is no exclusive create or atomic save option.

## Managing files and folders

Call `createFolder()`, `copy()`, `move()` or `delete()` directly. Each returns a `Promise<boolean>`. Existing callers can still use `file.manage(operation, path, target?)` when the operation is determined at runtime.

For copy and move, supply the full destination path, including the new file or folder name. Both operations check that the source exists, the target is unused and the target is outside the source folder. Missing destination parent directories are created automatically.

### Create a folder

```ts
const ready = await file.createFolder('Download/KitExample/Archive');
if (!ready) throw new Error('Could not create the archive folder.');
```

This returns `true` when the directory was created or already exists as a directory.

### Copy

```ts
const copied = await file.copy(
  'Download/KitExample/notes.txt',
  'Documents/KitExample/notes-backup.txt',
);
if (!copied) throw new Error('Copy failed.');
```

The original stays in place. Copying a folder includes its descendants. Check available space first. A failed recursive copy can leave a partial destination, so inspect it before retrying. The text read limit does not apply to copying.

### Move or rename

```ts
const moved = await file.move(
  'Download/KitExample/notes.txt',
  'Download/KitExample/shopping.txt',
);
if (!moved) throw new Error('Rename failed. Refresh the folder.');
```

Use a different destination directory to move the file. Kotlin uses `renameTo()`, which can return `false`. Refresh both folders before updating saved paths. There is no automatic copy-and-delete fallback.

### Delete

**Deletion has no undo in this API.** Show the full path and confirm the user's choice before calling this helper. It accepts a selected item and an explicit confirmation flag.

```ts
async function deleteSelected(entry: IFileInfo, confirmed: boolean) {
  if (!confirmed) return;
  const removed = await file.delete(entry.path);
  if (!removed) throw new Error('Could not delete the selected item.');
}
```

Only regular files and empty folders should be selected. A non-empty directory is rejected. The method does not recursively delete its contents or offer a trash folder.

## Photos and videos

- You can list, copy, move or delete accessible local media using filesystem paths. Typical folders include `DCIM/Camera` and `Pictures`. Folder names vary.
- Hiding a photo in a gallery may leave its file accessible in shared storage. Respect the user's selection and avoid logging filenames or collecting unrelated media.
- All files access does not unlock [Google Photos Locked Folder](https://support.google.com/photos/answer/10694388?hl=en), decrypt vaults or download cloud-only items. Other apps' private directories remain restricted.
- `read()` and `write()` handle text. The module has no binary, Base64 or PDF text extraction API. Writing text to an image path can corrupt the image.

## Error handling

Check both rejected Promises and boolean results. For example, a failed move can resolve to `false`, while an existing destination rejects the Promise.

```ts
async function browse(path: string) {
  try {
    return await file.list(path);
  } catch (error) {
    const code = (error as { code?: string })?.code;
    if (code === 'SERVICE_NOT_CONNECTED') {
      throw new Error('Enable the accessibility service and reconnect.');
    }
    if (code === 'PERMISSION_REQUIRED') {
      throw new Error('Allow storage access to browse this folder.');
    }
    throw error;
  }
}
```

| Rejection code | What to check |
| --- | --- |
| `SERVICE_NOT_CONNECTED` | The native bridge could not find a connected accessibility service. |
| `PERMISSION_REQUIRED` | The storage check failed. Check the manifest and the user's grant for this Android version. |
| `INVALID_PATH` | The resolved path is outside the allowed storage root. |
| `FILE_ERROR` | Inspect the message for a missing file, unreadable folder, oversized read, occupied target or other I/O failure. |

## How it works

```text
kit.file → TypeScript wrapper → native bridge → background worker
                                                    │
                                         open(service, path)
                                         permission and path checks
                                                    │
                        ┌─────────────┬─────────────┼──────────────┐
                       list          read          write         manage
                        │             │             │              │
                    IFileInfo[]    UTF-8 text     boolean    openTarget for
                                                            copy and move
```

[TypeScript wrapper](../src/module/Files.ts) · [Public types](../src/types.ts) · [Kotlin implementation](../android/src/main/java/com/accessibilitykit/module/Files.kt) · [Package README](../README.md)
