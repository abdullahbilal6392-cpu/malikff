# Malix Arrow — Developer & Build Guide

**Game Name:** Malix Arrow  
**Developer:** Muhammad Abdullah Malik  
**Technology Stack:** Native Android (Kotlin, Jetpack Compose, Material 3, Room, Navigation Compose, Google Mobile Ads SDK)  
**Target SDK:** Android 16 (API 36) • **Min SDK:** Android 7.0 (API 24)

## Why Native Kotlin & Jetpack Compose

Instead of an HTML5/Capacitor wrapper, Malix Arrow is built directly in **native Kotlin and Jetpack Compose**. This delivers lower memory overhead on entry-level devices, zero WebView startup delay, crisp 60–120Hz Canvas/Compose spring animations, native Android edge-to-edge WindowInsets, offline Room SQLite persistence, and direct integration with the official Google Mobile Ads SDK (`com.google.android.gms:play-services-ads`).

---

## 1. Prerequisites

- **Android Studio:** Ladybug / Meerkat or newer (supporting AGP 9.x and JDK 17/21)
- **JDK:** Java 11+ bytecode target (Gradle toolchain resolves JDK automatically)
- **Android SDK:** Compile SDK 36 (`minSdk = 24`, `targetSdk = 36`)

## 2. Project Structure

```text
app/src/main/java/com/example/
  ads/        # Centralized AdConfig, AdManager, and adaptive AdBannerSlot
  audio/      # Procedural PCM SoundEngine (SFX + ambient music)
  data/       # Room database, DAO, Entities, GameRepository, PlayerPreferences
  game/       # PuzzleModels, PuzzleEngine, PuzzleSolver, LevelCatalog (250 levels), DailyPuzzleGenerator
  ui/
    components/ # Interactive PuzzleBoard Canvas + animated arrow tiles
    screens/    # Splash, Onboarding, Home, LevelSelect, Game, Achievements, HowToPlay, Settings/About
    theme/      # Material 3 Color, Typography (local TTF fonts), Theme
    viewmodel/  # MainViewModel, GamePlayViewModel
docs/         # README, Privacy Policy template, Asset Licenses, Play Store Checklist & Report
```

## 3. Opening & Running in Android Studio

1. Open Android Studio and choose **File → Open**, selecting this project root directory.
2. Allow Gradle sync to download dependencies (do **not** create a `local.properties` with API keys; Android Studio configures your SDK path automatically).
3. Connect an Android device (USB Debugging enabled) or launch an AVD emulator.
4. Click **Run ('app')** to install and launch the debug build.

## 4. Command-Line Builds (APK & AAB)

### Build Debug APK
```bash
./gradlew :app:assembleDebug
```
Output: `app/build/outputs/apk/debug/app-debug.apk`

### Run Local Unit & Robolectric Tests
```bash
./gradlew :app:testDebugUnitTest
```

### Generate Signed Release APK
Set your keystore environment variables (`KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD`) in your secure build environment—never commit passwords or `.jks` files to source control:
```bash
./gradlew :app:assembleRelease
```
Output: `app/build/outputs/apk/release/app-release.apk`

### Generate Signed Android App Bundle (AAB for Google Play)
```bash
./gradlew :app:bundleRelease
```
Output: `app/build/outputs/bundle/release/app-release.aab`

## 5. Before Publishing to Google Play

1. Replace the official Google **Test Application ID** in `app/src/main/AndroidManifest.xml` (`ca-app-pub-3940256099942544~3347511713`) with your real AdMob App ID.
2. Replace the `PROD_*_ID` constants in `app/src/main/java/com/example/ads/AdConfig.kt` with your real AdMob Ad Unit IDs.
3. Host your Privacy Policy page (using `docs/PRIVACY_POLICY_TEMPLATE.md`) and update the Support Contact & Privacy Policy URL in `SecondaryScreens.kt` (`SettingsAndAboutScreen`).
4. Enroll in **Play App Signing** in Google Play Console and upload the signed `.aab`.
