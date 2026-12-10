# Store Listing, Graphics Spec, Testing Report & Manual Setup — Malix Arrow

## 1. Suggested Google Play Store Listing

- **App Title (11 / 30 chars):** `Malix Arrow`
- **Short Description (76 / 80 chars):** `Slide, rotate 90°, unlock keys, and bend arrows through prism puzzle grids.`
- **Full Description:**
  Malix Arrow is a crisp, offline-friendly logic puzzle game where every move matters.

  Inspect the board, trace each arrow's path, and clear the grid in the right sequence:
  • **Slide Out:** Tap clear cyan arrows to launch them smoothly off the board.
  • **Rotate 90°:** Turn gold arrows clockwise to open blocked lanes.
  • **Lock & Key:** Clear Emerald Key arrows to unlock Coral padlocked tiles.
  • **Crystal Prisms:** Bounce sliding arrows 90° off diagonal mirrors to weave around stone blocks.
  • **250 Levels + Offline Daily Challenges:** Progress across 5 divisions (**Bronze**, **Gold**, **Platinum**, **Master**, and **Grandmaster**, 50 levels each) scaling from 4 arrows on 5×5 starter grids up to 100 arrows on 17×17 grandmaster boards, with zoom controls, smart hints, undo history, and zero countdown pressure.

## 2. Promotional Graphic & Screenshot Requirements

- **App Icon (512 × 512 px PNG):** Already generated as `img_app_icon.jpg` (export/convert to 512×512 PNG for Play Console).
- **Feature Graphic (1024 × 500 px PNG/JPG):** Crop/adapt `img_splash_hero.jpg` (16:9) with "Malix Arrow" title overlay for Play Store banner.
- **Phone Screenshots (min 2, recommended 4–6 at 1080 × 1920 px or 9:16):**
  1. Home Hub & Daily Challenge card
  2. Chapter 1 puzzle board with Dotted Path Preview
  3. Chapter 3 Lock & Key puzzle mid-solve
  4. Chapter 4 Crystal Prism bounce animation
  5. Victory Celebration & 3-Star summary
- **Tablet 7" & 10" Screenshots (16:9 / 16:10):** Capture landscape two-pane layout of `GameScreen`.

## 3. Automated Testing & Verification Report

All checks below are executed directly against the built codebase via Gradle (`./gradlew :app:testDebugUnitTest`) and `compile_applet`:
- **Puzzle Solver Verification:** Every level (1–250, scaling up to 100 arrows on Level 250) in `LevelCatalog` and deterministic `DailyPuzzleGenerator` seeds across all 5 difficulty tiers are verified solvable.
- **Core Mechanics Unit Tests:** Sliding, 90° clockwise rotation, stone blocking, key/lock unlocking, mirror refraction (`/` and `\`), loop prevention, and star/score math.
- **Robolectric CUJ & UI Tests:** First-launch onboarding persistence (nickname + age group), Level 1 full clear & Room database save, and Settings/About attribution verification.

## 4. Items Requiring Manual Configuration Before Release

1. **AdMob Console IDs:** Replace Google Test App ID in `AndroidManifest.xml` and `PROD_*_ID` constants in `AdConfig.kt`.
2. **Release Keystore:** Provide `KEYSTORE_PATH`, `STORE_PASSWORD`, and `KEY_PASSWORD` environment variables for signed release APK/AAB builds.
3. **Privacy Policy & Support Contact:** Host `docs/PRIVACY_POLICY_TEMPLATE.md` at a public HTTPS URL and update the pending contact/policy strings in `SecondaryScreens.kt`.
4. **Play Console Forms:** Complete Data Safety, Ads Declaration, Target Audience/Families, and IARC Content Rating in Google Play Console.
