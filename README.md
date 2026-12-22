# MOTHER AI — A Mother's Care, Powered by Intelligence

Native Android application built with **Kotlin**, **Jetpack Compose**, **Material 3**, **Firebase Auth (Google Sign-In via Credential Manager)**, **Cloud Firestore**, **Firebase AI Logic (Gemini)**, **Room**, **CameraX**, **WorkManager**, **FusedLocationProvider + Geofencing**, and **Android UsageStatsManager**.

## Core Modules
1. **Central AI Mother Agent (`EN` & `తెలుగు`)**: Context-aware bilingual chat powered by Firebase AI Logic (`Firebase.ai`) across academics, attendance, pocket money, 5-hour screen time, and daily routine.
2. **Exam Marks & Academic Performance**: Track Internal, Mid, Assignment, Practical, and Semester marks with subject charts, weak/strong/declining detection, and study focus reminders.
3. **GPS College Attendance Monitoring**: Configures college coordinates, radius, working days, and hours with FusedLocation + Geofencing + WorkManager (`PRESENT`, `NOT_DETECTED`, `LOCATION_UNAVAILABLE`) and real-time Mother account alerts.
4. **Intelligent Pocket Money Management**: Monthly allowance, starting balance, category allocations, expense logs, month-end prediction, and user-approved AI budget rebalancing.
5. **5-Hour Screen Time Monitoring**: Genuine Android `UsageStatsManager` tracking against a 5h (`300m`) daily limit with milestones at `4h`, `4h 30m`, and `5h`.
6. **Daily To-Do & AI Routine Planner**: Daily tasks, completion rate, calendar view, and Gemini-assisted schedule generation with explicit Approve/Discard.
7. **Live Mother Mode**: Explicitly consented CameraX preview + SpeechRecognizer + Telugu/English TextToSpeech + Gemini multimodal analysis. Hardware activates only after user consent & stops immediately on End Session.

## Security & Privacy Notes
- Authentication uses **Google Sign-In exclusively** via Android Jetpack `CredentialManager`.
- Firebase AI Logic uses **Firebase App Check** (no hardcoded Gemini API key in APK).
- Firestore uses the named database configured in `res/values/firebase_applet_config.xml` and strict per-user/family zero-trust rules in `firestore.rules`.
- Automated SMS alerts require an external server SMS gateway; Mother AI never sends silent background SMS from the user's phone, and provides a manual SMS compose option via `ACTION_SENDTO`.

## Verification Commands
```bash
# Run JVM & Robolectric unit tests
./gradlew :app:testDebugUnitTest

# Run Firestore Security Rules tests against local emulator
FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js
```
