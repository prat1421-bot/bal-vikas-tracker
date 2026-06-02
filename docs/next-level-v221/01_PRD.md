# Product Requirements Document

## Product
Bal Vikas Growth Tracker: Child Growth & Nutrition

## Goal
Create a role-based child growth app that keeps healthcare professional workflows free and fast while adding a parent-focused monitoring routine with premium features, subscriptions, and ad removal.

## Target Users
- Healthcare professionals who need quick WHO anthropometry calculations.
- Parents of infants and children aged 0-5 years.
- Parents of children aged 0-19 years.
- Parents of malnourished or high-risk children.
- General parents who want routine growth tracking.

## Product Modes

### Healthcare Professional Mode
HCP mode remains free with ads for now. It should preserve the existing clinical calculation workflow.

Core features:
- Child details and measurement input.
- Voice fill and editable review.
- WHO result cards.
- Detailed WHO report.
- Print/share report.
- Resources.
- Current ad pattern.
- Subscription option to remove ads.

### Parent Free Mode
Parent free mode should be supportive and simple, not overly clinical.

Free features:
- One child profile.
- Basic growth calculation.
- Parent-friendly explanation.
- Latest 3 saved measurements.
- Ads.
- Upgrade prompts.

### Parent Premium Mode
Premium subscription unlocks long-term monitoring and removes ads.

Premium features:
- Multiple child profiles.
- Full growth history.
- Growth trend charts.
- Smart risk alerts.
- Monthly PDF report.
- Vaccination/reminder calendar.
- Nutrition guidance.
- Doctor visit summary.
- WhatsApp/share report.
- No ads in both parent and HCP mode.

## Monetization
- HCP free with current ads.
- Parent free with similar ad pattern, not annoying.
- Premium monthly: `premium_monthly`, intended price Rs 49/month.
- Premium yearly: `premium_yearly`, intended price Rs 499/year.
- One subscription unlocks parent premium and removes ads across all modes.

## Clinical Language
Parent mode should show simple language first:
- Normal growth range.
- Needs attention.
- Severe concern.

Clinical terms can appear in a smaller interpretation line when relevant.

Every parent report/result must show that the app is a screening aid and not a diagnosis.

## Success Metrics
- Calculation completed.
- Parent profile created.
- Measurement saved.
- Upgrade screen opened.
- Subscription purchase attempted.
- Subscription activated.
- Report shared.
- Severe alert viewed.
- Ads shown and clicked.

No analytics event should log child name, DOB, exact measurements, or identifiable health data.

## Release Strategy
Build in stages:

Version 221 Foundation:
- Role selection.
- Parent free/premium feature gates.
- Billing products wired.
- Ads hidden for subscribers.
- Parent profile storage offline.
- Latest 3 free measurements.
- Premium full history and multiple children foundation.
- Upgrade screen.
- Privacy-safe analytics.

Version 222 Reports and Monitoring:
- Growth trend charts.
- Monthly PDF report.
- Smart alerts.
- Doctor visit summary.
- WhatsApp/share report.

Version 223 Guidance:
- Nutrition guidance.
- Vaccination/reminder calendar.
- Parent-friendly explanations.
- Hindi preparation.
