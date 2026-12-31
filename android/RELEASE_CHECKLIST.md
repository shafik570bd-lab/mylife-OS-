# MyLife OS — Android Release APK Checklist (v1.0.0)

This project is configured for a signed release APK (`applicationId = "com.mylifeos.app"`, `versionCode = 3`, `versionName = "1.0.0"`, `minSdk = 26`, `targetSdk = 35`) with R8 code shrinking, resource shrinking, and untracked `keystore.properties` signing.

> **Important:** Do NOT commit `android/keystore.properties`, any `.jks`/`.keystore` file, `local.properties`, or personal backups/databases to Git. All of these are already excluded by `/.gitignore`.

## 1. Prerequisites (Local Machine)
- **Android Studio** (latest stable, Ladybug or newer)
- **JDK 17** (bundled with Android Studio)
- **Android SDK 35** installed via SDK Manager

## 2. Open Project & Sync Gradle
1. Open the `android/` folder in Android Studio.
2. Allow Android Studio to generate the Gradle Wrapper scripts (`gradlew`, `gradlew.bat`, `gradle/wrapper/gradle-wrapper.jar`) for Gradle `8.9`, or run `gradle wrapper --gradle-version 8.9` inside `android/`.
3. Run **Sync Project with Gradle Files**.
4. Build once (**Build → Make Project**) so KSP exports Room schema JSON files (`1.json`–`5.json`) into `android/app/schemas/`.

## 3. Run Unit & Instrumented Tests
From `android/`:

```bash
./gradlew test
./gradlew connectedAndroidTest
```

Verify that:
- `BackupValidatorTest` passes (archive ID, schema v5, size limit, allowlist, malformed JSON).
- `BackupCryptoTest` passes (AES-256-GCM round-trip, wrong passphrase, tampered ciphertext).
- `MyLifeDatabaseMigrationTest` passes (`v1 → v5` preserves existing records).
- `MyLifeDaoTest` passes (Planner CRUD, Study notes/reading/research CRUD, atomic Tutoring → Finance transaction).

## 4. Create Your Private Release Keystore (Keep Outside Git!)
Generate a private upload keystore outside the repository folder (for example, in `~/keys/`):

```bash
mkdir -p ~/keys
keytool -genkeypair -v \
  -keystore ~/keys/mylife-os-release.jks \
  -keyalg RSA -keysize 4096 -validity 10000 \
  -alias mylife_os_release
```

Store the keystore file and its passwords in a safe private backup (lost keystores cannot update previously installed APKs).

## 5. Configure `android/keystore.properties`
Copy `android/keystore.properties.example` to `android/keystore.properties` (already gitignored) and fill in your private paths and passwords:

```properties
storeFile=/absolute/path/to/keys/mylife-os-release.jks
storePassword=YOUR_PRIVATE_STORE_PASSWORD
keyAlias=mylife_os_release
keyPassword=YOUR_PRIVATE_KEY_PASSWORD
```

## 6. Build the Signed Release APK
Either via Android Studio (**Build → Generate Signed Bundle / APK → APK → release**), or via terminal inside `android/`:

```bash
./gradlew assembleRelease
```

The signed APK will be generated at:
`android/app/build/outputs/apk/release/app-release.apk`

(If `android/keystore.properties` is not present, Gradle produces an **unsigned** `app-release-unsigned.apk`.)

## 7. On-Device QA Verification Checklist
- [ ] Install release APK on a physical device or API 26–35 emulator.
- [ ] Verify offline-first operation with Airplane Mode enabled (Home, Planner, Study, Life, Settings).
- [ ] Force-close and reopen app; verify Room database records persist across restarts.
- [ ] Switch language across **English**, **বাংলা (Bengali)**, and **العربية (Arabic RTL)**.
- [ ] Switch theme across **System**, **Light**, and **Dark**.
- [ ] Export a JSON backup via SAF and test restoring it (confirm dialog displays counts before overwrite).
- [ ] Confirm `POST_NOTIFICATIONS` permission behavior and verify zero crashes when denied.
- [ ] Confirm **no API key** is embedded in the APK and **no automatic cloud uploads** occur.
