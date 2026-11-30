# Build and release

## Development setup

1. Install **JDK 21 or newer** (the reference library used by the tests needs 21) and the **Android SDK** (Android Studio Narwhal+ includes both).
   Required SDK packages: `platforms;android-36`, `build-tools;36.0.0`, `platform-tools`.
2. Clone the repository and create `local.properties`:
   ```
   sdk.dir=/path/to/Android/sdk
   ```
3. Open the folder in Android Studio (or use the Gradle wrapper from a terminal).

Versions: AGP 8.13, Kotlin 2.3, Compose BOM 2025.12, minSdk 23, target/compile SDK 36.
Gradle 8.14.3 is downloaded by the wrapper.

## Tests

```bash
./gradlew test          # core engine + Robolectric UI/behaviour/screenshot tests
./gradlew lintDebug     # Android lint (configured to fail on errors)
```
Screenshots are written to `app/build/screenshots/` (1920×1080 and 1280×720).

## Debug APK

```bash
./gradlew assembleDebug
# → app/build/outputs/apk/debug/app-debug.apk   (applicationId com.salahview.tv.debug)
```
The debug build installs side by side with the release build.

## Release APK / AAB (signed)

1. Create an upload/signing key **once** and keep it backed up (losing it means you cannot
   update the app):
   ```bash
   keytool -genkeypair -v -keystore salahview-upload.jks -alias salahview \
     -keyalg RSA -keysize 3072 -validity 10000
   ```
2. Create `keystore.properties` in the project root (it is git-ignored):
   ```
   storeFile=/absolute/path/salahview-upload.jks
   storePassword=…
   keyAlias=salahview
   keyPassword=…
   ```
3. Build:
   ```bash
   ./gradlew assembleRelease   # app/build/outputs/apk/release/app-release.apk  (sideloading)
   ./gradlew bundleRelease     # app/build/outputs/bundle/release/app-release.aab (Google Play)
   ```
   Release builds are minified and resource-shrunk with R8 (≈2.3 MB APK).
4. Verify:
   ```bash
   $ANDROID_HOME/build-tools/36.0.0/apksigner verify --print-certs app/build/outputs/apk/release/app-release.apk
   ```
Without `keystore.properties`, `assembleRelease` produces an unsigned APK (not installable
until signed).

## Publishing a GitHub release (APK built by GitHub Actions)

`.github/workflows/release.yml` builds and attaches the APK. Any of:
- **Actions tab → Release → Run workflow**: enter a tag such as `v1.0.2` (and notes). The
  workflow builds the selected branch, creates the tag and the release, and attaches
  `SalahView.apk` plus `SalahView-<version>-debug.apk`.
- **Publish a release on the website** (tag + target branch): the APK is attached
  automatically; your title and notes are kept.
- **Push a tag** `v*`.

`https://github.com/<owner>/<repo>/releases/latest/download/SalahView.apk` always serves the
newest APK. These test/sideload builds are signed with `app/sideload-debug.keystore`, a fixed,
intentionally public key so each release installs as an update; it is never used for Google
Play. Add the `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD` repository
secrets to also publish a properly signed release APK/AAB.

## Versioning

`app/build.gradle.kts` → `versionCode` (integer, increment for every Play upload) and
`versionName` (semantic, e.g. `1.1.0`). Update both for every release.

## Regenerating bundled assets

```bash
python3 tools/generate_brand_assets.py     # icon, TV banner, Play graphics (needs Pillow)
python3 tools/generate_chime.py            # built-in notification chime
python3 tools/build_content_pack.py <quran-json package dir>   # content pack (see CONTENT_SOURCES.md)
```
