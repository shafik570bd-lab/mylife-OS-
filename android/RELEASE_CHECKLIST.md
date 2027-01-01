# MyLife OS — Android Build, CI & Release Checklist (v1.0.0)

This project is configured for both **zero-secret Debug APK CI builds** (`.github/workflows/android-build.yml`) and **optional signed Release APK builds** (`.github/workflows/android-release.yml`).

- `applicationId`: `com.mylifeos.app`
- `versionCode`: `3` | `versionName`: `"1.0.0"`
- `minSdk`: `26` | `compileSdk`: `35` | `targetSdk`: `35`
- Toolchain: **JDK 17**, **Gradle 8.9** (official verified wrapper + SHA-256 checksum), **AGP 8.7.3**, **Kotlin 2.0.21**, **KSP 2.0.21-1.0.27**, **Compose BOM 2024.12.01**, **Room 2.6.1**

> **Important:** Do NOT commit `android/keystore.properties`, any `.jks`/`.keystore` file, `local.properties`, `.env`, or personal backups/databases to Git. All of these are excluded by `/.gitignore`.

---

## 1. Download the Debug APK from GitHub Actions (No Signing Secrets Needed)

> **Honest Status:** Creating the workflow does **not** mean an APK artifact exists yet. The APK exists only **after** you push this repository to GitHub and the workflow finishes with a green check mark.

1. Push your updated repository to your private GitHub repository (`main` branch).
2. Open the repository on GitHub and click the **Actions** tab.
3. Select **Android Debug APK** in the left sidebar (triggered automatically on push to `main`, pull requests, or click **Run workflow** for a manual run).
4. Wait for the **Build, Test & Lint Debug APK** job to finish.
5. Scroll to the **Artifacts** section at the bottom of the workflow summary:
   - **`MyLifeOS-Android-Debug-APK`** — contains `app-debug.apk` (standard Android debug signing, ready to install on your phone).
   - **`MyLifeOS-Unit-Test-Reports`** — HTML & XML unit test results.
   - **`MyLifeOS-Android-Lint-Reports`** — HTML & XML Android Lint reports.
   - **`MyLifeOS-Room-Schemas`** — Room schema JSON files exported by KSP during compilation.
6. Download **`MyLifeOS-Android-Debug-APK`**, unzip it, transfer `app-debug.apk` to your Android phone, allow installs from your file manager/browser if prompted, and install it.

### Exact Tasks Run by CI
From `android/`:
- `./gradlew :app:testDebugUnitTest --stacktrace` (fast equivalent of `./gradlew test` for the debug variant)
- `./gradlew :app:lintDebug --stacktrace` (produces `lint-results-debug.html` & `lint-results-debug.xml`)
- `./gradlew :app:assembleDebug --stacktrace` (produces `android/app/build/outputs/apk/debug/app-debug.apk`)

---

## 2. Verified Gradle Wrapper Integrity
- `android/gradlew` — official Gradle `8.9` Unix wrapper script (`chmod +x`, LF line endings)
- `android/gradlew.bat` — official Gradle `8.9` Windows wrapper script
- `android/gradle/wrapper/gradle-wrapper.jar` — official Gradle `8.9` JAR verified against `services.gradle.org/distributions/gradle-8.9-wrapper.jar.sha256` (`498495120a03b9a6ab5d155f5de3c8f0d986a449153702fb80fc80e134484f17`)
- `android/gradle/wrapper/gradle-wrapper.properties` — pins `gradle-8.9-bin.zip` SHA-256 (`d725d707bfabd4dfdc958c624003b3c80accc03f7037b5122c4b1d0ef15cecab`)
- `android/gradle.properties` — enables `android.useAndroidX=true`, `android.nonTransitiveRClass=true`, and UTF-8 JVM settings

---

## 3. Express Gemini Backend Configuration (Optional Online AI)

> **Honest Status:** MyLife OS works **100% offline** with Room + Offline Local Assistant. Online Gemini AI is **NOT live** until you deploy the Express backend to a real HTTPS host with a valid `GEMINI_API_KEY`.

### Required Hosting & Environment Variables
Host the root Express server (`server.ts`, `package.json`) on any HTTPS-enabled Node.js platform (e.g., Cloud Run, Render, Railway, Fly.io, or your own HTTPS reverse proxy).

| Variable | Required? | Purpose |
|---|---|---|
| `GEMINI_API_KEY` | **Required for Online AI** | Server-side Gemini API key (`@google/genai`, `gemini-helium`, `store: false`). **Never** place this in the Android app or Git. |
| `AI_BACKEND_TOKEN` | Recommended for public URLs | Optional shared Bearer token verified with `crypto.timingSafeEqual` on `POST /api/ai/assist`. |
| `PORT` | Optional (default `3000`) | HTTP port bound by Express inside the container/host. |

