# UNNATI — AI-Powered Academic Intelligence & Coaching Management

A native Android academic and coaching management application built with **Kotlin**, **Jetpack Compose (Material 3)**, **Dagger Hilt**, **Firebase Authentication**, **Cloud Firestore**, and **Generative AI** (`com.fewstep.unnati`).

Live Project Portal: [https://21ambuj.github.io/Unnati/](https://21ambuj.github.io/Unnati/)  
Privacy Policy: [https://21ambuj.github.io/Unnati/privacy-policy.html](https://21ambuj.github.io/Unnati/privacy-policy.html)  
Terms & Conditions: [https://21ambuj.github.io/Unnati/terms-and-conditions.html](https://21ambuj.github.io/Unnati/terms-and-conditions.html)

---

## Key Features

### Admin & Faculty Dashboard
- **Batch Management & Preserved Archive:** Create, edit, and soft-archive batches while retaining historical academic and discussion records for Super Admin audit.
- **Email-Roster Enrollment & Bulk CSV Import:** Add students individually or import `.csv` rosters via `StudentCsvParser` with preview confirmation (`CsvPreviewDialog`) and automatic `email_roster` binding on Google Sign-In.
- **Attendance, Assessments & Fee Ledger:** Mark daily batch attendance, create topic-weighted tests, enter single/batch marks, and track fee statuses alongside Super Admin Monthly/Yearly Compose `Canvas` analytics.
- **AI Learning Recovery Engine:** Uses deterministic rules (`AcademicIntelligenceEngine`) to evaluate attendance thresholds, score trends, and weak topics before generating personalized weekly study roadmaps (`AiLearningRecoveryEngine`).
- **AI Test Paper & Quiz Generator:** Generates MCQs and descriptive papers (`1–20` questions) with answer keys and exports print-ready A4 PDFs via Android `PdfDocument` (**Download** to `Downloads/UNNATI/` via `MediaStore` or **Share** via `FileProvider`).
- **AskD Moderation Room:** Post verified faculty replies, pin announcements, toggle per-batch AI auto-resolution, and lock/unlock student chat during exams.

### Student Portal
- **My Academics:** Real-time attendance summary with risk indicators, fee status, assessment breakdowns by topic, and assigned AI recovery tasks.
- **Multi-Batch Switching:** Seamlessly switch across multiple enrolled batches (`enrolledBatches`) using reactive `flatMapLatest` streams.
- **AskD AI Tutor:** Structured explanations (`Concept Overview`, `Step-by-Step Explanation`, `Practical Example` with copyable code blocks), faculty escalation (`Ask Faculty`), and a **3-layer educational-only guard** (`AiDoubtEngine`) that filters out greetings and Hinglish schedule/logistics chatter.
- **Batch Info:** Clean schedule tiles, curriculum scope, and interactive faculty profile modal (`TeacherDetailDialog`).

### Platform & Security
- **Real-Time In-App Notifications:** Live unread bell badge, auto-dismissing top banner (`LiveNotificationBanner`), `NotificationsSheet`, and Android 13+ status-bar alerts powered by index-free Firestore snapshot listeners.
- **Authentication & Privacy:** Google Sign-In (Android Credential Manager), Email/Password login, optional on-device `BiometricPrompt` lock, adaptive Light/Dark Mode (`appSemanticColors()`), and in-app permanent account deletion.

---

## Tech Stack

| Layer | Technologies |
| :--- | :--- |
| **Language & Build** | Kotlin `2.0.0`, Android Gradle Plugin `8.13.0`, KSP `2.0.0-1.0.22`, Java `17` |
| **UI & Navigation** | Jetpack Compose BOM `2026.03.01`, Material 3, Navigation Compose / Nav3 `1.0.1` |
| **Architecture & DI** | Clean Architecture (`domain` / `data` / `ui`) + MVVM, Dagger Hilt `2.51.1` |
| **Backend & Auth** | Firebase BOM `33.1.2` (Firebase Auth, Cloud Firestore), Google Play Services Auth `21.0.0`, Credential Manager `1.2.2` |
| **Async & Security** | Kotlin Coroutines & Flow `1.10.2`, Biometric `1.1.0`, ProGuard/R8 release shrinking |
| **AI & Documents** | Gemini Flash / Pollinations.ai / Offline KB (`AiDoubtEngine`), Android `PdfDocument`, `MediaStore`, `FileProvider` |

---

## Project Structure

```text
app/src/main/java/com/shrishtiias/studentmanager/
├── data/repository/      # Firebase Auth, Firestore & Notification repository implementations
├── di/                   # Hilt RepositoryModule & FirebaseModule bindings
├── domain/
│   ├── engine/           # AcademicIntelligenceEngine, AiDoubtEngine, AiLearningRecoveryEngine, AiQuestionEngine
│   ├── model/            # Domain data models (User, Section, Student, Academic, Discussion, Notification, Recovery, Question)
│   └── repository/       # Repository interfaces & SettingsRepository
├── theme/                # Material 3 Light/Dark themes & appSemanticColors()
├── ui/
│   ├── assessment/       # Assessment creation & marks entry
│   ├── attendance/       # Daily batch attendance tracking
│   ├── auth/             # LoginScreen & AuthViewModel (Google Sign-In + Email/Password)
│   ├── dashboard/        # Admin & Teacher 4-tab Dashboard
│   ├── discussion/       # AskD real-time batch doubt room
│   ├── navigation/       # Role-based AppNavigation graph
│   ├── notifications/    # NotificationsViewModel, LiveNotificationBanner, NotificationsSheet, NotificationHelper
│   ├── questions/        # QuestionGeneratorScreen & QuestionPaperPdfGenerator
│   ├── recovery/         # RecoveryPlanListScreen & RecoveryPlanDetailScreen
│   ├── section/          # Batch management, TeacherDetailDialog & SettingsViewModel
│   └── student/          # StudentDashboardScreen, StudentScreen & StudentProfileScreen
└── util/                 # StudentCsvParser (BOM-safe CSV import)
```

---

## Setup & Build

1. Clone the repository:
   ```bash
   git clone https://github.com/21ambuj/Unnati.git
   ```
2. Open the project in **Android Studio** (JDK 17 / Android SDK 36).
3. Place your Firebase `google-services.json` inside `app/` (configured for `com.fewstep.unnati` with your Debug/Release SHA-1 & SHA-256 fingerprints).
4. Build and run:
   ```bash
   ./gradlew assembleDebug
   ```
5. For release builds, configure your local `keystore.properties` (excluded from Git) and run:
   ```bash
   ./gradlew assembleRelease bundleRelease
   ```
