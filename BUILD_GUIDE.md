# Build Guide — Phone-First Cloud Build (GitHub Actions)

You can build and download the **Roamies Freefall** Debug APK (and optionally a signed Release APK) directly from an **Android phone** using GitHub Actions — no Windows PC or Android Studio required.

## 1. Extract and Upload to GitHub (From Phone)

1. Download **`RoamiesFreefall.zip`** and extract it using your phone's file manager (e.g., Files by Google or ZArchiver).
2. Open Chrome on your phone, sign in to [GitHub](https://github.com), and tap **+ → New repository**.
3. Name it `roamies-freefall` (choose **Private** if you prefer).
4. Upload the extracted project files (or push them from Termux/GitHub client) so that `.github/workflows/android-build.yml`, `settings.gradle.kts`, `build.gradle.kts`, `gradle/`, and `app/` sit at the repository root.
   - *Tip:* The standard GitHub mobile web uploader skips hidden folders like `.github/` — to add `.github/workflows/android-build.yml`, tap **Add file → Create new file**, type `.github/workflows/android-build.yml`, and paste the file's contents.

## 2. Run the Debug Cloud Build

1. In your GitHub repo, open the **Actions** tab.
2. Select **Android Build (Roamies Freefall)**.
3. Tap **Run workflow → Run workflow** (keep `build_release` unchecked for a Debug APK).
4. Wait ~3–5 minutes for the Ubuntu runner to:
   - Set up **JDK 17** and **Gradle 8.9**
   - Run `./gradlew testDebugUnitTest` (or `gradle testDebugUnitTest` if the wrapper JAR is absent)
   - Run `./gradlew assembleDebug` (no API keys required!)
5. When the run shows a green checkmark, scroll to **Artifacts** and download:
   - `roamies-freefall-debug-apk` → unzip to get `app-debug.apk`
   - `unit-test-reports` → HTML & XML JUnit reports
   - `build-logs` → full diagnostic logs if anything fails

## 3. Install on Your Android Phone

1. Tap the downloaded `app-debug.apk`.
2. If prompted, allow **Install unknown apps** for your browser/file manager.
3. Launch **Roamies Freefall**. It opens straight into offline **DemoProvider** mode — no API key required.
4. Optionally add a **Gemini** or **OpenRouter** API key under the **Model** tab (encrypted in Android Keystore).

## 4. Optional: Signed Release APK via GitHub Secrets

Never commit a `.jks` keystore or password to the repository. To build a signed Release APK in the cloud, add these four repository secrets under **Settings → Secrets and variables → Actions**:

| Secret Name | Value |
|---|---|
| `RELEASE_KEYSTORE_BASE64` | Base64-encoded `.jks` keystore file |
| `RELEASE_KEYSTORE_PASSWORD` | Keystore password |
| `RELEASE_KEY_ALIAS` | Key alias name |
| `RELEASE_KEY_PASSWORD` | Key password |

Then trigger **Run workflow** with `build_release` set to `true`.

## 5. Local Android Studio Build (Optional PC Workflow)

Open the `RoamiesFreefall/` folder in Android Studio (Ladybug or newer), allow Gradle Sync to download dependencies, and run:

```bash
./gradlew testDebugUnitTest
./gradlew assembleDebug
```

## 6. Troubleshooting Common Errors

- **Workflow didn't appear in Actions:** Verify `.github/workflows/android-build.yml` is at the exact path (note the leading dot in `.github`).
- **Missing `gradlew` / `gradle-wrapper.jar`:** Handled automatically by the workflow's Gradle 8.9 fallback using `gradle/actions/setup-gradle@v4`.
- **SDK License / API 35 missing on a local PC:** Open Android Studio **SDK Manager** and install **Android SDK Platform 35** and **Build-Tools 35.0.0**.
- **Out of Memory during Compose compilation:** Increase `-Xmx2048m` in `gradle.properties` to `-Xmx3072m`.
