# Nima's App

Standalone Android tablet project built with Kotlin and Jetpack Compose.

## What Is Implemented

- Branded launch splash screen (Android SplashScreen API)
- Keypad login screen with avatar
- Restaurant dashboard foundation with tablet list/detail layout
- Admin verification popup from dashboard
- Navigation flow:
	Splash -> Login -> Restaurant Dashboard -> Admin Verification popup

## Tech Stack

- Kotlin
- Jetpack Compose + Material 3
- Navigation Compose
- AndroidX SplashScreen

## Build and Run

1. Open this folder in Android Studio.
2. Sync Gradle from wrapper (`gradlew`, `gradlew.bat`).
3. Run `app` on an Android tablet emulator/device.

## CLI Build

From the project root:

```powershell
./gradlew.bat assembleDebug
```

## Project Notes

- This repository is intentionally scoped only for Nima's App.
- Build outputs are redirected to `%USERPROFILE%/.nimasapp-build` to avoid OneDrive file-lock issues.
