# Technical Requirements Document

## Platform
- Android app.
- Kotlin.
- Existing package/application ID must remain `com.pt.growthtracker`.
- Version 221 should use a versionCode higher than the current uploaded version.

## Existing Production Requirements
Preserve:
- App identity: `com.pt.growthtracker`.
- Firebase configuration.
- Crashlytics.
- Firebase Analytics.
- Google Play Billing.
- AdMob and UMP consent.
- Existing WHO JSON assets.
- Existing Play Console compatibility.

## Architecture Direction
Keep changes incremental and production-safe.

Recommended modules or logical areas:
- Role/session state.
- Billing/subscription state.
- Ad visibility management.
- Parent profile and measurement storage.
- WHO calculation engine.
- Report generation.
- Analytics event logging.
- Upgrade/paywall UI.

## Storage
Version 221 is offline-only.

Use local storage for:
- Current selected role.
- Parent child profiles.
- Saved measurements.
- Subscription status cache.
- App preferences.

No cloud sync and no login in Version 221.

## Billing
Use Google Play Billing.

Products:
- `premium_monthly`
- `premium_yearly`

Subscription unlocks:
- Parent premium features.
- No ads in parent mode.
- No ads in HCP mode.

## Ads
Use existing AdMob setup and UMP consent.

Rules:
- Ads visible only when user is not subscribed and consent allows ad requests.
- HCP mode keeps current ad pattern.
- Parent free mode uses similar ad pattern.
- Premium mode hides all ads.

## Analytics
Use Firebase Analytics.

Do not log:
- Child name.
- DOB.
- Exact weight, height, MUAC, HC.
- Phone number or account details.

Safe events:
- `role_selected`
- `parent_profile_created`
- `measurement_saved`
- `calculation_performed`
- `upgrade_screen_opened`
- `subscription_purchase_started`
- `subscription_activated`
- `report_opened`
- `report_shared`
- `voice_input_started`
- `voice_input_parsed`
- `ad_shown`
- `ad_clicked`
- `severe_alert_shown`

## Clinical Logic
WHO calculation engine remains the source of truth.

Parent-facing language should be mapped from existing clinical categories.

Exact cutoff behavior:
- `<= -3 SD` severe.
- `<= -2 SD` moderate.
- Positive cutoff values enter the higher category where applicable.

## Print and Reports
Android native print APIs should continue to be used.

Report output should include:
- Child details when entered.
- Age method.
- Measurement values.
- WHO route.
- Cutoff table.
- Interpretation.
- Clinical caution.

## Compatibility
Before release:
- Check unsupported device changes in Play Console.
- Keep minSdk/targetSdk changes intentional.
- Verify ads on at least two devices.
- Verify subscription flow with Play test account.
- Verify release AAB signing.
