# MASS

Offline-first Android app for monitoring M-Pesa payments during matatu trips.

## Features
- Select the M-Pesa SMS sender ID (currently `MPESA`) discovered from the phone's SMS inbox; no contact entry is required.
- Receive new SMS messages and process only messages from the selected sender ID.
- Recover matching messages from the inbox when MASS is reopened or a trip starts.
- Parse transaction reference, payer name, masked phone, amount, date and time.
- Store valid transactions locally in Room and ignore duplicate references.
- Estimate passenger counts from the configured fare and flag partial, underpaid or overpaid payments for review.
- Record cash collections, manage trips and reconcile passenger counts and revenue.
- Test the M-Pesa parser manually without saving or counting the preview.

## Stack
Kotlin, Jetpack Compose, Material 3, Room, Android SMS BroadcastReceiver and JUnit.

## Build
Requirements: JDK 17, Android SDK Platform 36, Build-Tools 36.x and Gradle 8.13.

Run:
```powershell
.\gradlew.bat testDebugUnitTest assembleDebug
```

## Permissions
SMS access is requested at runtime. `READ_SMS` is used to discover the MPESA sender ID and recover messages; `RECEIVE_SMS` handles new messages.

## Current scope
M-Pesa messages from sender ID `MPESA` are supported. Other SMS senders may be discovered in a future version when their message parsers are added.
