# Implementation Plan

## Version 221 Foundation

### Phase 1: Safety Baseline
1. Confirm package name remains `com.pt.growthtracker`.
2. Confirm versionCode is set for the next release.
3. Confirm Firebase, AdMob, Billing, and UMP files remain intact.
4. Commit current baseline to Git.

### Phase 2: Role System
1. Add improved role state: professional or parent.
2. Add role chooser if no role exists.
3. Preserve professional workflow.
4. Add parent home entry point.

### Phase 3: Parent Free Foundation
1. Add one child profile storage.
2. Add parent measurement save flow.
3. Show latest 3 measurements.
4. Add parent-friendly result explanation.
5. Add severe alert dialog for parent mode.

### Phase 4: Premium Gates
1. Add premium state helper.
2. Gate multiple children.
3. Gate full history.
4. Gate reports/charts placeholders where needed.
5. Add upgrade prompts.

### Phase 5: Billing
1. Configure product IDs:
   - `premium_monthly`.
   - `premium_yearly`.
2. Load subscription products from Play Billing.
3. Show monthly/yearly plan buttons.
4. Start purchase flow.
5. On purchase success, unlock premium.
6. Hide ads for subscribers.

### Phase 6: Ads
1. Keep current ad workflow for free users.
2. Ensure no ads show when subscribed.
3. Log ad shown/clicked safely.
4. Test with at least two devices.

### Phase 7: Analytics
1. Add role and premium events.
2. Avoid personal health data.
3. Verify Firebase DebugView if available.

### Phase 8: Testing
1. Test professional calculation.
2. Test parent free one-child limit.
3. Test latest 3 measurements.
4. Test premium gate behavior.
5. Test ads hidden for subscription state.
6. Test release AAB creation.

## Version 222 Reports And Monitoring
1. Add full growth trend charts.
2. Add monthly PDF report.
3. Add smart risk alerts.
4. Add doctor visit summary.
5. Add WhatsApp/share report.

## Version 223 Guidance
1. Add nutrition guidance.
2. Add vaccination/reminder calendar.
3. Add richer parent-friendly explanations.
4. Prepare Hindi language resources.

## Implementation Rules
- Do not rewrite the whole app in one pass.
- Preserve production identity.
- Keep professional workflow stable.
- Add parent workflow incrementally.
- Commit after each stable milestone.
