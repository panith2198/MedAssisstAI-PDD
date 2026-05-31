# MedAssist AI — Android Client Application

This is the native Android client application for the MedAssist AI platform. The application is built using modern Android development practices, featuring **Jetpack Compose** for premium declarative UI styling, **Kotlin 2.2.10**, **Dagger Hilt** for dependency injection, **Room** for offline caching, and **Retrofit** for network data services, adhering strictly to the **Clean Architecture** guidelines.

---

## 🛠 Features & Integrations

### 1. Interactive Medication Adherence Dialogs
- **Time Picker**: Launches native Android `TimePickerDialog` to input exact scheduled intake times without manual typing errors.
- **Date Picker**: Launches native Android `DatePickerDialog` to select the calendar `end_date` boundary (optional).
- **Frequency Selection**: Built-in exposed Compose dropdown menu to select scheduling intervals (Daily, Weekly, Morning, Evening, etc.).

### 2. Local Push Notification Scheduler (30 minutes in advance)
- Uses Android **`AlarmManager`** combined with a custom **`MedicationAlarmReceiver`** (registered in `AndroidManifest.xml`) to schedule wake alarms.
- The alarm is automatically computed and fired **exactly 30 minutes before** the scheduled medication intake time.
- Emits high-priority Android notifications with action intents to launch the application.
- Supports both Android 12 & 13+ exact scheduling paradigms.

### 3. Real-Time Data Presentation
- **Zero Dummy Data**: Displays direct, database-backed notifications and medications parsed from the backend endpoints.
- Fully compatible with the backend `ApiResponseDto` envelope wrapping structure.
- Dark & Light theme aesthetic compatibility throughout the layouts.

---

## 🚀 Getting Started & Configuration

### Prerequisites
- **JDK**: Version 21 or higher
- **Android SDK**: API level 24 (Nougat) or higher (Target SDK: 34)
- **Gradle**: Version 9.3+

### Network Configuration for Device/Emulator Testing
By default, the client Retrofit services connect to the backend server. To configure connections for your local device or emulator:
1. Identify your local developer computer's Wi-Fi IP address (e.g., `192.168.1.10` via `ipconfig` on Windows).
2. Ensure the backend FastAPI server is running with the `--host 0.0.0.0` configuration flag.
3. Open `NetworkModule.kt` (located at `app/src/main/java/com/medassist/ai/di/NetworkModule.kt`) and update the `BASE_URL` parameter to point to your computer's local IP address and port `8000`.

---

## 📦 Building & Running the App

### 1. Compiling the Project
To compile the Kotlin files and verify there are no compilation errors:
```powershell
./gradlew compileDebugKotlin
```

### 2. Building the Debug APK
Build the debug build package using:
```powershell
# Windows
gradlew.bat assembleDebug

# macOS / Linux
./gradlew assembleDebug
```
The generated APK will be stored inside the `app/build/outputs/apk/debug/` directory.

### 3. Running Unit Tests
To execute all local tests across the repository:
```powershell
./gradlew testDebugUnitTest
```

---

## 📁 Clean Architecture Directory Map

```text
frontend/
├── app/
│   ├── src/main/java/com/medassist/ai/
│   │   ├── data/          # Retrofit API clients, Room Database, and SharedPreferences
│   │   ├── domain/        # Domain business logic interfaces and data models
│   │   ├── di/            # Dagger Hilt dependency modules
│   │   ├── presentation/  # Jetpack Compose views, ViewModels, and design theme configs
│   │   │   ├── auth/      # Auth presentation controllers (Login, Splash, Onboarding)
│   │   │   ├── medication/# Medication reminders and calendar schedules
│   │   │   ├── notification/# Database-backed real-time notification alerts list
│   │   │   └── util/      # AlarmManager schedulers, notification builder, and receivers
│   │   └── MainActivity.kt# Application launch entry point
│   ├── src/main/AndroidManifest.xml # App permissions, launch configs, and BroadcastReceivers
│   └── build.gradle.kts   # App-level build configurations & dependencies
├── gradle.properties      # Compiler arguments and memory constraints
└── README.md              # This documentation guide
```
