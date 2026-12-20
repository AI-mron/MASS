# M-Pesa Monitor

Offline-first Android app for monitoring M-Pesa payment confirmation messages from a selected contact.

## Features
- Select a phone-number entry from Contacts; use the contact named MPESA00 for the agreed test setup.
- Monitor the selected contact's actual phone number, not the masked passenger number in the SMS body.
- Receive SMS broadcasts and process only messages from the selected number.
- Parse transaction reference, payer name, masked phone, amount, date and time.
- Store valid transactions locally in Room and ignore duplicate references.
- Keep unrecognised messages in a separate review list.
- Show transaction count, total received and newest-first history.
- Expand transactions to inspect details and original SMS.
- Test the same parser manually without saving or counting the preview.

## Stack
Kotlin, Jetpack Compose, Material 3, Room, Android SMS BroadcastReceiver, Android Contacts picker and JUnit.

## Build
Requirements: JDK 17, Android SDK Platform 36, Build-Tools 36.x and Gradle 8.13.
Run: gradle testDebugUnitTest assembleDebug

## Permissions
SMS access is requested at runtime. Contact selection uses Android's system picker and reads only the selected phone-number entry.

## Deferred scope
No trip matching, passenger counts, fare rules, cloud services, AI, Safaricom sender-ID discovery or backend synchronisation.
