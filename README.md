# M-Pesa Monitor

An offline-first Android app for monitoring and reviewing M-Pesa payment confirmation messages.

## Current phase

Phase 1 — Android project foundation. This phase establishes the Kotlin/Jetpack Compose app shell only. SMS permissions, contact selection, parsing, persistence, and transaction monitoring are intentionally not included yet.

## Technology

- Kotlin
- Jetpack Compose
- Material 3
- Android Gradle Plugin

## Requirements

- JDK 17
- Android SDK Platform 36
- Android SDK Build-Tools 36.x
- Gradle 8.13 (or import the project into Android Studio and allow it to configure Gradle)

## Build

From the repository root, run:

```bash
gradle assembleDebug
```

Or open the repository in Android Studio and run the `app` configuration on a device/emulator.

## Package

`com.starvoniq.mpesamonitor`
