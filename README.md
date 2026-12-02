# LIFTTRACK — Android MVP source

A dark-themed, offline-first Android strength log prototype built with Kotlin, Jetpack Compose and Room.

## Included in this starter MVP
- Dashboard with logged-entry count, volume and exercise count
- Workout logging for common barbell and machine exercises
- Local persistence using Room (data remains on this device)
- Estimated 1RM using the Epley equation
- Personal absolute-strength ordering by exercise
- Progress summary and delete-entry action
- Dark UI and bottom navigation

## Important implementation status
This is a working starter project, not yet the complete cloud-enabled Full MVP.
- Cloud accounts and synchronization are **not connected**: they require a Firebase project and its `google-services.json` configuration.
- Relative-strength rankings use an optional body-weight value entered on the Rankings screen.
- Community/global rankings, verified lifts, subscriptions, friend comparisons, and CSV export are planned follow-on modules.
- Rankings in this build are local personal comparisons, not a public leaderboard.

## Build the APK
1. Install Android Studio (current stable) with Android SDK Platform 35 and JDK 17.
2. Open this `LIFTTRACK` folder in Android Studio.
3. Allow Gradle sync to complete.
4. Choose **Build > Build Bundle(s) / APK(s) > Build APK(s)**.
5. The debug APK is normally created at `app/build/outputs/apk/debug/app-debug.apk`.

Alternatively, from a terminal with Gradle installed:
```bash
gradle assembleDebug
```

## App details
- Application ID: `com.lifttrack.app`
- Minimum Android: 8.0 (API 26)
- Target SDK: 35
- Version: 1.0.0

## Before public release
Add Firebase Auth + Firestore with restrictive security rules, implement queued offline sync and conflict handling, add body-weight profile and relative ranking, add CSV export, write unit/UI tests, and review current Play policies.
