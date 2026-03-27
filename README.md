<div align="center">

# ArchivioSicuro

Secure document, note, and media archive for Android.

[![API](https://img.shields.io/badge/API-26%2B-brightgreen?style=flat-square)](https://android-arsenal.com/api?level=26)
[![Target](https://img.shields.io/badge/Target%20SDK-34-0A7EA4?style=flat-square)](https://developer.android.com/about/versions/14)
[![Platform](https://img.shields.io/badge/Platform-Android-3DDC84?style=flat-square&logo=android&logoColor=white)](https://www.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-1.9.23-7F52FF?style=flat-square&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![AGP](https://img.shields.io/badge/Android%20Gradle%20Plugin-8.3.2-3DDC84?style=flat-square)](https://developer.android.com/build)
[![Gradle](https://img.shields.io/badge/Gradle-8.6-02303A?style=flat-square&logo=gradle&logoColor=white)](https://gradle.org)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue?style=flat-square)](LICENSE)

</div>

---

## About

ArchivioSicuro is an Android app for private local archiving of:

- images (PNG/JPG/JPEG)
- PDF files
- plain text notes
- hierarchical folders

The app is built on classic Android Views with ViewBinding, Room for persistence, and encrypted preferences for credential storage. The repository currently targets offline usage with local file copy into app-private storage.

---

## Feature Set

| Area | Implemented behavior (verified in source) |
|---|---|
| Authentication | Password gate on app entry, lock timeout after background (30s grace window) |
| Secure preferences | Password stored with EncryptedSharedPreferences + MasterKey AES256 |
| Content types | Folder, image, PDF, note |
| File ingest | System picker import, internal copy into app files directory |
| Folder hierarchy | Nested folders with breadcrumb navigation |
| Search | Title/description search scoped to current folder |
| Filters | All, Images, PDF, Notes, Favorites |
| Sorting | Name asc/desc and date asc/desc |
| Favorites | Toggle favorite per item |
| Batch operations | Multi-select, select all, move, trash |
| Item operations | Edit metadata, duplicate (non-folder), move, soft delete |
| Trash | Restore, permanent delete, empty trash |
| Retention | Auto-purge trashed items older than 30 days at app start |
| Viewers | Image viewer (PhotoView + Glide), PDF renderer, note viewer |
| UI theme | Light/dark theme toggle in settings |

---

## Security Model

### Credential handling

- Password is stored in `EncryptedSharedPreferences`.
- Encryption key is backed by Android Keystore through `MasterKey` (AES256_GCM).
- Application lock logic is implemented in `ArchivioApp` with:
  - `isAuthenticated` runtime flag
  - `lastForegroundTime` tracking
  - `LOCK_TIMEOUT_MS = 30_000`

### Data at rest

- Imported files are copied to internal app storage under:
  - `files/archivio/`
  - thumbnails in `files/thumbnails/`
- Metadata is stored in Room database `archivio_sicuro_db`.

### Important note

- Current default password in source is `admin@123`.
- Recommended operational practice: change password immediately on first run.

---

## Permissions

The app requests only read permissions required for importing user files:

- `READ_MEDIA_IMAGES` on Android 13+
- `READ_EXTERNAL_STORAGE` up to Android 12L
- `WRITE_EXTERNAL_STORAGE` up to API 28 (legacy compatibility)

No internet permission is declared.

---

## Storage and Data Model

### Room entity: `archive_items`

Primary fields:

- `id` (Long, PK)
- `title`, `description`
- `type` (`IMAGE`, `PDF`, `NOTE`, `FOLDER`)
- `filePath`, `thumbnailPath`
- `parentFolderId` (folder tree)
- `folderColor`
- `isFavorite`
- `isInTrash`, `trashedDate`
- `createdDate`, `fileSize`

### Trash semantics

- Soft delete updates `isInTrash = 1`.
- Folder deletion is recursive for children.
- Permanent delete removes DB row and associated files/thumbnails from disk.

---

## Architecture

```text
app/src/main/java/com/ArchivioSicuro/app/
|-- ArchivioApp.kt                 Application scope, lock timeout, startup cleanup
|-- data/
|   |-- ArchiveItem.kt            Room entity + item type enum
|   |-- ArchiveDao.kt             Queries and commands (search, filters, trash, move)
|   |-- AppDatabase.kt            Room database singleton
|   `-- PreferencesManager.kt     Encrypted + normal preferences wrapper
|-- utils/
|   `-- FileHelper.kt             File copy, thumbnail generation, formatting helpers
|-- viewmodel/
|   `-- ArchiveViewModel.kt       UI state orchestration, filters, sorting, operations
`-- ui/
  |-- LoginActivity.kt
  |-- MainActivity.kt
  |-- SettingsActivity.kt
  |-- TrashActivity.kt
  |-- ImageViewerActivity.kt
  |-- PdfViewerActivity.kt
  |-- NoteViewerActivity.kt
  `-- adapter/
    |-- ArchiveAdapter.kt
    |-- TrashAdapter.kt
    |-- ColorAdapter.kt
    `-- FolderPickAdapter.kt
```

Architecture style is MVVM-lite with:

- `ArchiveViewModel` as state and action coordinator
- Room LiveData streams transformed with filters/sort/search
- Activity-driven navigation and dialogs

---

## Tech Stack

| Component | Version / detail |
|---|---|
| Language | Kotlin 1.9.23 |
| UI | Android Views + ViewBinding + Material Components |
| Min SDK | 26 |
| Target SDK | 34 |
| Compile SDK | 34 |
| Java / JVM target | 21 |
| AGP | 8.3.2 |
| Gradle Wrapper | 8.6 |
| Persistence | Room 2.6.1 + KSP |
| Security | androidx.security:security-crypto 1.1.0-alpha06 |
| Image loading | Glide 4.16.0 |
| Zoomable image view | PhotoView 2.3.0 |

---

## Project Structure

```text
SecureArchive/
|-- app/
|   |-- build.gradle.kts
|   |-- proguard-rules.pro
|   `-- src/
|       |-- main/
|       |   |-- AndroidManifest.xml
|       |   |-- java/com/ArchivioSicuro/app/
|       |   `-- res/
|       |-- androidTest/
|       `-- test/
|-- gradle/
|   |-- libs.versions.toml
|   `-- wrapper/gradle-wrapper.properties
|-- build.gradle.kts
|-- settings.gradle.kts
`-- gradle.properties
```

---

## Build and Run

### Prerequisites

- Android Studio (Hedgehog or newer recommended)
- Android SDK 34
- JDK 21

### Clone

```bash
git clone https://github.com/Ft2801/SecureArchive.git
cd SecureArchive
```

### Build debug APK

```bash
# Windows
gradlew.bat assembleDebug

# macOS / Linux
./gradlew assembleDebug
```

Output:

```text
app/build/outputs/apk/debug/app-debug.apk
```

### Install on connected device

```bash
# Windows
gradlew.bat installDebug

# macOS / Linux
./gradlew installDebug
```

### Release build

```bash
# Windows
gradlew.bat assembleRelease

# macOS / Linux
./gradlew assembleRelease
```

Release signing configuration is not included in repository files.

---

## Operational Notes and Limitations

- Import pipeline currently accepts image MIME types and PDF only.
- Allowed image extensions in import flow: `png`, `jpg`, `jpeg`.
- Backup and restore actions in settings are present but currently placeholder (not implemented).
- Repository contains a version catalog file (`libs.versions.toml`) but app dependencies are currently declared directly in `app/build.gradle.kts`.
- Naming in repository and app is mixed (`SecureArchive` folder, root project `ArchivioSicuro`, package namespace `com.archiviosicuro.app`).

---

## Roadmap Suggestions

- Implement encrypted backup/restore export for DB + files
- Add biometric unlock option (BiometricPrompt)
- Add file type expansion (docx/txt and optional video)
- Add pagination or lazy loading for large archives
- Add migrations and schema export for Room

---

## License

This project is licensed under the MIT License.
See [LICENSE](LICENSE).