### Start Command Note
- Development / direct TypeScript run: `npx tsx server.ts`
- Production note: `package.json` defines `"start": "node server.ts"`. Ensure your host runs Node `22.6+` with native TypeScript execution support **or** use `npx tsx server.ts` as the startup command.

### HTTPS Requirement & Android App Setup
1. Verify your deployed server responds over **HTTPS** at `GET https://<your-host>/api/health` (`ok: true`, `aiConfigured: true`). Plain `http://` URLs are **blocked** by Android's `network_security_config.xml` and `OnlineGeminiClient`.
2. In the installed Android app, open **Settings → Privacy & Security**.
3. Enter `https://<your-host>` in **Online AI HTTPS backend URL**, tap **Save URL**, then tap **Test backend**.
4. Leave the URL blank if you prefer offline-only mode.

---

## 4. Optional Signed Release APK (GitHub Actions or Local)

Release signing is **completely separate** from the debug APK workflow.

### Option A — GitHub Actions (`.github/workflows/android-release.yml`)
1. Generate a private upload keystore outside Git:
   ```bash
   mkdir -p ~/keys
   keytool -genkeypair -v \
     -keystore ~/keys/mylife-os-release.jks \
     -keyalg RSA -keysize 4096 -validity 10000 \
     -alias mylife_os_release
   ```
2. Base64-encode the keystore without line wraps:
   ```bash
   base64 -w 0 ~/keys/mylife-os-release.jks
   ```
3. Add these **GitHub Repository Secrets** (**Settings → Secrets and variables → Actions**):
   - `ANDROID_KEYSTORE_BASE64`
   - `ANDROID_KEYSTORE_PASSWORD`
   - `ANDROID_KEY_ALIAS`
   - `ANDROID_KEY_PASSWORD`
4. Open **Actions → Android Signed Release APK (Optional) → Run workflow**.
5. Download **`MyLifeOS-Android-Release-APK`**. Temporary signing files are deleted immediately in an `if: always()` step and secrets are never printed.

### Option B — Local Machine (Android Studio / JDK 17)
1. Copy `android/keystore.properties.example` to `android/keystore.properties` (gitignored) and fill in your private paths/passwords.
2. Inside `android/`:
   ```bash
   ./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleRelease
   ```
3. Output: `android/app/build/outputs/apk/release/app-release.apk`.

---

## 5. Tests & On-Device QA Verification Checklist

Run `./gradlew :app:testDebugUnitTest` (included in CI) and `./gradlew connectedAndroidTest` (requires emulator/device) and verify:
- [ ] `BackupValidatorTest`, `BackupCryptoTest`, `AppLockPolicyAndSecurityTest`, `HybridAiTest`, `ReminderSchedulerTest`, `Sm2SchedulerTest`, `AnalyticsAggregationTest`, `PreferencesTest` pass.
- [ ] `MyLifeDatabaseMigrationTest` (`v1 → v5`) and `MyLifeDaoTest` pass on an Android emulator/device.
- [ ] Install APK on a physical device or API 26–35 emulator.
- [ ] Verify offline-first operation with Airplane Mode enabled (Home, Planner, Study, Life, Settings, Offline AI).
- [ ] Force-close and reopen app; verify Room database records persist across restarts.
- [ ] Switch language across **English**, **বাংলা (Bengali)**, and **العربية (Arabic RTL)** and theme across **System**, **Light**, and **Dark**.
- [ ] Export an **encrypted** `.enc.json` backup via SAF, verify wrong passphrase & tampered file are rejected, and test restore confirmation summary.
- [ ] Verify legacy plaintext JSON import displays an explicit unencrypted warning before replacing local data.
- [ ] Enable **App Lock (Biometric / Device Credential)** in Settings; verify OS prompt on cold launch & background return, rotation keeps unlock state, Recents preview is protected (`FLAG_SECURE`), and disabling requires authentication.
- [ ] Confirm `POST_NOTIFICATIONS` and reminder scheduling/delivery behavior (exact & approximate fallback).
- [ ] Confirm `android:allowBackup="false"`, **no API key** in APK, zero sensitive log output, and **no automatic cloud uploads**.

> **Phase 8 QA Status Note (2027-01-01):** Static cross-checks (`45/45` Kotlin files, `10/10` XML files, `43/43/43` EN/BN/AR strings, `29/29` Room `v5` entities, Gradle `8.9` wrapper SHA-256), web/backend build & `tsc --noEmit`, and live local Express backend checks (`/api/health` `200`, validation `400`, Gemini proposals `200`, and new `20s` upstream timeout guard `504` paired with Android `25s` read timeout without retrying `504`/`SocketTimeoutException`) passed. Because **no JDK/Gradle/Android SDK exists in this workspace**, native Android compilation, `49` unit tests, `5` instrumented tests, Android Lint, **`MyLifeOS-Android-Debug-APK`** generation, and real-device QA remain **pending your push to GitHub (`main`) and first GitHub Actions run**.
