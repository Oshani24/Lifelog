# LifeLog

A calm, minimal personal journaling Android app built with Kotlin and Jetpack Compose. Capture daily thoughts, moods, photos, and voice memos with offline-first local storage and Firebase cloud sync.

## Features

- **Onboarding & Authentication:** Landing screen, account creation, and personalized Welcome Back sign-in powered by Firebase Authentication.
- **Home Dashboard:** Dynamic time-of-day greeting with your profile name, **Today's Journey** stats, quick-add category chips, and recent memories.
- **Rich Journal Entries:** Create, edit, view, and delete entries with categories, mood tracking, and a customizable date/time picker.
- **Media Attachments:** Attach photos from your gallery and record/play back audio voice memos.
- **Timeline & Calendar:** Search entries in the Timeline or browse your journal by date in the Calendar view.
- **Profile & Settings:**
  - Edit display name and profile picture (also accessible from the top-right avatar).
  - Switch between **System**, **Light**, and **Dark** themes.
  - Enable daily journaling reminder notifications (`WorkManager`).
  - Export journal entries as JSON.
  - Sync entries with Cloud Firestore.

## Tech Stack

- **Language & UI:** Kotlin, Jetpack Compose, Material 3, Navigation Compose
- **Architecture:** MVVM + Repository pattern, Coroutines & StateFlow
- **Local Storage:** Room Database (`entries`), Jetpack DataStore (preferences & profile)
- **Background Work:** WorkManager (`ReminderWorker`)
- **Media & Serialization:** Coil (`coil-compose`), Android `MediaRecorder` / `MediaPlayer`, Gson
- **Cloud Backend:** Firebase Authentication, Cloud Firestore, Firebase Storage

## Getting Started

### Prerequisites
- Android Studio (Hedgehog or newer recommended)
- Android SDK 34 (`minSdk 24`, `targetSdk 34`)
- A Firebase project

### Setup
1. Clone the repository:
   ```bash
   git clone https://github.com/Oshani24/Lifelog.git
   ```
2. Open the project in Android Studio.
3. In the [Firebase Console](https://console.firebase.google.com/):
   - Create/select a project and register an Android app with package name `com.lifelog`.
   - Download `google-services.json` and place it at `app/google-services.json`.
   - Enable **Authentication → Email/Password** and **Cloud Firestore**.
   - Set Firestore security rules so authenticated users can access their own entries:
     ```javascript
     rules_version = '2';
     service cloud.firestore {
       match /databases/{database}/documents {
         match /users/{userId}/{document=**} {
           allow read, write: if request.auth != null && request.auth.uid == userId;
         }
       }
     }
     ```
4. Sync Gradle and run the app on an emulator or physical device.

## Project Structure

```text
app/src/main/java/com/lifelog/
├── MainActivity.kt
├── data/
│   ├── AppDatabase.kt
│   ├── CloudSyncRepository.kt
│   ├── Converters.kt
│   ├── EntryDao.kt
│   ├── EntryRepository.kt
│   ├── FirebaseAuthRepository.kt
│   └── SettingsRepository.kt
├── model/
│   └── Entry.kt
├── ui/
│   ├── components/
│   ├── navigation/
│   ├── screens/
│   │   ├── auth/
│   │   ├── calendar/
│   │   ├── entry/
│   │   ├── home/
│   │   ├── profile/
│   │   └── timeline/
│   ├── theme/
│   └── viewmodel/
└── worker/
    └── ReminderWorker.kt
```
