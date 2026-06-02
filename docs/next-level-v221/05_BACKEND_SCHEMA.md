# Backend And Local Data Schema

## Data Strategy
Version 221 is offline-only.

No login.
No cloud sync.
No remote health data storage.

## Local Entities

### AppSettings
Stores general preferences.

Fields:
- `selectedRole`: professional or parent.
- `isSubscribed`: boolean cache from Billing.
- `lastSubscriptionCheckAt`: timestamp.
- `darkMode`: optional setting.
- `onboardingCompleted`: boolean.

### ChildProfile
Stores parent child profile data locally.

Fields:
- `id`: local UUID.
- `name`: optional string.
- `dob`: optional timestamp.
- `sex`: boy or girl.
- `createdAt`: timestamp.
- `updatedAt`: timestamp.

Free parent mode limit:
- one child profile.

Premium parent mode:
- multiple child profiles.

### Measurement
Stores a child measurement record.

Fields:
- `id`: local UUID.
- `childId`: local child profile ID.
- `measurementDate`: timestamp.
- `ageMonths`: integer.
- `ageWeeks`: integer.
- `ageSource`: DOB, manual age, or mixed.
- `weightKg`: decimal.
- `heightCm`: decimal.
- `muacCm`: optional decimal.
- `headCircumferenceCm`: optional decimal.
- `createdAt`: timestamp.

Free parent mode:
- latest 3 measurements visible.

Premium parent mode:
- full history visible.

### GrowthResultSummary
Can be derived from Measurement and WHO engine, but may be cached for display.

Fields:
- `measurementId`: ID.
- `heightForAgeStatus`: string.
- `weightForAgeStatus`: string.
- `weightForHeightStatus`: string.
- `bmiForAgeStatus`: optional string.
- `muacStatus`: optional string.
- `hcStatus`: optional string.
- `highestRiskLevel`: normal, moderate, severe.

### Reminder
Premium feature, can be added in Version 222/223.

Fields:
- `id`: local UUID.
- `childId`: local child profile ID.
- `type`: vaccine, measurement, visit, nutrition.
- `title`: string.
- `dueDate`: timestamp.
- `completed`: boolean.

## Billing State
Billing is source of truth.

Local cache:
- `activePlan`: none, monthly, yearly.
- `premiumUntil`: optional timestamp if available.
- `lastBillingRefresh`: timestamp.

## Analytics Schema
Analytics events must be privacy-safe.

Allowed parameters:
- role.
- age band.
- indicator count.
- risk band.
- feature name.
- plan type.
- ad format.

Forbidden parameters:
- child name.
- exact DOB.
- exact measurements.
- full notes.
- phone or login identifiers.
