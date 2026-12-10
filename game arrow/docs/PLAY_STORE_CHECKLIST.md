# Google Play Store Compliance Checklist — Malix Arrow

Verify every item below before submitting your production `.aab` to Google Play Console:

## Technical & Packaging
- [x] **Target API Level:** `targetSdk = 36` (`compileSdk = 36`, `minSdk = 24`)
- [x] **Unique Application ID:** `com.aistudio.malixarrow.mx7kqp`
- [x] **Android App Bundle (AAB):** Configured via `./gradlew :app:bundleRelease`
- [ ] **Play App Signing:** Enroll and configure upload keystore via environment variables (`KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD`)—never commit `.jks` or passwords.
- [x] **Custom Adaptive Icon:** Custom `#0C1830` background + 66dp safe-zone foreground + all 5 PNG/round mipmaps.

## Permissions & Privacy
- [x] **Minimal Permissions:** Only `INTERNET` and `ACCESS_NETWORK_STATE` (strictly for AdMob). No storage, camera, location, contacts, or microphone permissions.
- [x] **No Personal Data Collection:** First-time setup asks only optional nickname and age group (no DOB, email, phone).
- [ ] **Privacy Policy URL:** Host `PRIVACY_POLICY_TEMPLATE.md` on HTTPS and paste URL into Play Console + `SettingsAndAboutScreen`.
- [x] **Account Deletion:** Not applicable (no account creation or login).
- [ ] **Data Safety Form:** Declare that no personal user data is collected or shared by the developer; declare AdMob SDK diagnostic/ad interaction behavior accurately per Google Mobile Ads Data Disclosure guide.

## Ads & Families Policy
- [x] **Official Certified Ad SDK:** Google Mobile Ads SDK (`24.9.0`).
- [x] **Neutral Age Gate:** Implemented in `OnboardingScreen.kt` (6–9, 10–12, 13–17, 18+).
- [x] **Child-Directed / Under-Age Treatment:** `AdManager.kt` applies `TAG_FOR_CHILD_DIRECTED_TREATMENT_TRUE`, `TAG_FOR_UNDER_AGE_OF_CONSENT_TRUE`, `MAX_AD_CONTENT_RATING_G`, and `npa=1` for younger age groups.
- [x] **Non-Deceptive Ads:** Banner sits only on Home Hub (never overlapping board controls); Rewarded ads are strictly optional; Interstitials are frequency-capped (120s / 3 levels) and disabled for 6–9 junior profile.
- [ ] **Production Ad IDs:** Swap test App ID in `AndroidManifest.xml` and `PROD_*` IDs in `AdConfig.kt` before release.
- [ ] **Ads Declaration:** Declare *"Yes, my app contains ads"* in Play Console.

## Store Listing & Testing
- [x] **App Title Compliance:** `Malix Arrow` (11 chars <= 30, Title Case, no emojis, no promotional buzzwords).
- [ ] **Content Rating Questionnaire:** Complete IARC questionnaire in Play Console.
- [ ] **Target Audience & Families:** If selecting Under-13 in Target Audience, verify Families Self-Certified Ads compliance in Play Console.
- [ ] **Closed Testing Track (New Personal Accounts):** Complete required 14-day / 12-tester closed test if applicable to your Play Console account type.

*Note: Compliance with this checklist prepares the app for review, though final approval is always determined by Google Play review against current policies.*
