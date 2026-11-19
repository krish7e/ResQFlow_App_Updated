# ResQ-Flow (Android)

Native Android application rewritten in Kotlin and Jetpack Compose (Material 3) from the ResQ-Flow emergency flood response web prototype.

## Architecture & Features

- **Citizen SOS & Report Tracking (`SupabaseClient`, `ReportAndTrackScreens`)**:
  - Citizen email/password authentication via Supabase GoTrue REST (`/auth/v1`).
  - Emergency reporting across 8 categories (Rescue, Medical, Food, Shelter, Water & sanitation, Utilities, Missing person, Other) with life-threatening override, severity selection, missing-person details, runtime GPS location capture (`LocationManager`), tap-to-pick interactive map, zero-permission Android Photo Picker (`PickVisualMedia`), anonymous reporting option, idempotent `p_submission_id` retry keys, and independent photo upload retry.
  - Connected report tracking (`My Reports`) with tracking code / UUID search, pagination, and officer updates.
- **Crisis Heat Map & Population Risk Grid (`FloodMapCanvas`, `RiskEngine`)**:
  - Interactive Jetpack Compose `Canvas` floodplain map of Guwahati / Brahmaputra with pan, zoom, recenter, and tappable layer overlays (reports, simulated flood extent, estimated population circles, shelters/medical camps, rescue teams).
  - Weighted area risk scoring (`Flood depth`, `Population exposed`, `Damage reports`, `Poor accessibility`) with confidence-based `Unknown` classification below 30%.
- **Flood Search Intelligence (`DriftEngine`, `PriorityEngine`)**:
  - Transparent, deterministic flood drift simulation producing 4 search sectors (`S1`–`S4`) and 3 drift trajectories (`Slow`, `Central`, `Fast`) with interactive time-lapse scrubber.
  - Configurable multi-factor sector priority scoring (0–100) incorporating plausibility, witness evidence with 12-hour recency decay, urgency, accessibility, team capacity, and prior search coverage penalty.
  - Volunteer tools for logging witness reports, adjusting model parameters/weights, viewing team fit recommendations, and recording search outcomes.
- **Roles & Workflows (`Roles`, `ResQPreferences`)**:
  - Supports **Citizen**, **Volunteer**, and **Resource / Shelter Manager** roles persisted locally via Jetpack DataStore (`resqflow_v1`), automatically normalizing retired roles (such as `coordinator`) to `Citizen` without discarding user data.
  - Volunteer task acceptance/progression, NGO directory & registration, Manager inventory restocking & dispatch tracking, Shelter & Medical directory with staleness alerts, Verified Updates feed, and a rule-based ResQ Assistant helper sheet.

## Build Requirements

- Android Gradle Plugin `9.1.1` (built-in Kotlin) / Gradle `9.3.1`
- JDK `21`, Android SDK `36` (`minSdk = 24`, `targetSdk = 36`)
