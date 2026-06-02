# Production Release Safety Checklist

## App Identity
- Application ID remains `com.pt.growthtracker`.
- Package namespace remains compatible.
- VersionCode is higher than the last uploaded Play Console version.
- VersionName is clear for release notes.

## Signing
- Use existing upload keystore.
- Known keystore clue:
  - path: `C:\Users\partap\growthtracker`
  - alias: `key0`
- Do not use debug keystore.
- If upload key password is lost, use Play Console upload key reset.

## Play Console
- Upload AAB to open testing first.
- Review unsupported device warning.
- Review native debug symbols warning.
- Upload native symbols if generated.
- Check release notes.
- Do not promote to production until testing passes.

## Firebase
- Keep `google-services.json`.
- Verify Analytics events are privacy-safe.
- Verify Crashlytics is still configured.

## AdMob
- Keep real app ID and ad unit IDs.
- Verify UMP consent flow.
- Test ads on at least two devices.
- Confirm ads hide for subscribers.

## Billing
- Create Play Console products before release:
  - `premium_monthly`
  - `premium_yearly`
- Configure prices:
  - Rs 49/month.
  - Rs 499/year.
- Test purchase with license tester account.
- Confirm subscription unlocks:
  - parent premium.
  - no ads in both roles.

## Privacy
- No login in Version 221.
- Parent data stored offline only.
- Child name optional.
- No identifiable health data in analytics.
- Show medical disclaimer.

## Clinical Safety
- WHO cutoffs remain inclusive:
  - `<= -3 SD` severe.
  - `<= -2 SD` moderate.
  - positive cutoffs enter higher category where applicable.
- Parent mode uses simple language first.
- Severe parent result triggers clear alert.
- Report says screening aid, not diagnosis.

## Device Testing
Minimum test devices:
- Motorola device where ads currently work.
- Redmi Note 9 where banner needed adaptive handling.

Test:
- Professional calculation.
- Parent free flow.
- Voice fill and editable review.
- Detailed report.
- Print.
- Ads.
- Subscription gate.

## Git
Before release:
- Run `git status`.
- Confirm working tree is clean.
- Commit final release changes.

## Final Release Rule
Do not generate or upload production AAB until:
- open testing passes.
- signing is confirmed.
- billing products are ready.
- Play Console warnings are reviewed.
